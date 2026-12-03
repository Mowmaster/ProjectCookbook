package com.mowmaster.projectcookbook.Cooking;

import com.mowmaster.mowlib.tint.CBTintBlockEntity;
import com.mowmaster.mowlib.tint.CBTintData;
import com.mowmaster.mowlib.tint.IColorableBlock;
import com.mowmaster.mowlib.tint.ITintHolder;
import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.PCServerConfig;
import com.mowmaster.projectcookbook.Registry.PCBlockEntities;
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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * An oven (on a brick stove) or a range's oven/warmer (beside its stove, same tier, same facing). Finds its stove and
 * how far along the range it is, and takes its heat from it:
 * <ul>
 * <li>Brick oven: the oven bakes at the stove's heat.</li>
 * <li>Cast iron: next to the stove, a burner one heat lower and an oven at the stove's heat; one further, a burner two
 *     lower and a warmer.</li>
 * <li>Fine and exquisite: a burner one heat lower, an oven at that heat, and a warmer.</li>
 * </ul>
 * Not connected to a stove, it's cold.
 */
public class OvenWarmerBlockEntity extends BlockEntity implements CooktopHolder, ITintHolder {
    private static final int SCAN_INTERVAL = 20;

    private final Cooktop cooktop = new Cooktop();
    private final OvenCompartment oven = new OvenCompartment();
    private final WarmerCompartment warmer = new WarmerCompartment();
    private @Nullable BlockPos stovePos;
    /** How far along the range from the stove (1 or 2; 0 for an oven sitting on a brick stove). */
    private int distance = -1;
    private int lastStage = Integer.MIN_VALUE;
    /** Dyed colours (fine and exquisite units). */
    private final CBTintData tints;

    public OvenWarmerBlockEntity(BlockPos pos, BlockState state) {
        super(PCBlockEntities.OVEN_WARMER.get(), pos, state);
        this.tints = new CBTintData(this, state.getBlock() instanceof IColorableBlock colorable ? colorable.getTintRegionCount() : 0);
    }

    public @Nullable OvenWarmerBlock block() {
        return getBlockState().getBlock() instanceof OvenWarmerBlock unit ? unit : null;
    }

    public StoveTier tier() {
        OvenWarmerBlock block = block();
        return block != null ? block.tier() : StoveTier.POOR;
    }

    public OvenCompartment oven() {
        return oven;
    }

    public WarmerCompartment warmer() {
        return warmer;
    }

    // ---- Finding the stove ----

    private Direction facing() {
        return getBlockState().getOptionalValue(BlockStateProperties.HORIZONTAL_FACING).orElse(Direction.NORTH);
    }

    private void scan() {
        stovePos = null;
        distance = -1;
        if (level == null) return;
        StoveTier tier = tier();
        if (getBlockState().getBlock() instanceof PoorOvenBlock) {
            BlockPos below = worldPosition.below();
            if (level.getBlockState(below).getBlock() instanceof PoorStoveBlock) {
                stovePos = below;
                distance = 0;
            }
            return;
        }
        Direction facing = facing();
        for (Direction side : new Direction[] {facing.getClockWise(), facing.getCounterClockWise()}) {
            for (int step = 1; step <= tier.unitsPerSide(); step++) {
                BlockPos pos = worldPosition.relative(side, step);
                BlockState state = level.getBlockState(pos);
                boolean sameFacing = state.getOptionalValue(BlockStateProperties.HORIZONTAL_FACING).orElse(null) == facing;
                if (state.getBlock() instanceof StoveBlock stove && stove.tier() == tier && sameFacing) {
                    stovePos = pos;
                    distance = step;
                    return;
                }
                if (!(state.getBlock() instanceof OvenWarmerBlock unit && unit.tier() == tier && sameFacing)) break;
            }
        }
    }

    public @Nullable StoveBlockEntity stove() {
        return stovePos != null && level != null && level.getBlockEntity(stovePos) instanceof StoveBlockEntity stove ? stove : null;
    }

    public Heat stoveHeat() {
        StoveBlockEntity stove = stove();
        return stove != null ? stove.heat() : Heat.COLD;
    }

    /** Which boxes this unit has, from its place in the range. */
    public boolean hasBox(OvenBox box) {
        if (distance < 0) return box == OvenBox.OVEN;
        return switch (tier()) {
            case POOR -> box == OvenBox.OVEN;
            case COMMON -> box == (distance >= 2 ? OvenBox.WARMER : OvenBox.OVEN);
            case FINE, EXQUISITE -> true;
        };
    }

    public Heat ovenHeat() {
        if (!hasBox(OvenBox.OVEN)) return Heat.COLD;
        return tier().usesDial() ? burnerHeat() : stoveHeat();
    }

    public boolean doorOpen(OvenBox box) {
        OvenWarmerBlock block = block();
        return block != null && getBlockState().getValue(block.door(box));
    }

    // ---- The burner ----

    @Override
    public Cooktop cooktop() {
        return cooktop;
    }

    @Override
    public boolean cooktopUsable() {
        OvenWarmerBlock block = block();
        return block != null && block.hasCooktop();
    }

    @Override
    public Heat burnerHeat() {
        if (!cooktopUsable() || distance < 1) return Heat.COLD;
        return stoveHeat().lower(distance);
    }

