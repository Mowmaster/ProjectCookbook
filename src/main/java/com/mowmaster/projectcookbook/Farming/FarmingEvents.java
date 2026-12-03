package com.mowmaster.projectcookbook.Farming;

import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Quality.QualityHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.level.BlockDropsEvent;

/**
 * Advanced farming at harvest: a grown crop on advanced farmland (tilled with a Cookbook hoe) gives produce with a
 * quality from the soil (Soil), and takes nutrients out of it. Tilling is in CookbookHoeItem, compost in CompostItem.
 */
@EventBusSubscriber(modid = PCReferences.MODID)
public final class FarmingEvents {
    private FarmingEvents() {}

    /** Harvest: grown crops' produce (not their seeds) gets a quality from the soil, which gives up nutrients. */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onHarvest(BlockDropsEvent event) {
        if (event.isCanceled()) return;
        BlockState state = event.getState();
        if (!(state.getBlock() instanceof CropBlock crop) || !crop.isMaxAge(state)) return;
        ServerLevel level = event.getLevel();
        BlockPos farmland = event.getPos().below();
        if (!Soil.isFarmland(level.getBlockState(farmland))) return;

        // Vanilla farmland grows vanilla crops
        SoilData soil = Soil.get(level, farmland);
        if (soil == null) return;
        Player player = event.getBreaker() instanceof Player breaker ? breaker : null;
        int quality = Soil.harvestQuality(soil, crop, level.getBlockState(farmland), player);
        for (ItemEntity drop : event.getDrops()) {
            ItemStack stack = drop.getItem();
            if (stack.is(Tags.Items.SEEDS)) continue;
            drop.setItem(QualityHelper.withLevel(stack.copy(), quality));
        }
        Soil.update(level, farmland, current -> Soil.afterHarvest(current, crop, Soil.today(level)));
    }
}
