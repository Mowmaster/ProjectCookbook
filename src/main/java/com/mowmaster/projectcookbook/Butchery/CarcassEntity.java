package com.mowmaster.projectcookbook.Butchery;

import com.mowmaster.projectcookbook.Registry.PCDataComponents;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The body of a mob killed with a butcher's knife, lying where it fell and drawn as that mob (CarcassRenderer).
 * Right-click it to pick it up as a carcass item. It goes away after a while, like dropped items.
 */
public class CarcassEntity extends Entity {
    private static final EntityDataAccessor<ItemStack> DATA_CARCASS = SynchedEntityData.defineId(CarcassEntity.class, EntityDataSerializers.ITEM_STACK);
    private static final int LIFETIME = 20 * 60 * 10;
    /** Ticks before walking into it picks it up, so it doesn't vanish the moment the mob dies. */
    private static final int PICKUP_DELAY = 20;

    private int age;

    public CarcassEntity(EntityType<? extends CarcassEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_CARCASS, ItemStack.EMPTY);
    }

    public ItemStack getCarcass() {
        return getEntityData().get(DATA_CARCASS);
    }

    public void setCarcass(ItemStack carcass) {
        getEntityData().set(DATA_CARCASS, carcass.copyWithCount(1));
    }

    public @Nullable CarcassMob mob() {
        return getCarcass().get(PCDataComponents.CARCASS.get());
    }

    /** As big as the mob was, lying on its side. */
    @Override
    public EntityDimensions getDimensions(Pose pose) {
        if (getEntityData() == null) return super.getDimensions(pose); // during construction
        CarcassMob mob = mob();
        EntityType<?> type = mob != null ? mob.entityType() : null;
        if (type == null) return super.getDimensions(pose);
        EntityDimensions alive = type.getDimensions();
        // A little bigger than the body, so clicking anywhere on it picks it up
        return EntityDimensions.scalable(Math.max(alive.width(), alive.height()) + 0.2F, Math.max(Math.min(alive.width(), alive.height()), 0.5F));
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
        super.onSyncedDataUpdated(accessor);
        if (DATA_CARCASS.equals(accessor)) refreshDimensions();
    }

    @Override
    public void tick() {
        super.tick();
        // Only the server moves it (26.3 doesn't let clients simulate other entities); clients get its position.
        if (level().isClientSide()) return;
        // Falls and slides to a stop, like a dropped item
        applyGravity();
        move(MoverType.SELF, getDeltaMovement());
        setDeltaMovement(getDeltaMovement().multiply(0.6, 0.98, 0.6));
        if (onGround()) setDeltaMovement(getDeltaMovement().multiply(0.5, 0.0, 0.5));
        if (++age >= LIFETIME) discard();
    }

    @Override
    protected double getDefaultGravity() {
        return 0.04;
    }

    @Override
    public boolean isPickable() {
        return true;
    }

    /** Right-click: pick it up. */
    @Override
    public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (!level().isClientSide()) pickUp(player, true);
        return InteractionResult.SUCCESS;
    }

    /** Walking into it picks it up too, like a dropped item (if there's room). */
    @Override
    public void playerTouch(Player player) {
        if (!level().isClientSide() && age >= PICKUP_DELAY && !player.isSpectator()) pickUp(player, false);
    }

    private void pickUp(Player player, boolean dropIfFull) {
        if (isRemoved()) return;
        ItemStack carcass = getCarcass().copy();
        if (!player.getInventory().add(carcass)) {
            if (!dropIfFull) return;
            Block.popResource(level(), blockPosition(), carcass);
        }
        level().playSound(null, getX(), getY(), getZ(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.6F, 0.8F);
        discard();
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return false;
    }

    @Override
    public ItemStack getPickResult() {
        return getCarcass().copy();
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        output.store("carcass", ItemStack.OPTIONAL_CODEC, getCarcass());
        output.putInt("age", age);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        setCarcass(input.read("carcass", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY));
        age = input.getIntOr("age", 0);
    }
}
