package com.mowmaster.projectcookbook.Smoking;

import com.mowmaster.projectcookbook.Cooking.Heat;
import com.mowmaster.projectcookbook.Cooking.StoveBlockEntity;
import com.mowmaster.projectcookbook.Cooking.StoveTier;
import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Registry.PCBlockEntities;
import com.mowmaster.projectcookbook.Registry.PCSmoking;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import com.mojang.serialization.Codec;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

/**
 * A smoker firebox: a brick firebox that burns like the brick stove (its heat follows how full it is: 4 quarters High
 * down to 1 quarter Warm) but 16 times slower, and fills the building it stands in with smoke (SmokeBlock).
 *
 * Every SMOKE_INTERVAL ticks it looks over the space around it: everything reachable through air, smoke and
 * smoke-loggable blocks (SmokeLoggable), up to MAX_VOLUME blocks. If any of it is open to the sky the smoke escapes and
 * won't build up; if there's more than MAX_VOLUME it's too big to fill. Otherwise it puts out more smoke (from the
 * ceiling down): the cooler it burns the more smoke, Warm the most and High the least. Each smoke block's heat comes
 * from the fire's (SmokeHeat.ofFire), a step cooler every SmokeHeat.FALLOFF blocks from the firebox, and drifts toward
 * that slowly. When the fire is out, the space opens up, or the firebox is broken, its smoke clears.
 */
public class SmokerFireboxBlockEntity extends BlockEntity {
    public enum Phase implements StringRepresentable {
        COLD, HEATING, RUNNING, COOLING;

        public static final Codec<Phase> CODEC = StringRepresentable.fromEnum(Phase::values);

        @Override
        public String getSerializedName() {
            return name().toLowerCase();
        }
    }

    /** Smoke from the firebox's space: building up, escaping to the sky, or the space is too big. */
    public enum Space {
        NONE, FILLING, LEAKING, TOO_BIG
    }

    public static final int TRANSITION_TICKS = 200;
    /** It burns fuel this many times slower than a stove at the same heat. */
    public static final int SLOWER = 16;
    public static final int SMOKE_INTERVAL = 40;
    public static final int MAX_VOLUME = 1024;
    /** Chance each look-over that a smoke block's heat drifts a step toward where it should be. */
    private static final float DRIFT_CHANCE = 0.2F;
    /** Smoke cleared each look-over once the fire is out or the space opens up. */
    private static final int CLEAR_PER_STEP = 12;

    private int fuelTicks;
    private float fuelDebt;
    private Phase phase = Phase.COLD;
    private int phaseTicks;
    private Space space = Space.NONE;
    /** The smoke (and smoke-logged blocks) this firebox put there. */
    private final LongOpenHashSet smoke = new LongOpenHashSet();
    /** How many there are, for the status line (the client isn't sent the positions). */
    private int smokeCount;
    private boolean writingForClient;

    public SmokerFireboxBlockEntity(BlockPos pos, BlockState state) {
        super(PCBlockEntities.SMOKER_FIREBOX.get(), pos, state);
    }

    // ---- Heat and fuel ----

    public int maxFuelTicks() {
        return StoveTier.POOR.maxFuelTicks();
    }

    /** How full the firebox is, in quarters (0 to 4). */
    public int fuelQuarter() {
        if (fuelTicks <= 0) return 0;
        return Math.min(4, (int) Math.ceil(fuelTicks * 4.0 / maxFuelTicks()));
    }

    public Heat heat() {
        return switch (phase) {
            case COLD -> Heat.COLD;
            case HEATING, COOLING -> Heat.TRANSITION;
            case RUNNING -> Heat.ofFuelQuarter(fuelQuarter());
        };
    }

    /** Burns what a brick stove burns, and wood: coal, charcoal, logs, planks and the like (not bottled fuels). */
    public static boolean acceptsFuel(ItemStack stack) {
        return StoveBlockEntity.fuelTicksFor(stack) > 0 && !StoveTier.isBottledFuel(stack);
    }

