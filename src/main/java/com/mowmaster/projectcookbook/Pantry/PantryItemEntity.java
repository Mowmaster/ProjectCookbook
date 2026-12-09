package com.mowmaster.projectcookbook.Pantry;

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
import net.minecraft.world.damagesource.DamageSource;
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
 * A spice jar or measuring tool set down in the world, standing exactly where it was put (as a bottle does: on a slab,
 * a shelf, inside other blocks). Clicks never knock it over, they work with it: a jar is a kitchen container (Pantry:
 * right-click puts in, left-click takes out; measuring tools scoop with a left-click and level and pour back with a
 * right-click). Sneak and right-click it empty-handed to pick it up. It falls if what
 * it stands on goes.
 */
public class PantryItemEntity extends BlockAttachedEntity {
    private static final EntityDataAccessor<ItemStack> DATA_ITEM = SynchedEntityData.defineId(PantryItemEntity.class, EntityDataSerializers.ITEM_STACK);
    private static final double SUPPORT_REACH = 0.2;

    public PantryItemEntity(EntityType<? extends PantryItemEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_ITEM, ItemStack.EMPTY);
    }

    public ItemStack getItem() {
        return getEntityData().get(DATA_ITEM);
    }

    public void setItem(ItemStack stack) {
        getEntityData().set(DATA_ITEM, stack.copyWithCount(1));
    }

    /** A jar as a container (null for a measuring tool). Changes are written back to the entity. */
    public @Nullable PantryContainer container() {
        ItemStack jar = getItem().copy();
        if (!(jar.getItem() instanceof SpiceJarItem)) return null;
        return SpiceJarItem.container(jar, () -> setItem(jar));
    }

    /** Sets a jar or measuring tool down where it was used on the top of a block. */
    public static InteractionResult place(UseOnContext context) {
        if (context.getClickedFace() != Direction.UP) return InteractionResult.PASS;
        Level level = context.getLevel();
        Vec3 at = context.getClickLocation();
        AABB box = PCEntities.PANTRY_ITEM.get().getSpawnAABB(at);
        if (!Cushion.canBePlacedAt(level, box) || !level.getEntitiesOfClass(PantryItemEntity.class, box.deflate(0.02)).isEmpty()) return InteractionResult.FAIL;
        ItemStack stack = context.getItemInHand();
        if (level instanceof ServerLevel server) {
            PantryItemEntity placed = new PantryItemEntity(PCEntities.PANTRY_ITEM.get(), server);
            placed.setItem(stack);
            placed.snapTo(at, context.getRotation(), 0.0F);
            server.addFreshEntity(placed);
            server.playSound(null, at.x, at.y, at.z, SoundEvents.DECORATED_POT_INSERT, SoundSource.BLOCKS, 0.5F, 1.6F);
            server.gameEvent(context.getPlayer(), GameEvent.ENTITY_PLACE, at);
        }
        stack.consume(1, context.getPlayer());
        return InteractionResult.SUCCESS;
    }

    // ---- Right-click: put in, scoop, pour back, label; sneak empty-handed picks it up ----

    @Override
    public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        ItemStack held = player.getItemInHand(hand);
        boolean server = !level().isClientSide();
        if (held.isEmpty()) {
            if (!player.isShiftKeyDown()) return InteractionResult.PASS;
            if (server) {
                player.setItemInHand(hand, getItem().copy());
                level().playSound(null, getX(), getY(), getZ(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.4F, 1.2F);
                discard();
            }
            return InteractionResult.SUCCESS;
        }
        PantryContainer container = container();
        if (container == null) return InteractionResult.PASS;
        boolean done;
        if (held.getItem() instanceof MeasuringToolItem) {
            // A filled one: level it off, then pour it back (sneak: pour it all back at once). An empty one scoops with a left-click.
            if (MeasuringToolItem.contents(held).isEmpty()) return InteractionResult.PASS;
            done = server && (player.isShiftKeyDown() ? Pantry.pourBack(container, held) : Pantry.levelOrPour(container, held));
            if (!server) return InteractionResult.SUCCESS;
        } else if (Pantry.isLabel(held)) {
            if (container.label() != null) return InteractionResult.FAIL;
            if (server && Pantry.label(container)) held.consume(1, player);
            done = true;
        } else if (Pantry.isShears(held)) {
            if (container.label() == null) return InteractionResult.PASS;
            if (server) {
                ItemStack label = Pantry.unlabel(container);
                if (!player.getInventory().add(label)) spawnAtLocation((ServerLevel) level(), label);
                level().playSound(null, getX(), getY(), getZ(), SoundEvents.SHEEP_SHEAR, SoundSource.PLAYERS, 0.5F, 1.4F);
            }
            done = true;
        } else if (PantryIngredient.of(held) != null) {
            if (!Pantry.accepts(container, held.getItem())) return InteractionResult.FAIL;
            if (server) Pantry.insertStack(container, held);
            done = true;
        } else {
            return InteractionResult.PASS;
        }
        if (done && server) level().playSound(null, getX(), getY(), getZ(), SoundEvents.SAND_PLACE, SoundSource.PLAYERS, 0.4F, 1.6F);
        return InteractionResult.SUCCESS;
    }

    // ---- Left-click: take out (an empty measuring tool scoops, heaped; sneaking, level); never knocks it over ----

    @Override
    public boolean skipAttackInteraction(Entity attacker) {
        if (!(attacker instanceof Player player) || level().isClientSide()) return true;
        PantryContainer container = container();
        if (container == null) return true;
        ItemStack held = player.getMainHandItem();
        if (held.getItem() instanceof MeasuringToolItem) {
            if (Pantry.scoop(container, held, !player.isShiftKeyDown())) level().playSound(null, getX(), getY(), getZ(), SoundEvents.SAND_BREAK, SoundSource.PLAYERS, 0.3F, 1.6F);
        } else if (held.isEmpty()) {
            ItemStack taken = Pantry.take(container, player.isShiftKeyDown() ? 64 : 1);
            if (!taken.isEmpty()) {
                if (!player.getInventory().add(taken)) spawnAtLocation((ServerLevel) level(), taken);
                level().playSound(null, getX(), getY(), getZ(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.3F, 1.4F);
            }
        }
        return true;
    }

    /** Players can't break it by hitting it; anything else (an explosion) can. */
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (source.getEntity() instanceof Player) return false;
        return super.hurtServer(level, source, amount);
    }

    // ---- Standing on things ----

    @Override
    protected void recalculateBoundingBox() {
        setBoundingBox(makeBoundingBox());
    }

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
        spawnAtLocation(level, getItem().copy());
    }

    @Override
    public ItemStack getPickResult() {
        return getItem().copy();
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.store("item", ItemStack.OPTIONAL_CODEC, getItem());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        setItem(input.read("item", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY));
    }
}
