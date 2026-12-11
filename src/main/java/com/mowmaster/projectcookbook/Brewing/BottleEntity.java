package com.mowmaster.projectcookbook.Brewing;

import com.mowmaster.projectcookbook.Registry.PCEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.BlockAttachedEntity;
import net.minecraft.world.entity.decoration.Cushion;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * A bottle set down in the world (any of ours, full or empty): like a cushion it stands exactly where it was put, on
 * whatever it's on (a slab, a trapdoor, the bottom of a shelf block...), so several fit on one block and they can go
 * inside other blocks: display shelves. Full bottles go down with sneak and right-click; empty ones with a right-click.
 * Left-click it to pick it up. It falls if what it stands on goes.
 */
public class BottleEntity extends BlockAttachedEntity {
    private static final EntityDataAccessor<ItemStack> DATA_BOTTLE = SynchedEntityData.defineId(BottleEntity.class, EntityDataSerializers.ITEM_STACK);
    /** How far below the bottle its support can be. */
    private static final double SUPPORT_REACH = 0.2;

    public BottleEntity(EntityType<? extends BottleEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_BOTTLE, ItemStack.EMPTY);
    }

    public ItemStack getBottle() {
        return getEntityData().get(DATA_BOTTLE);
    }

    public void setBottle(ItemStack bottle) {
        getEntityData().set(DATA_BOTTLE, bottle.copyWithCount(1));
    }

    /** Sets a bottle down where it was used on the top of a block. Fails if there's no room there (or another bottle). */
    public static InteractionResult place(UseOnContext context) {
        if (context.getClickedFace() != Direction.UP) return InteractionResult.PASS;
        Level level = context.getLevel();
        Vec3 at = context.getClickLocation();
        AABB box = PCEntities.BOTTLE.get().getSpawnAABB(at);
        if (!Cushion.canBePlacedAt(level, box) || !level.getEntitiesOfClass(BottleEntity.class, box.deflate(0.02)).isEmpty()) return InteractionResult.FAIL;
        ItemStack stack = context.getItemInHand();
        if (level instanceof ServerLevel server) {
            BottleEntity bottle = new BottleEntity(PCEntities.BOTTLE.get(), server);
            bottle.setBottle(stack);
            bottle.snapTo(at, context.getRotation(), 0.0F);
            server.addFreshEntity(bottle);
            server.playSound(null, at.x, at.y, at.z, SoundEvents.DECORATED_POT_INSERT, SoundSource.BLOCKS, 0.5F, 1.6F);
            server.gameEvent(context.getPlayer(), GameEvent.ENTITY_PLACE, at);
        }
        stack.consume(1, context.getPlayer());
        return InteractionResult.SUCCESS;
    }

    // ---- Standing on things ----

    @Override
    protected void recalculateBoundingBox() {
        setBoundingBox(makeBoundingBox());
    }

    /** Stays as long as anything is under it: a block's top (any shape) a little way below. */
    @Override
    public boolean survives() {
        AABB box = getBoundingBox();
        AABB below = new AABB(box.minX, box.minY - SUPPORT_REACH, box.minZ, box.maxX, box.minY + 0.01, box.maxZ);
        for (BlockPos pos : BlockPos.betweenClosed(Mth.floor(below.minX), Mth.floor(below.minY), Mth.floor(below.minZ),
                Mth.floor(below.maxX), Mth.floor(below.maxY), Mth.floor(below.maxZ))) {
            VoxelShape shape = level().getBlockState(pos).getShape(level(), pos);
            if (!shape.isEmpty() && shape.bounds().move(pos.getX(), pos.getY(), pos.getZ()).intersects(below)) return true;
        }
        return false;
    }

    @Override
    public boolean isIgnoringBlockTriggers() {
        return true;
    }

    @Override
    public void dropItem(ServerLevel level, @Nullable Entity breaker) {
        if (breaker instanceof Player player && player.getAbilities().instabuild) return;
        spawnAtLocation(level, getBottle().copy());
    }

    @Override
    public ItemStack getPickResult() {
        return getBottle().copy();
    }

    /** Left-click: picks it up, into the inventory (right-click puts in, left-click takes out). */
    @Override
    public boolean skipAttackInteraction(Entity attacker) {
        if (!(attacker instanceof Player player)) return super.skipAttackInteraction(attacker);
        if (!level().mayInteract(player, blockPosition())) return true;
        if (level() instanceof ServerLevel server) {
            if (!player.getInventory().add(getBottle().copy())) spawnAtLocation(server, getBottle().copy());
            server.playSound(null, getX(), getY(), getZ(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.4F, 1.2F);
            discard();
        }
        return true;
    }

    // ---- Saving ----

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.store("bottle", ItemStack.OPTIONAL_CODEC, getBottle());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        setBottle(input.read("bottle", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY));
    }
}