    public boolean canAddFuel(ItemStack stack) {
        int ticks = StoveBlockEntity.fuelTicksFor(stack);
        return ticks > 0 && acceptsFuel(stack) && fuelTicks + ticks <= maxFuelTicks() + ticks / 2;
    }

    public void addFuel(ItemStack stack) {
        int ticks = StoveBlockEntity.fuelTicksFor(stack);
        if (ticks <= 0 || level == null) return;
        boolean cold = phase == Phase.COLD;
        fuelTicks = Math.min(fuelTicks + ticks, maxFuelTicks());
        level.playSound(null, worldPosition, cold ? SoundEvents.FIRECHARGE_USE : SoundEvents.CAMPFIRE_CRACKLE, SoundSource.BLOCKS, cold ? 0.7F : 1.0F, cold ? 1.2F : 1.0F);
        updateBlockState();
        changed();
    }

    /** Smoke blocks put out each look-over: the cooler the fire, the more smoke. */
    private int smokePerStep() {
        return switch (heat()) {
            case WARM -> 6;
            case LOW -> 4;
            case MEDIUM -> 3;
            case HIGH -> 2;
            case TRANSITION -> phase == Phase.HEATING ? 1 : 0;
            default -> 0;
        };
    }

    // ---- The smoker box on top ----

    private @Nullable SmokerBoxBlockEntity box() {
        return level != null && level.getBlockEntity(worldPosition.above()) instanceof SmokerBoxBlockEntity box ? box : null;
    }

    /** The wood chips flavouring its smoke (from a smoker box on top while it burns); empty for plain smoke. */
    public Map<Identifier, Integer> woods() {
        SmokerBoxBlockEntity box = box();
        return box != null && heat().isOn() ? box.woods() : Map.of();
    }

    // ---- Ticking ----

    public static void tick(Level level, BlockPos pos, BlockState state, SmokerFireboxBlockEntity firebox) {
        if (!(level instanceof ServerLevel server)) return;
        firebox.burnTick();
        if (level.getGameTime() % SMOKE_INTERVAL == Math.floorMod(pos.asLong(), SMOKE_INTERVAL)) firebox.smokeStep(server);
        firebox.setChanged();
    }

    private void burnTick() {
        boolean wants = fuelTicks > 0;
        switch (phase) {
            case COLD -> {
                if (wants) setPhase(Phase.HEATING, TRANSITION_TICKS);
            }
            case HEATING -> {
                if (!wants) setPhase(Phase.COOLING, TRANSITION_TICKS - phaseTicks);
                else {
                    burn(Heat.WARM.fuelUse());
                    if (--phaseTicks <= 0) setPhase(Phase.RUNNING, 0);
                }
            }
            case RUNNING -> {
                if (!wants) setPhase(Phase.COOLING, TRANSITION_TICKS);
                else {
                    burn(heat().fuelUse());
                    // Wood chips in a smoker box on top smoulder away
                    SmokerBoxBlockEntity box = box();
                    if (box != null) box.smoulder();
                }
            }
            case COOLING -> {
                if (wants) setPhase(Phase.HEATING, TRANSITION_TICKS - phaseTicks);
                else if (--phaseTicks <= 0) setPhase(Phase.COLD, 0);
            }
        }
        updateBlockState();
    }

    private void setPhase(Phase phase, int ticks) {
        this.phase = phase;
        this.phaseTicks = Math.max(0, ticks);
        changed();
    }

    private void burn(float amount) {
        int quarter = fuelQuarter();
        fuelDebt += amount / SLOWER;
        int whole = (int) fuelDebt;
        fuelDebt -= whole;
        fuelTicks = Math.max(0, fuelTicks - whole);
        if (fuelQuarter() != quarter) changed();
    }

