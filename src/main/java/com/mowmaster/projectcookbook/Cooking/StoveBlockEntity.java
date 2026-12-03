package com.mowmaster.projectcookbook.Cooking;

import com.mowmaster.mowlib.tint.CBTintBlockEntity;
import com.mowmaster.mowlib.tint.CBTintData;
import com.mowmaster.mowlib.tint.IColorableBlock;
import com.mowmaster.mowlib.tint.ITintHolder;
import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.PCServerConfig;
import com.mowmaster.projectcookbook.Registry.PCBlockEntities;
import com.mowmaster.projectcookbook.Registry.PCDataMaps;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemStacksResourceHandler;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import com.mojang.serialization.Codec;

/**
 * Any tier of stove (StoveTier): burns fuel and runs at a Heat, which its own burner cooks at and its oven/warmers
 * (OvenWarmerBlockEntity) take from it.
 *
 * Heat goes through phases: cold; heating up when fuel goes into a cold stove (or a fine/exquisite stove is switched
 * on); running at its heat (poor: by how full the firebox is; common: High with the firebox door shut, else by fuel;
 * fine and exquisite: the dial); cooling down when the fuel runs out or it's switched off. Higher heat burns fuel faster.
 *
 * Common, fine and exquisite stoves take fuel from hoppers (a small inbox; bottled fuels leave their empty bottles in
 * it, for a hopper below to take). The burner ticks on both sides so progress shown to players moves smoothly; the
 * heat and fuel are worked out on the server and synced when they change.
 */
public class StoveBlockEntity extends BlockEntity implements CooktopHolder, ITintHolder {
    public enum Phase implements StringRepresentable {
        COLD, HEATING, RUNNING, COOLING;

        public static final Codec<Phase> CODEC = StringRepresentable.fromEnum(Phase::values);

        @Override
        public String getSerializedName() {
            return name().toLowerCase();
        }
    }

    /** Ticks to heat up from cold, or cool down to cold. */
    public static final int TRANSITION_TICKS = 200;

    private int fuelTicks;
    private float fuelDebt;
    private Phase phase = Phase.COLD;
    private int phaseTicks;
    private final Cooktop cooktop = new Cooktop();
    private final FuelInbox inbox = new FuelInbox();
    private int lastStage = Integer.MIN_VALUE;
    /** Dyed colours (fine and exquisite units). */
    private final CBTintData tints;

    public StoveBlockEntity(BlockPos pos, BlockState state) {
        super(PCBlockEntities.STOVE.get(), pos, state);
        this.tints = new CBTintData(this, state.getBlock() instanceof IColorableBlock colorable ? colorable.getTintRegionCount() : 0);
    }

    // ---- Reading ----

    public StoveTier tier() {
        return getBlockState().getBlock() instanceof StoveBlock stove ? stove.tier() : StoveTier.POOR;
    }

    public int fuelTicks() {
        return fuelTicks;
    }

    public int maxFuelTicks() {
        return tier().maxFuelTicks();
    }

    public Phase phase() {
        return phase;
    }

    /** How full the firebox is, in quarters (0 to 4). */
    public int fuelQuarter() {
        if (fuelTicks <= 0) return 0;
        return Math.min(4, (int) Math.ceil(fuelTicks * 4.0 / maxFuelTicks()));
    }

    public boolean doorOpen() {
        return getBlockState().getOptionalValue(BlockStateProperties.OPEN).orElse(false);
    }

    public StoveDial dial() {
        return getBlockState().getOptionalValue(DialStoveBlock.DIAL).orElse(StoveDial.OFF);
    }

    /** Whether it should be burning: it has fuel, and (fine/exquisite) the dial is on. */
    private boolean wantsHeat() {
        return fuelTicks > 0 && (!tier().usesDial() || dial() != StoveDial.OFF);
    }

    /** The heat it runs at once warmed up. */
    public Heat runningHeat() {
        return switch (tier()) {
            case POOR -> Heat.ofFuelQuarter(fuelQuarter());
            case COMMON -> doorOpen() ? Heat.ofFuelQuarter(fuelQuarter()) : Heat.HIGH;
            case FINE, EXQUISITE -> dial().heat();
        };
    }

    /** How hot it is right now. */
    public Heat heat() {
        return switch (phase) {
            case COLD -> Heat.COLD;
            case HEATING, COOLING -> Heat.TRANSITION;
            case RUNNING -> runningHeat();
        };
    }

    // ---- The burner ----

    @Override
    public Cooktop cooktop() {
        return cooktop;
    }

    /** A poor stove with an oven sitting on it has no burner free. */
    @Override
    public boolean cooktopUsable() {
        return !(tier() == StoveTier.POOR && level != null && level.getBlockState(worldPosition.above()).getBlock() instanceof PoorOvenBlock);
    }

