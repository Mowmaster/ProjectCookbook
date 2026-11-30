package com.mowmaster.projectcookbook.Plating;

import com.mowmaster.projectcookbook.Registry.PCDataComponents;
import com.mowmaster.projectcookbook.Registry.PCEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Unit;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.Cushion;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A plate. Right-click the top of anything to set it down (a PlateEntity, resting at that exact height like a vanilla
 * cushion, so pressure plates or trapdoors on fences make a table). A plate carrying a meal can also be eaten from in
 * hand: right-click for an instant bite, or with silverware in the other hand for the eating animation.
 * A finished meal leaves the plate messy (projectcookbook:dirty) until it's washed in a water cauldron.
 */
public class PlateItem extends Item {
    public static final int EAT_TICKS = 24;

    private final PlateTier tier;

    public PlateItem(PlateTier tier, Properties properties) {
        super(properties);
        this.tier = tier;
    }

    public PlateTier tier() {
        return tier;
    }

    // ---- Helpers for plate stacks ----

    public static boolean isPlate(ItemStack stack) {
        return stack.getItem() instanceof PlateItem;
    }

    public static boolean isDirty(ItemStack stack) {
        return stack.has(PCDataComponents.DIRTY.get());
    }

    /** Messy or clean. A washed plate has no component at all, so it stacks with new ones. */
    public static void setDirty(ItemStack stack, boolean dirty) {
        if (dirty) stack.set(PCDataComponents.DIRTY.get(), Unit.INSTANCE);
        else stack.remove(PCDataComponents.DIRTY.get());
    }

    /** Items that can be served on a plate: anything edible that isn't itself a plate. */
    public static boolean canServe(ItemStack stack) {
        return !stack.isEmpty() && stack.has(DataComponents.FOOD) && !isPlate(stack);
    }

    public static boolean hasMeal(ItemStack stack) {
        PlateContents contents = stack.get(PCDataComponents.PLATE_CONTENTS.get());
        return contents != null && !contents.isFinished() && !isDirty(stack);
    }

    private static InteractionHand otherHand(InteractionHand hand) {
        return hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
    }

    // ---- Setting it down ----

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (context.getClickedFace() != Direction.UP) return InteractionResult.PASS;
        Level level = context.getLevel();
        BlockPos pos = new BlockPlaceContext(context).getClickedPos();
        Vec3 at = Vec3.atCenterOfWithY(pos, context.getClickLocation().y);
        AABB box = PCEntities.PLATE.get().getSpawnAABB(at);
        if (!Cushion.canBePlacedAt(level, box) || !level.getEntitiesOfClass(PlateEntity.class, box).isEmpty()) {
            return InteractionResult.FAIL;
        }

        ItemStack stack = context.getItemInHand();
        if (level instanceof ServerLevel serverLevel) {
            PlateEntity plate = new PlateEntity(PCEntities.PLATE.get(), serverLevel);
            plate.setPlate(stack);
            plate.snapTo(at, context.getRotation(), 0.0F);
            serverLevel.addFreshEntity(plate);
            serverLevel.playSound(null, at.x, at.y, at.z, SoundEvents.ITEM_FRAME_PLACE, SoundSource.BLOCKS, 0.75F, 1.2F);
            serverLevel.gameEvent(context.getPlayer(), GameEvent.ENTITY_PLACE, at);
        }
        stack.consume(1, context.getPlayer());
        return InteractionResult.SUCCESS;
    }

    // ---- Eating from it in hand ----

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!hasMeal(stack)) return super.use(level, player, hand); // a bare trencher is eaten like bread
        PlateContents contents = stack.get(PCDataComponents.PLATE_CONTENTS.get());
        if (!PlateEating.canEat(player, contents)) {
            if (!level.isClientSide()) PlateEating.tooFull(player);
            return InteractionResult.FAIL;
        }
        if (player.getItemInHand(otherHand(hand)).getItem() instanceof SilverwareItem) {
            player.startUsingItem(hand);
            return InteractionResult.CONSUME;
        }
        if (level instanceof ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer) {
            player.setItemInHand(hand, biteStack(serverLevel, serverPlayer, stack));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public ItemUseAnimation getUseAnimation(ItemStack stack) {
        return hasMeal(stack) ? ItemUseAnimation.EAT : super.getUseAnimation(stack);
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return hasMeal(stack) ? EAT_TICKS : super.getUseDuration(stack, entity);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (!hasMeal(stack)) return super.finishUsingItem(stack, level, entity);
        if (level instanceof ServerLevel serverLevel && entity instanceof ServerPlayer player) {
            return biteStack(serverLevel, player, stack);
        }
        return stack;
    }

    /**
     * One bite of the meal on a held plate (server). Returns the stack to keep in hand. A finished meal leaves
     * a messy plate (a trencher stays a trencher). Only one plate of a stack is eaten from.
     */
    public static ItemStack biteStack(ServerLevel level, ServerPlayer player, ItemStack stack) {
        if (!(stack.getItem() instanceof PlateItem plateItem)) return stack;
        PlateContents contents = stack.get(PCDataComponents.PLATE_CONTENTS.get());
        if (contents == null) return stack;

        PlateEating.BiteResult result = PlateEating.bite(level, player, contents, plateItem.tier(), PlateEating.mouth(player));
        if (!result.ate()) return stack;

        ItemStack plate = stack.getCount() > 1 ? stack.split(1) : stack;
        if (result.contents() != null) {
            plate.set(PCDataComponents.PLATE_CONTENTS.get(), result.contents());
        } else {
            plate.remove(PCDataComponents.PLATE_CONTENTS.get());
            if (!plateItem.tier().isEdible()) setDirty(plate, true);
        }
        if (plate != stack) {
            PlateEating.give(player, plate, level, player.blockPosition());
        }
        return stack;
    }
}
