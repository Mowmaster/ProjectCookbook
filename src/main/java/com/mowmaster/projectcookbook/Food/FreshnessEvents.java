package com.mowmaster.projectcookbook.Food;

import com.mowmaster.projectcookbook.PCReferences;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Starts and clears warm/chilled timers, chills treats on ice, gives the eating bonus, and shows steam and frost on dropped food. */
@EventBusSubscriber(modid = PCReferences.MODID)
public class FreshnessEvents {

    /** Food reaching a player's inventory starts its warm timer; worn-off warmth and chill are cleared. */
    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 10 != 0) return;
        Inventory inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (!stack.isEmpty()) Freshness.update(stack, player.level());
        }
    }

    /** Food dropped in the world (a campfire popping out cooked food, a player dropping it) starts its timer too. */
    @SubscribeEvent
    public static void onEntityJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof ItemEntity item)) return;
        ItemStack stack = item.getItem().copy();
        if (Freshness.update(stack, event.getLevel())) item.setItem(stack);
    }

    /** Right-click ice or snow with a cold treat to chill it. */
    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        ItemStack stack = event.getItemStack();
        ServingTemperature serving = Freshness.servingTemperature(stack);
        if (serving == null || serving.temperature() != Temperature.COLD) return;
        BlockState state = event.getLevel().getBlockState(event.getPos());
        if (!state.is(BlockTags.ICE) && !state.is(BlockTags.SNOW)) return;

        if (event.getLevel() instanceof ServerLevel level) {
            Freshness.chill(stack, level);
            level.playSound(null, event.getPos(), SoundEvents.POWDER_SNOW_STEP, SoundSource.PLAYERS, 0.8F, 1.4F);
            level.sendParticles(ParticleTypes.SNOWFLAKE, event.getPos().getX() + 0.5, event.getPos().getY() + 1.05, event.getPos().getZ() + 0.5, 8, 0.25, 0.05, 0.25, 0.01);
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
    }

    /** Eating fresh food normally: bonus saturation. (Plates do the same in PlateEating.) */
    @SubscribeEvent
    public static void onFinishEating(LivingEntityUseItemEvent.Finish event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        ItemStack eaten = event.getItem();
        FoodProperties food = eaten.get(DataComponents.FOOD);
        if (food != null) Freshness.applyEatingBonus(player, eaten, player.level(), food.saturation());
    }

    /** Client: steam or frost over dropped fresh food. */
    @SubscribeEvent
    public static void onEntityTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof ItemEntity item) || !item.level().isClientSide() || item.tickCount % 5 != 0) return;
        FreshState state = Freshness.get(item.getItem());
        if (state != null && state.isActive(item.level().getGameTime()) && item.getRandom().nextFloat() < 0.6F) {
            Freshness.spawnParticles(item.level(), state, item.getX(), item.getY() + 0.3, item.getZ(), item.getRandom());
        }
    }
}