    // ---- Taking food out ----

    /** Food out of a box's door (or, if this unit's place in the range changed, out of the other box behind it). */
    public ItemStack takeOut(OvenBox box, Level level) {
        OvenBox first = box;
        OvenBox second = box == OvenBox.OVEN ? OvenBox.WARMER : OvenBox.OVEN;
        boolean single = !(block() instanceof DualOvenWarmerBlock);
        for (OvenBox each : single ? List.of(first, second) : List.of(first)) {
            ItemStack taken = each == OvenBox.OVEN ? oven.takeOne(level) : warmer.takeOne();
            if (!taken.isEmpty()) return taken;
        }
        return ItemStack.EMPTY;
    }

    // ---- Ticking ----

    public static void tick(Level level, BlockPos pos, BlockState state, OvenWarmerBlockEntity unit) {
        // Look for the stove once a second (twice while not connected), each unit on its own tick
        int interval = unit.distance < 0 ? SCAN_INTERVAL / 2 : SCAN_INTERVAL;
        if (Math.floorMod(level.getGameTime() + pos.asLong(), interval) == 0) unit.scan();

        if (unit.cooktopUsable() && unit.cooktop.hasCookware()) {
            boolean fire = unit.cooktop.tick(unit.burnerHeat(), unit.tier().fireAt());
            if (fire && !level.isClientSide() && PCServerConfig.KITCHEN_FIRES.getAsBoolean()) {
                unit.cooktop.clearContents();
                unit.changed();
            }
        }
        if (unit.hasBox(OvenBox.OVEN)) unit.oven.tick(unit.ovenHeat(), unit.doorOpen(OvenBox.OVEN));
        if (level.isClientSide()) return;

        boolean keepWarm = unit.hasBox(OvenBox.WARMER) && !unit.doorOpen(OvenBox.WARMER) && unit.stoveHeat().isOn();
        if (unit.warmer.tick(level, keepWarm)) unit.setChanged();

        boolean lit = unit.burnerHeat().isOn() || unit.ovenHeat().isOn();
        if (state.getValue(BlockStateProperties.LIT) != lit) level.setBlock(pos, state.setValue(BlockStateProperties.LIT, lit), Block.UPDATE_ALL);

        int stage = unit.stage();
        if (stage != unit.lastStage || level.getGameTime() % 40 == 0) {
            unit.lastStage = stage;
            unit.changed();
        } else {
            unit.setChanged();
        }
    }

    private int stage() {
        int stage = distance * 7 + stoveHeat().ordinal();
        stage = stage * 31 + cooktop.stage();
        stage = stage * 31 + oven.stage();
        return stage * 31 + warmer.stacks().size();
    }

    @Override
    public void changed() {
        setChanged();
        if (level != null && !level.isClientSide()) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (level == null) return;
        cooktop.dropContents(level, pos);
        oven.drop(level, pos);
        warmer.drop(level, pos);
    }

    // ---- Status shown to players looking at it ----

    public Component status() {
        String key = "stove." + PCReferences.MODID + ".";
        MutableComponent line = Component.empty();
        if (distance < 0) return line.append(Component.translatable(key + "no_stove").withStyle(ChatFormatting.GRAY));
        if (cooktopUsable()) {
            line.append(Component.translatable(key + "burner", burnerHeat().displayName())).append("  ");
            if (cooktop.hasCookware()) line.append(cooktop.status()).append("  ");
        }
        if (hasBox(OvenBox.OVEN)) {
            line.append(Component.translatable(key + "oven", ovenHeat().displayName()).withStyle(ChatFormatting.WHITE));
            if (doorOpen(OvenBox.OVEN)) line.append(" ").append(Component.translatable(key + "door_open").withStyle(ChatFormatting.YELLOW));
            for (CookingSlot slot : oven.slots()) line.append(" ").append(Cooktop.progressBar(slot.ratio(), slot.doneness()));
            line.append("  ");
        }
        if (hasBox(OvenBox.WARMER)) {
            boolean warming = !doorOpen(OvenBox.WARMER) && stoveHeat().isOn();
            line.append(Component.translatable(key + "warmer", warmer.stacks().size(), WarmerCompartment.SLOTS).withStyle(ChatFormatting.WHITE)).append(" ")
                    .append(Component.translatable(key + (warming ? "keeping_warm" : "cooling")).withStyle(warming ? ChatFormatting.GOLD : ChatFormatting.GRAY));
        }
        return line;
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
        cooktop.copyFrom(input.read("cooktop", Cooktop.CODEC).orElseGet(Cooktop::new));
        oven.load(input.read("oven", OvenCompartment.CODEC).orElse(List.of()));
        warmer.load(input.read("warmer", WarmerCompartment.CODEC).orElse(List.of()));
        distance = input.getIntOr("distance", -1);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        tints.save(output.child("tint"));
        output.store("cooktop", Cooktop.CODEC, cooktop);
        output.store("oven", OvenCompartment.CODEC, List.copyOf(oven.slots()));
        output.store("warmer", WarmerCompartment.CODEC, List.copyOf(warmer.stacks()));
        output.putInt("distance", distance);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }
}
