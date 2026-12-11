package com.mowmaster.projectcookbook.Dairy;

import com.mowmaster.projectcookbook.Husbandry.HusbandryEvents;
import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Registry.PCAttachments;
import com.mowmaster.projectcookbook.Registry.PCDataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * Milk for dairy: an untagged goat gives goat's milk (tagged animals are milked by HusbandryEvents), a tame, grown
 * horse or donkey gives a bucket of mare's milk once a day (for kumis), and a grown sheep a bucket of sheep's milk once a
 * day (the best for Romano; a tagged sheep's milk takes its quality).
 */
@EventBusSubscriber(modid = PCReferences.MODID)
public final class DairyEvents {
    private DairyEvents() {}

    @SubscribeEvent
    public static void onMilk(PlayerInteractEvent.EntityInteract event) {
        ItemStack stack = event.getItemStack();
        if (!stack.is(Items.BUCKET)) return;
        Player player = event.getEntity();
        if (event.getTarget() instanceof Goat goat && !goat.isBaby() && HusbandryEvents.care(goat) == null) {
            if (event.getLevel() instanceof ServerLevel level) {
                ItemStack milk = new ItemStack(Items.MILK_BUCKET);
                milk.set(PCDataComponents.MILK_KIND.get(), MilkKind.GOAT);
                give(player, stack, milk, level);
                level.playSound(null, goat.getX(), goat.getY(), goat.getZ(), SoundEvents.GOAT_MILK, SoundSource.NEUTRAL, 1.0F, 1.0F);
            }
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
        } else if (event.getTarget() instanceof AbstractHorse horse && horse.isTamed() && !horse.isBaby() && !horse.isVehicle()) {
            if (event.getLevel() instanceof ServerLevel level) {
                long day = level.getOverworldClockTime() / 24000L;
                Long milked = horse.getExistingDataOrNull(PCAttachments.MILKED_DAY);
                if (milked != null && milked >= day) {
                    player.sendOverlayMessage(net.minecraft.network.chat.Component.translatable("dairy." + PCReferences.MODID + ".milked_today"));
                } else {
                    horse.setData(PCAttachments.MILKED_DAY, day);
                    ItemStack milk = new ItemStack(Items.MILK_BUCKET);
                    milk.set(PCDataComponents.MILK_KIND.get(), MilkKind.MARE);
                    give(player, stack, milk, level);
                    level.playSound(null, horse.getX(), horse.getY(), horse.getZ(), SoundEvents.COW_MILK, SoundSource.NEUTRAL, 1.0F, 1.2F);
                }
            }
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
        } else if (event.getTarget() instanceof Sheep sheep && !sheep.isBaby()) {
            if (event.getLevel() instanceof ServerLevel level) {
                long day = level.getOverworldClockTime() / 24000L;
                Long milked = sheep.getExistingDataOrNull(PCAttachments.MILKED_DAY);
                if (milked != null && milked >= day) {
                    player.sendOverlayMessage(net.minecraft.network.chat.Component.translatable("dairy." + PCReferences.MODID + ".milked_today"));
                } else {
                    sheep.setData(PCAttachments.MILKED_DAY, day);
                    ItemStack milk = new ItemStack(Items.MILK_BUCKET);
                    milk.set(PCDataComponents.MILK_KIND.get(), MilkKind.SHEEP);
                    // A tagged sheep's milk takes its quality, as a tagged cow's does (capped by Ranching)
                    var care = HusbandryEvents.care(sheep);
                    if (care != null) {
                        com.mowmaster.projectcookbook.Quality.QualityHelper.withLevel(milk, care.qualityLevel());
                        milk = com.mowmaster.projectcookbook.Skills.Skills.cap(milk, player, com.mowmaster.projectcookbook.Skills.Skill.RANCHING);
                    }
                    give(player, stack, milk, level);
                    level.playSound(null, sheep.getX(), sheep.getY(), sheep.getZ(), SoundEvents.COW_MILK, SoundSource.NEUTRAL, 1.0F, 1.4F);
                }
            }
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
        }
    }

    private static void give(Player player, ItemStack bucket, ItemStack milk, ServerLevel level) {
        bucket.consume(1, player);
        if (!player.getInventory().add(milk)) player.spawnAtLocation(level, milk);
    }
}
