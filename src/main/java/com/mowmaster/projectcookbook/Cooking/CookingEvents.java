package com.mowmaster.projectcookbook.Cooking;

import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Registry.PCCooking;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/** Bottled lightning: a glass bottle used on a charged creeper (the creeper stays charged). */
@EventBusSubscriber(modid = PCReferences.MODID)
public class CookingEvents {
    @SubscribeEvent
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getTarget() instanceof Creeper creeper) || !creeper.isPowered()) return;
        ItemStack stack = event.getItemStack();
        if (!stack.is(Items.GLASS_BOTTLE)) return;
        Player player = event.getEntity();
        if (event.getLevel() instanceof ServerLevel level) {
            stack.consume(1, player);
            ItemStack lightning = new ItemStack(PCCooking.BOTTLED_LIGHTNING.get());
            if (!player.getInventory().add(lightning)) player.spawnAtLocation(level, lightning);
            level.playSound(null, creeper.getX(), creeper.getY(), creeper.getZ(), SoundEvents.BOTTLE_FILL, SoundSource.NEUTRAL, 1.0F, 1.4F);
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, creeper.getX(), creeper.getY() + 1.0, creeper.getZ(), 12, 0.3, 0.5, 0.3, 0.1);
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
    }
}