    private void updateBlockState() {
        if (level == null || level.isClientSide()) return;
        BlockState state = getBlockState();
        BlockState next = state;
        if (state.hasProperty(BlockStateProperties.LIT)) next = next.setValue(BlockStateProperties.LIT, heat().isOn());
        if (state.hasProperty(com.mowmaster.projectcookbook.Cooking.StoveBlock.FUEL)) next = next.setValue(com.mowmaster.projectcookbook.Cooking.StoveBlock.FUEL, fuelQuarter());
        if (next != state) level.setBlock(worldPosition, next, Block.UPDATE_ALL);
    }

    // ---- Smoke ----

    /** Whether smoke can spread into this block: air, smoke, or a smoke-loggable block. */
    private static boolean passable(BlockState state) {
        return state.isAir() || state.getBlock() instanceof SmokeBlock || state.getBlock() instanceof SmokeLoggable;
    }

    /** Nothing above it stops things moving up into the open (a hole in the roof). */
    private static boolean openToSky(Level level, BlockPos pos) {
        return pos.getY() >= level.getHeight(Heightmap.Types.MOTION_BLOCKING, pos.getX(), pos.getZ());
    }

    private void smokeStep(ServerLevel level) {
        forgetMissing(level);
        SmokeHeat source = SmokeHeat.ofFire(heat());
        int output = smokePerStep();
        if (output <= 0 && source == null) {
            space = Space.NONE;
            clearSome(level, CLEAR_PER_STEP);
            return;
        }
        // The space it can reach, and how far each block is from the firebox
        Long2IntOpenHashMap distance = new Long2IntOpenHashMap();
        LongArrayList order = new LongArrayList();
        LongArrayFIFOQueue queue = new LongArrayFIFOQueue();
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        boolean leaking = false, tooBig = false;
        for (Direction direction : Direction.values()) {
            BlockPos next = worldPosition.relative(direction);
            if (passable(level.getBlockState(next)) && distance.putIfAbsent(next.asLong(), 1) == 0) {
                queue.enqueue(next.asLong());
                order.add(next.asLong());
            }
        }
        BlockPos leak = null;
        while (!queue.isEmpty()) {
            long current = queue.dequeueLong();
            at.set(current);
            if (openToSky(level, at)) {
                leaking = true;
                leak = at.immutable();
                break;
            }
            int d = distance.get(current);
            for (Direction direction : Direction.values()) {
                long next = BlockPos.offset(current, direction);
                if (distance.containsKey(next)) continue;
                at.set(next);
                if (!level.isLoaded(at) || !passable(level.getBlockState(at))) continue;
                if (order.size() >= MAX_VOLUME) {
                    tooBig = true;
                    break;
                }
                distance.put(next, d + 1);
                order.add(next);
                queue.enqueue(next);
            }
            if (tooBig) break;
        }
        if (leaking || tooBig) {
            space = leaking ? Space.LEAKING : Space.TOO_BIG;
            clearSome(level, CLEAR_PER_STEP);
            if (leak != null) level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, leak.getX() + 0.5, leak.getY() + 0.5, leak.getZ() + 0.5, 1, 0.2, 0.2, 0.2, 0.01);
            changed();
            return;
        }
        space = Space.FILLING;
        // Smoke already there drifts toward the heat it should have here; anything no longer in the space goes
        if (source != null) {
            LongArrayList gone = new LongArrayList();
            for (long pos : smoke) {
                if (!distance.containsKey(pos)) {
                    gone.add(pos);
                    continue;
                }
                if (level.getRandom().nextFloat() >= DRIFT_CHANCE) continue;
                at.set(pos);
                BlockState state = level.getBlockState(at);
                SmokeHeat now = heatOf(state);
                if (now == null) continue;
                SmokeHeat next = now.toward(source.cooledBy(distance.get(pos)));
                if (next != now) level.setBlock(at, withHeat(state, next), Block.UPDATE_CLIENTS);
            }
            for (int i = 0; i < gone.size(); i++) clear(level, gone.getLong(i));
        }
        // More smoke, from the ceiling down (nearest first at each height); new smoke starts cold and warms up
        if (output > 0) {
            List<Long> empty = new ArrayList<>();
            for (int i = 0; i < order.size(); i++) {
                long pos = order.getLong(i);
                if (!smoke.contains(pos)) empty.add(pos);
            }
            empty.sort(Comparator.comparingInt((Long pos) -> -BlockPos.getY(pos)).thenComparingInt(pos -> distance.get(pos.longValue())));
            for (int i = 0; i < empty.size() && i < output; i++) {
                long pos = empty.get(i);
                at.set(pos);
                BlockState state = level.getBlockState(at);
                BlockState smoked;
                if (state.isAir()) smoked = PCSmoking.SMOKE.get().defaultBlockState().setValue(SmokeBlock.HEAT, SmokeHeat.COLD);
                else if (state.getBlock() instanceof SmokeLoggable) smoked = SmokeLoggable.withSmoke(state, SmokeHeat.COLD);
                else if (state.getBlock() instanceof SmokeBlock) smoked = state;
                else continue;
                if (smoked != state) level.setBlock(at, smoked, Block.UPDATE_CLIENTS);
                smoke.add(pos);
                Smoke.claim(level, pos, worldPosition);
            }
        }
        changed();
    }

    /** The heat of smoke, or a smoke-logged block's (null if it holds none). */
    private static SmokeHeat heatOf(BlockState state) {
        if (state.getBlock() instanceof SmokeBlock) return state.getValue(SmokeBlock.HEAT);
        return SmokeLoggable.heat(state);
    }

    private static BlockState withHeat(BlockState state, SmokeHeat heat) {
        if (state.getBlock() instanceof SmokeBlock) return state.setValue(SmokeBlock.HEAT, heat);
        return SmokeLoggable.withSmoke(state, heat);
    }

    /** Drops what isn't smoke any more (built over, or the smoke-logged block was broken). */
    private void forgetMissing(Level level) {
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        LongArrayList missing = new LongArrayList();
        for (long pos : smoke) {
            at.set(pos);
            if (level.isLoaded(at) && heatOf(level.getBlockState(at)) == null) missing.add(pos);
        }
        for (int i = 0; i < missing.size(); i++) {
            smoke.remove(missing.getLong(i));
            Smoke.release(level, missing.getLong(i), worldPosition);
        }
    }

    private void clear(Level level, long pos) {
        smoke.remove(pos);
        Smoke.release(level, pos, worldPosition);
        BlockPos at = BlockPos.of(pos);
        if (!level.isLoaded(at)) return;
        BlockState state = level.getBlockState(at);
        if (state.getBlock() instanceof SmokeBlock) level.setBlock(at, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        else if (SmokeLoggable.heat(state) != null) level.setBlock(at, SmokeLoggable.withSmoke(state, null), Block.UPDATE_ALL);
    }

    /** Clears some of its smoke, the highest last (it settles out from the bottom up). */
    private void clearSome(Level level, int count) {
        if (smoke.isEmpty()) return;
        List<Long> all = new ArrayList<>(smoke);
        all.sort(Comparator.comparingInt((Long pos) -> BlockPos.getY(pos)));
        for (int i = 0; i < all.size() && i < count; i++) clear(level, all.get(i));
        changed();
    }

    /** Loaded: its smoke is its again (for what smoke tastes of). */
    @Override
    public void onLoad() {
        if (level == null || level.isClientSide()) return;
        for (long pos : smoke) Smoke.claim(level, pos, worldPosition);
    }

    /** Broken: its smoke goes with it. */
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (level == null || level.isClientSide()) return;
        for (long at : new LongArrayList(smoke)) clear(level, at);
    }

    // ---- Status shown to players looking at it ----

    public Component status() {
        String key = "smoker." + PCReferences.MODID + ".";
        MutableComponent line = Component.empty();
        line.append(switch (phase) {
            case HEATING -> Component.translatable("stove." + PCReferences.MODID + ".heating_up").withStyle(ChatFormatting.GOLD);
            case COOLING -> Component.translatable("stove." + PCReferences.MODID + ".cooling_down").withStyle(ChatFormatting.GRAY);
            default -> heat().displayName();
        }).append("  ");
        if (fuelTicks > 0) {
            // Real time left at this heat (it burns SLOWER times slower)
            float use = Math.max(Heat.WARM.fuelUse(), heat().fuelUse());
            long seconds = (long) (fuelTicks * SLOWER / use / 20);
            line.append(Component.literal(String.format("🔥 %d:%02d:%02d  ", seconds / 3600, seconds / 60 % 60, seconds % 60)).withStyle(ChatFormatting.GOLD));
        } else {
            line.append(Component.translatable("stove." + PCReferences.MODID + ".no_fuel").withStyle(ChatFormatting.GRAY)).append("  ");
        }
        SmokeHeat smokeHeat = SmokeHeat.ofFire(heat());
        if (smokeHeat != null) {
            line.append(Component.translatable(key + "smoke", smokeHeat.displayName())).append("  ");
            // Its flavour: wood chips from a smoker box on top, or plain smoke
            SmokerBoxBlockEntity box = box();
            if (box != null && box.chipCount() > 0) {
                MutableComponent woods = Component.empty();
                boolean first = true;
                for (Identifier wood : box.woods().keySet()) {
                    if (!first) woods.append(", ");
                    first = false;
                    woods.append(com.mowmaster.projectcookbook.Arborist.WoodTypes.name(wood));
                }
                line.append(Component.translatable(key + "flavoured", woods).withStyle(ChatFormatting.GOLD)).append("  ");
            } else {
                line.append(Component.translatable(key + "plain").withStyle(ChatFormatting.GRAY)).append("  ");
            }
        }
        switch (space) {
            case FILLING -> line.append(Component.translatable(key + "filling", smokeCount).withStyle(ChatFormatting.GRAY));
            case LEAKING -> line.append(Component.translatable(key + "leaking").withStyle(ChatFormatting.RED));
            case TOO_BIG -> line.append(Component.translatable(key + "too_big", MAX_VOLUME).withStyle(ChatFormatting.RED));
            default -> {
            }
        }
        return line;
    }

    private void changed() {
        smokeCount = smoke.size();
        setChanged();
        if (level != null && !level.isClientSide()) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    // ---- Saving ----

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        fuelTicks = input.getIntOr("fuel", 0);
        fuelDebt = input.getFloatOr("fuel_debt", 0.0F);
        phase = input.read("phase", Phase.CODEC).orElse(Phase.COLD);
        phaseTicks = input.getIntOr("phase_ticks", 0);
        space = Space.values()[Math.clamp(input.getIntOr("space", 0), 0, Space.values().length - 1)];
        smokeCount = input.getIntOr("smoke_count", 0);
        input.read("smoke", Codec.LONG.listOf()).ifPresent(list -> {
            smoke.clear();
            smoke.addAll(list);
        });
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("fuel", fuelTicks);
        output.putFloat("fuel_debt", fuelDebt);
        output.store("phase", Phase.CODEC, phase);
        output.putInt("phase_ticks", phaseTicks);
        output.putInt("space", space.ordinal());
        output.putInt("smoke_count", smoke.size());
        if (!writingForClient) output.store("smoke", Codec.LONG.listOf(), new ArrayList<>(smoke));
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    /** What the client needs for the status line: not the smoke positions, only how many. */
    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        writingForClient = true;
        try {
            return saveCustomOnly(registries);
        } finally {
            writingForClient = false;
        }
    }
}
