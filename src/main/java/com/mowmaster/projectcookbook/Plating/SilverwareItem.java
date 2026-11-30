package com.mowmaster.projectcookbook.Plating;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Silverware: eat from a plate with the eating animation. Right-click a placed plate with it (or with it in the off
 * hand and an empty main hand), or right-click with it while holding a served plate in the other hand. Each use is
 * one bite, taken when the animation finishes. Eating without silverware is an instant bite with no animation.
 */
public class SilverwareItem extends Item {
    public static final int EAT_TICKS = 24;
    private static final double REACH = 6.0;

    /** The placed plate each player is eating from; no entry means the plate in their other hand. */
    private static final Map<Player, BlockPos> TARGETS = new WeakHashMap<>();

    public SilverwareItem(Properties properties) {
        super(properties);
    }

    public static void startEating(Player player, InteractionHand hand, @Nullable BlockPos plate) {
        if (plate != null) TARGETS.put(player, plate.immutable());
        else TARGETS.remove(player);
        player.startUsingItem(hand);
    }

    private static InteractionHand otherHand(InteractionHand hand) {
        return hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null || !(context.getLevel().getBlockEntity(context.getClickedPos()) instanceof PlateBlockEntity plate)
                || plate.getBlockState().getValue(PlateBlock.DIRTY)) {
            return InteractionResult.PASS;
        }
        if (!PlateEating.canEat(player, plate.contents())) {
            if (plate.contents() != null && !context.getLevel().isClientSide()) PlateEating.tooFull(player);
            return InteractionResult.PASS;
        }
        startEating(player, context.getHand(), context.getClickedPos());
        return InteractionResult.CONSUME;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack plate = player.getItemInHand(otherHand(hand));
        if (!PlateItem.hasMeal(plate)) return InteractionResult.PASS;
        if (!PlateEating.canEat(player, plate.get(com.mowmaster.projectcookbook.Registry.PCDataComponents.PLATE_CONTENTS.get()))) {
            if (!level.isClientSide()) PlateEating.tooFull(player);
            return InteractionResult.FAIL;
        }
        startEating(player, hand, null);
        return InteractionResult.CONSUME;
    }

    @Override
    public ItemUseAnimation getUseAnimation(ItemStack stack) {
        return ItemUseAnimation.EAT;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return EAT_TICKS;
    }

    /** Chewing sounds and crumbs of the food being eaten; stops if the placed plate is gone or out of reach. */
    @Override
    public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int remainingTicks) {
        if (!(level instanceof ServerLevel serverLevel) || !(entity instanceof Player player)) return;
        BlockPos target = TARGETS.get(player);
        ItemStack food = ItemStack.EMPTY;
        if (target != null) {
            if (!(level.getBlockEntity(target) instanceof PlateBlockEntity plate) || plate.contents() == null
                    || player.distanceToSqr(Vec3.atCenterOf(target)) > REACH * REACH) {
                player.stopUsingItem();
                return;
            }
            Serving current = plate.contents().current();
            if (current != null) food = current.foodStack();
        } else {
            ItemStack plate = player.getItemInHand(otherHand(player.getUsedItemHand()));
            var contents = plate.get(com.mowmaster.projectcookbook.Registry.PCDataComponents.PLATE_CONTENTS.get());
            Serving current = contents != null ? contents.current() : null;
            if (current == null) {
                player.stopUsingItem();
                return;
            }
            food = current.foodStack();
        }
        if (remainingTicks % 6 == 0 && !food.isEmpty()) {
            Vec3 mouth = PlateEating.mouth(player);
            serverLevel.playSound(null, mouth.x, mouth.y, mouth.z, SoundEvents.GENERIC_EAT.value(), SoundSource.PLAYERS, 0.5F, serverLevel.getRandom().nextFloat() * 0.2F + 0.9F);
            serverLevel.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, ItemStackTemplate.fromNonEmptyStack(food, 1)),
                    mouth.x, mouth.y, mouth.z, 3, 0.05, 0.05, 0.05, 0.03);
        }
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (level instanceof ServerLevel serverLevel && entity instanceof ServerPlayer player) {
            BlockPos target = TARGETS.remove(player);
            if (target != null) {
                PlateBlock.biteAt(serverLevel, target, player);
            } else {
                InteractionHand plateHand = otherHand(player.getUsedItemHand());
                player.setItemInHand(plateHand, PlateItem.biteStack(serverLevel, player, player.getItemInHand(plateHand)));
            }
        }
        return stack;
    }
}
