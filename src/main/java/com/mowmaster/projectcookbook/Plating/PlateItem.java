package com.mowmaster.projectcookbook.Plating;

import com.mowmaster.projectcookbook.Registry.PCDataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

/**
 * A plate item. A plate carrying a meal can be eaten from in hand: right-click for an instant bite, or with
 * silverware in the other hand for the eating animation. Placing it puts the plate down with its meal.
 */
public class PlateItem extends BlockItem {
    public static final int EAT_TICKS = 24;

    public PlateItem(Block block, Properties properties) {
        super(block, properties);
    }

    public PlateTier tier() {
        return getBlock() instanceof PlateBlock plate ? plate.tier() : PlateTier.WOOD;
    }

    public static boolean hasMeal(ItemStack stack) {
        PlateContents contents = stack.get(PCDataComponents.PLATE_CONTENTS.get());
        return contents != null && !contents.isFinished() && !PlateBlock.isDirty(stack);
    }

    private static InteractionHand otherHand(InteractionHand hand) {
        return hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
    }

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
            if (!plateItem.tier().isEdible()) PlateBlock.setDirty(plate, true);
        }
        if (plate != stack) {
            PlateEating.give(player, plate, level, player.blockPosition());
        }
        return stack;
    }
}