    @Override
    public Heat burnerHeat() {
        return heat();
    }

    // ---- Fuel ----

    /** Ticks of fuel an item gives (projectcookbook:stove_fuels). */
    public static int fuelTicksFor(ItemStack stack) {
        if (stack.isEmpty()) return 0;
        StoveFuel fuel = stack.typeHolder().getData(PCDataMaps.STOVE_FUELS);
        return fuel != null ? fuel.seconds() * 20 : 0;
    }

    public boolean canAddFuel(ItemStack stack) {
        int ticks = fuelTicksFor(stack);
        return ticks > 0 && tier().acceptsFuel(stack) && fuelTicks + ticks <= maxFuelTicks() + ticks / 2;
    }

    /** Adds one item's fuel: a whoosh into a cold stove, else a crackle. Returns what's left of it (a glass bottle), or empty. */
    public ItemStack addFuel(ItemStack stack) {
        int ticks = fuelTicksFor(stack);
        if (ticks <= 0 || level == null) return ItemStack.EMPTY;
        boolean cold = phase == Phase.COLD;
        fuelTicks = Math.min(fuelTicks + ticks, maxFuelTicks());
        level.playSound(null, worldPosition, cold ? SoundEvents.FIRECHARGE_USE : SoundEvents.CAMPFIRE_CRACKLE, SoundSource.BLOCKS, cold ? 0.7F : 1.0F, cold ? 1.2F : 1.0F);
        updateBlockState();
        changed();
        return StoveTier.isBottledFuel(stack) ? new ItemStack(Items.GLASS_BOTTLE) : ItemStack.EMPTY;
    }

    public FuelInbox fuelInbox() {
        return inbox;
    }

    /**
     * A hopper's way in: slot 0 takes fuel this stove burns, slot 1 holds empty bottles left by bottled fuel (taken out
     * from below). Fuel moves into the firebox when there's room.
     */
    public class FuelInbox extends ItemStacksResourceHandler {
        public FuelInbox() {
            super(2);
        }

        @Override
        public boolean isValid(int index, ItemResource resource) {
            return index == 0 ? tier().acceptsFuel(resource.toStack(1)) : resource.toStack(1).is(Items.GLASS_BOTTLE);
        }

        @Override
        public int insert(int index, ItemResource resource, int amount, TransactionContext transaction) {
            return index == 0 ? super.insert(index, resource, amount, transaction) : 0;
        }

        @Override
        protected void onContentsChanged(int index, ItemStack previousContents) {
            setChanged();
        }

        private void feed(StoveBlockEntity stove) {
            ItemResource resource = getResource(0);
            int amount = (int) getAmountAsLong(0);
            if (resource.isEmpty() || amount <= 0) return;
            ItemStack fuel = resource.toStack(1);
            if (!stove.canAddFuel(fuel)) return;
            ItemStack left = stove.addFuel(fuel);
            set(0, amount > 1 ? resource : ItemResource.EMPTY, amount - 1);
            if (!left.isEmpty() && level != null) {
                ItemResource bottles = getResource(1);
                int count = (int) getAmountAsLong(1);
                if (count < 64 && (bottles.isEmpty() || bottles.equals(ItemResource.of(left)))) set(1, ItemResource.of(left), count + 1);
                else Block.popResource(level, worldPosition.above(), left);
            }
        }
    }

    // ---- Ticking ----

    public static void tick(Level level, BlockPos pos, BlockState state, StoveBlockEntity stove) {
        if (!level.isClientSide()) stove.serverTick(level);
        if (stove.cooktopUsable() && stove.cooktop.hasCookware()) {
            boolean fire = stove.cooktop.tick(stove.heat(), stove.tier().fireAt());
            if (fire && !level.isClientSide() && PCServerConfig.KITCHEN_FIRES.getAsBoolean()) stove.catchFire();
        }
        if (level.isClientSide()) return;
        int stage = stove.stage();
        if (stage != stove.lastStage || level.getGameTime() % 40 == 0) {
            stove.lastStage = stage;
            stove.changed();
        } else {
            stove.setChanged();
        }
    }

    private void serverTick(Level level) {
        inbox.feed(this);
        boolean wants = wantsHeat();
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
                else burn(runningHeat().fuelUse());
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
        fuelDebt += amount;
        int whole = (int) fuelDebt;
        fuelDebt -= whole;
        fuelTicks = Math.max(0, fuelTicks - whole);
    }

