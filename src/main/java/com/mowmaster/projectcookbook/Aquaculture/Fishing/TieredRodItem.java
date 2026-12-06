package com.mowmaster.projectcookbook.Aquaculture.Fishing;

import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Registry.PCAttachments;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;

/**
 * One of our fishing rods (RodTier). It casts with bait (FishingEvents.takeBait: a tackle box's first, then the
 * inventory's), which with the rod's tier makes fish bite sooner and better catches come up. A fish that bites is
 * fought in (FishFight): hold right-click to reel, let go to give it line. Treasure and junk come up as vanilla's do.
 * (The vanilla fishing rod is left as it is.)
 */
public class TieredRodItem extends FishingRodItem {
    private final RodTier tier;

    public TieredRodItem(RodTier tier, Properties properties) {
        super(properties);
        this.tier = tier;
    }

    public RodTier tier() {
        return tier;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack rod = player.getItemInHand(hand);
        // A fish on the line: hold to reel
        if (player.getData(PCAttachments.FISH_FIGHT).active()) {
            player.startUsingItem(hand);
            return InteractionResult.CONSUME;
        }
        if (player.fishing != null) {
            if (!level.isClientSide()) {
                int damage = player.fishing.retrieve(rod);
                rod.hurtAndBreak(damage, player, hand.asEquipmentSlot());
            }
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.FISHING_BOBBER_RETRIEVE, SoundSource.NEUTRAL, 1.0F, 0.4F / (level.getRandom().nextFloat() * 0.4F + 0.8F));
            rod.causeUseVibration(player, GameEvent.ITEM_INTERACT_FINISH);
            return InteractionResult.SUCCESS;
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.FISHING_BOBBER_THROW, SoundSource.NEUTRAL, 0.5F, 0.4F / (level.getRandom().nextFloat() * 0.4F + 0.8F));
        if (level instanceof ServerLevel server) {
            ItemStack bait = FishingEvents.takeBait(player);
            Bait used = TackleBoxItem.bait(bait);
            int lure = (int) (EnchantmentHelper.getFishingTimeReduction(server, rod, player) * 20.0F) + tier.lureTicks() + (used != null ? used.lureTicks() : 0);
            int luck = EnchantmentHelper.getFishingLuckBonus(server, rod, player) + tier.luck() + (used != null ? used.luck() : 0);
            if (bait.isEmpty()) player.sendOverlayMessage(Component.translatable("fishing." + PCReferences.MODID + ".no_bait"));
            Projectile.spawnProjectile(new FishingHook(player, level, luck, Math.min(lure, 400)), server, rod);
        }
        player.awardStat(Stats.ITEM_USED.get(this));
        rod.causeUseVibration(player, GameEvent.ITEM_INTERACT_START);
        return InteractionResult.SUCCESS;
    }

    /** Reeling is held as long as the fight lasts. */
    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return 72000;
    }

    @Override
    public ItemUseAnimation getUseAnimation(ItemStack stack) {
        return ItemUseAnimation.NONE;
    }
}
