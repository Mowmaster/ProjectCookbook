package com.mowmaster.projectcookbook.Dairy;

import com.mowmaster.projectcookbook.Brewing.Ageing;
import com.mowmaster.projectcookbook.Registry.PCBrewing;
import com.mowmaster.projectcookbook.Registry.PCCooking;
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
import net.minecraft.world.item.Items;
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
 * A cheese wheel set down in the world, cake-sized. Like our bottles (BottleEntity) it stands exactly where it was put,
 * on whatever it's on (a slab, the bottom of a shelf block...), so wheels can line custom shelves in an ageing cellar.
 * It keeps ageing as it sits. Right-click it with:
 * <ul>
 * <li>nothing: picks it up (cut or not);</li>
 * <li>a kitchen knife: cuts off a wedge (its quality the wheel's today), like eating a cake; the last wedge takes it;</li>
 * <li>a honeycomb: waxes it (not once it's mouldy); a dye: colours a waxed wheel's wax;</li>
 * <li>blue mould: rubs it into a whole, fresh or young, unwaxed wheel; then a stick or iron nugget pierces it: blue cheese;</li>
 * <li>a bottle label: labels it (named for the label, in its colour).</li>
 * </ul>
 * Hit it to knock it off. It falls if what it stands on goes.
 */
public class CheeseWheelEntity extends BlockAttachedEntity {
    private static final EntityDataAccessor<ItemStack> DATA_WHEEL = SynchedEntityData.defineId(CheeseWheelEntity.class, EntityDataSerializers.ITEM_STACK);
    /** How far below the wheel its support can be. */
    private static final double SUPPORT_REACH = 0.2;

    public CheeseWheelEntity(EntityType<? extends CheeseWheelEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_WHEEL, ItemStack.EMPTY);
    }

    public ItemStack getWheel() {
        return getEntityData().get(DATA_WHEEL);
    }

    public void setWheel(ItemStack wheel) {
        getEntityData().set(DATA_WHEEL, wheel.copyWithCount(1));
    }

    /** Sets a wheel down where it was used on the top of a block. Fails if there's no room there (or another wheel). */
    public static InteractionResult place(UseOnContext context) {
        if (context.getClickedFace() != Direction.UP) return InteractionResult.PASS;
        Level level = context.getLevel();
        Vec3 at = context.getClickLocation();
        AABB box = PCEntities.CHEESE_WHEEL.get().getSpawnAABB(at);
        if (!Cushion.canBePlacedAt(level, box) || !level.getEntitiesOfClass(CheeseWheelEntity.class, box.deflate(0.02)).isEmpty()) return InteractionResult.FAIL;
        ItemStack stack = context.getItemInHand();
        if (level instanceof ServerLevel server) {
            CheeseWheelEntity wheel = new CheeseWheelEntity(PCEntities.CHEESE_WHEEL.get(), server);
            wheel.setWheel(stack);
            wheel.snapTo(at, context.getRotation(), 0.0F);
            server.addFreshEntity(wheel);
            server.playSound(null, at.x, at.y, at.z, SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 0.6F, 1.4F);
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
        spawnAtLocation(level, getWheel().copy());
    }

    @Override
    public ItemStack getPickResult() {
        return getWheel().copy();
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        ItemStack held = player.getItemInHand(hand);
        Level level = level();
        boolean server = !level.isClientSide();
        ItemStack wheel = getWheel().copy();
        long today = Ageing.today(level);

        if (held.isEmpty()) {
            if (server) {
                CheeseWheelItem.refresh(wheel, today);
                player.setItemInHand(hand, wheel);
                level.playSound(null, getX(), getY(), getZ(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.4F, 1.0F);
                discard();
            }
            return InteractionResult.SUCCESS;
        }
        if (held.is(PCCooking.KITCHEN_KNIFE.get())) {
            if (server) {
                ItemStack wedge = CheeseWheelItem.cutWedge(wheel, today);
                if (!player.getInventory().add(wedge)) spawnAtLocation((ServerLevel) level, wedge);
                level.playSound(null, getX(), getY(), getZ(), SoundEvents.WOOD_HIT, SoundSource.PLAYERS, 0.6F, 1.4F);
                held.hurtAndBreak(1, player, hand);
                if (CheeseWheelItem.wedgesLeft(wheel) <= 0) discard();
                else setWheel(wheel);
            }
            return InteractionResult.SUCCESS;
        }
        if (held.is(com.mowmaster.projectcookbook.Registry.PCDairy.BLUE_MOULD.get())) {
            if (!CheeseWheelItem.canInoculate(wheel, today)) return InteractionResult.FAIL;
            if (server) {
                CheeseWheelItem.inoculate(wheel);
                setWheel(wheel);
                held.consume(1, player);
                level.playSound(null, getX(), getY(), getZ(), SoundEvents.BONE_MEAL_USE, SoundSource.PLAYERS, 0.8F, 1.2F);
            }
            return InteractionResult.SUCCESS;
        }
        if (CheeseWheelItem.isPiercer(held) && CheeseWheelItem.isInoculated(wheel)) {
            if (server) {
                CheeseWheelItem.pierce(wheel);
                setWheel(wheel);
                level.playSound(null, getX(), getY(), getZ(), SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES, SoundSource.PLAYERS, 0.8F, 1.4F);
            }
            return InteractionResult.SUCCESS;
        }
        if (held.is(Items.HONEYCOMB)) {
            if (!CheeseWheelItem.canWax(wheel, today)) return InteractionResult.FAIL;
            if (server) {
                CheeseWheelItem.wax(wheel);
                setWheel(wheel);
                held.consume(1, player);
                level.playSound(null, getX(), getY(), getZ(), SoundEvents.HONEYCOMB_WAX_ON, SoundSource.PLAYERS, 1.0F, 1.0F);
            }
            return InteractionResult.SUCCESS;
        }
        int dye = CheeseWheelItem.dyeColor(held);
        if (dye >= 0) {
            if (!CheeseWheelItem.isWaxed(wheel)) return InteractionResult.FAIL;
            if (server) {
                CheeseWheelItem.dye(wheel, dye);
                setWheel(wheel);
                held.consume(1, player);
                level.playSound(null, getX(), getY(), getZ(), SoundEvents.DYE_USE, SoundSource.PLAYERS, 1.0F, 1.0F);
            }
            return InteractionResult.SUCCESS;
        }
        if (held.is(PCBrewing.BOTTLE_LABEL.get())) {
            if (server) {
                CheeseWheelItem.label(wheel, held);
                setWheel(wheel);
                held.consume(1, player);
                level.playSound(null, getX(), getY(), getZ(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1.0F, 1.2F);
            }
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    // ---- Saving ----

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.store("wheel", ItemStack.OPTIONAL_CODEC, getWheel());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        setWheel(input.read("wheel", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY));
    }
}