    /** The fuel shown in the firebox, the open door, lit or not. */
    private void updateBlockState() {
        if (level == null || level.isClientSide()) return;
        BlockState state = getBlockState();
        BlockState next = state;
        if (state.hasProperty(StoveBlock.FUEL)) next = next.setValue(StoveBlock.FUEL, fuelQuarter());
        if (state.hasProperty(BlockStateProperties.LIT)) next = next.setValue(BlockStateProperties.LIT, heat().isOn());
        if (next != state) level.setBlock(worldPosition, next, Block.UPDATE_ALL);
    }

    /** Burnt food left too long: flames above the burner, and the food is gone. */
    private void catchFire() {
        if (level == null) return;
        BlockPos above = worldPosition.above();
        if (level.getBlockState(above).canBeReplaced()) level.setBlockAndUpdate(above, BaseFireBlock.getState(level, above));
        level.playSound(null, worldPosition, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 1.0F, 0.8F);
        cooktop.clearContents();
        changed();
    }

    private int stage() {
        return (phase.ordinal() * 7 + heat().ordinal()) * 31 * 31 + fuelQuarter() * 31 + cooktop.stage();
    }

    @Override
    public void changed() {
        setChanged();
        if (level != null && !level.isClientSide()) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    /** Breaking the stove drops the cookware, raw ingredients and fuel waiting in the inbox (cooked food is lost). */
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (level == null) return;
        cooktop.dropContents(level, pos);
        for (int i = 0; i < inbox.size(); i++) {
            ItemResource resource = inbox.getResource(i);
            int amount = (int) inbox.getAmountAsLong(i);
            if (!resource.isEmpty() && amount > 0) Block.popResource(level, pos, resource.toStack(amount));
        }
    }

    // ---- Status shown to players looking at it ----

    public Component status() {
        String key = "stove." + PCReferences.MODID + ".";
        MutableComponent line = Component.empty();
        line.append(heatName()).append("  ");
        if (fuelTicks > 0) {
            long seconds = fuelTicks / 20;
            line.append(Component.literal(String.format("🔥 %d:%02d  ", seconds / 60, seconds % 60)).withStyle(ChatFormatting.GOLD));
        } else {
            line.append(Component.translatable(key + "no_fuel").withStyle(ChatFormatting.GRAY)).append("  ");
        }
        if (tier() == StoveTier.COMMON && doorOpen()) line.append(Component.translatable(key + "firebox_open").withStyle(ChatFormatting.YELLOW)).append("  ");
        if (cooktopUsable()) line.append(cooktop.status());
        return line;
    }

    /** "High", "Heating up", "Cooling down", "Cold". */
    public Component heatName() {
        String key = "stove." + PCReferences.MODID + ".";
        return switch (phase) {
            case HEATING -> Component.translatable(key + "heating_up").withStyle(ChatFormatting.GOLD);
            case COOLING -> Component.translatable(key + "cooling_down").withStyle(ChatFormatting.GRAY);
            default -> heat().displayName();
        };
    }

    // ---- Colours (MowLib tinting, for the blocks that can be dyed) ----

    @Override
    public int getColor(int region) {
        return tints.getColor(region);
    }

    @Override
    public void setColor(int region, int color) {
        tints.setColor(region, color);
    }

    @Override
    public int getTint(int tintIndex) {
        return tints.getTint(tintIndex);
    }

    /** Loads colours only when they changed: CBTintData re-meshes the chunk on clients, and this syncs often. */
    private void loadTints(ValueInput input) {
        for (int region = 0; region < tints.regionCount(); region++) {
            int color = input.getIntOr(region == 0 ? "color" : "color" + region, CBTintBlockEntity.UNDYED);
            if (color != tints.getColor(region)) {
                tints.load(input);
                return;
            }
        }
    }

    // ---- Saving and syncing ----

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        loadTints(input.childOrEmpty("tint"));
        fuelTicks = input.getIntOr("fuel", 0);
        fuelDebt = input.getFloatOr("fuel_debt", 0.0F);
        phase = input.read("phase", Phase.CODEC).orElse(Phase.COLD);
        phaseTicks = input.getIntOr("phase_ticks", 0);
        cooktop.copyFrom(input.read("cooktop", Cooktop.CODEC).orElseGet(Cooktop::new));
        inbox.deserialize(input.childOrEmpty("fuel_inbox"));
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        tints.save(output.child("tint"));
        output.putInt("fuel", fuelTicks);
        output.putFloat("fuel_debt", fuelDebt);
        output.store("phase", Phase.CODEC, phase);
        output.putInt("phase_ticks", phaseTicks);
        output.store("cooktop", Cooktop.CODEC, cooktop);
        inbox.serialize(output.child("fuel_inbox"));
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }

    /** The stove a range's oven/warmer belongs to faces the same way. */
    public Direction facing() {
        return getBlockState().getOptionalValue(BlockStateProperties.HORIZONTAL_FACING).orElse(Direction.NORTH);
    }
}
