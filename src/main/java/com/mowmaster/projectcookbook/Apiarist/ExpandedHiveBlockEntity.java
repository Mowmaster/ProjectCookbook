package com.mowmaster.projectcookbook.Apiarist;

import com.mowmaster.projectcookbook.Registry.PCBlockEntities;
import com.mowmaster.projectcookbook.Registry.PCDataComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.animal.bee.Bee;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.entity.BeehiveBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * An expanded beehive's bees: a vanilla hive's, but it houses more of them (3, and one more for each smoker tier it's
 * been smoked with by an Apiarist good enough to use it: ExpandedHiveBlock.upgrade). Bees find it as they find any
 * hive (it's a bee home).
 *
 * A campfire under it for a long while (over a day) makes the bees sluggish: they're slower to leave, so honey comes
 * slower. Smokers don't.
 */
public class ExpandedHiveBlockEntity extends BeehiveBlockEntity {
    public static final int BASE_CAPACITY = 3;
    /** Ticks of campfire smoke after which the bees get sluggish (a day). */
    public static final int SLUGGISH_AFTER = 24000;

    private int capacity = BASE_CAPACITY;
    private int campfireTicks;

    public ExpandedHiveBlockEntity(BlockPos pos, BlockState state) {
        super(pos, state);
    }

    // Our own type (vanilla's beehive type is fixed in the constructor): it's saved and loaded as ours
    @Override
    public BlockEntityType<?> getType() {
        return PCBlockEntities.EXPANDED_HIVE.get();
    }

    @Override
    public Holder<BlockEntityType<?>> typeHolder() {
        return PCBlockEntities.EXPANDED_HIVE.get().builtInRegistryHolder();
    }

    @Override
    public boolean isValidBlockState(BlockState state) {
        return PCBlockEntities.EXPANDED_HIVE.get().isValid(state);
    }

    public int capacity() {
        return capacity;
    }

    public void setCapacity(int capacity) {
        this.capacity = Math.max(BASE_CAPACITY, capacity);
        setChanged();
    }

    public boolean isSluggish() {
        return campfireTicks > SLUGGISH_AFTER;
    }

    @Override
    public boolean isFull() {
        return getOccupantCount() >= capacity;
    }

    /** Vanilla stops at 3: past that, store the bee as vanilla would. */
    @Override
    public void addOccupant(Bee bee) {
        if (getOccupantCount() < BASE_CAPACITY) {
            super.addOccupant(bee);
            return;
        }
        if (getOccupantCount() >= capacity || level == null) return;
        bee.stopRiding();
        bee.ejectPassengers();
        bee.dropLeash();
        storeBee(Occupant.of(bee));
        BlockPos pos = getBlockPos();
        level.playSound(null, pos.getX(), pos.getY(), pos.getZ(), SoundEvents.BEEHIVE_ENTER, SoundSource.BLOCKS, 1.0F, 1.0F);
        level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(bee, getBlockState()));
        bee.discard();
        super.setChanged();
    }

    /** Vanilla's ticking, unless the bees are sluggish from long campfire smoke (then only half the time). */
    public static void tick(Level level, BlockPos pos, BlockState state, ExpandedHiveBlockEntity hive) {
        if (CampfireBlock.isSmokeyPos(level, pos)) hive.campfireTicks++;
        else hive.campfireTicks = 0;
        if (hive.isSluggish() && level.getRandom().nextBoolean()) return;
        BeehiveBlockEntity.serverTick(level, pos, state, hive);
    }

    // ---- Saving, and keeping its size as an item ----

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        capacity = Math.max(BASE_CAPACITY, input.getIntOr("capacity", BASE_CAPACITY));
        campfireTicks = input.getIntOr("campfire_ticks", 0);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("capacity", capacity);
        output.putInt("campfire_ticks", campfireTicks);
    }

    @Override
    protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        Integer stored = components.get(PCDataComponents.HIVE_CAPACITY.get());
        if (stored != null) capacity = Math.max(BASE_CAPACITY, stored);
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        components.set(PCDataComponents.HIVE_CAPACITY.get(), capacity);
    }
}
