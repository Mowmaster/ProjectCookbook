package com.mowmaster.projectcookbook.Farming;

import com.mowmaster.projectcookbook.Registry.PCDataComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Which items plant which gene plants (GenePlant): anything that plants a crop (seeds, carrots, potatoes), sweet and
 * glow berries, and our PlantSeedItems. The seed a plant gives back (our seed item if it has one: carrot seeds, not
 * carrots), and a harvest from sticks.
 */
public final class StickCrops {
    private StickCrops() {}

    private static @Nullable Map<Item, GenePlant> plants;
    private static @Nullable Map<Block, Item> seeds;

    private static void build() {
        if (plants != null) return;
        Map<Item, GenePlant> plantMap = new HashMap<>();
        Map<Block, Item> seedMap = new HashMap<>();
        for (Item item : BuiltInRegistries.ITEM) {
            Block block = item instanceof PlantSeedItem seed ? seed.plant() : item instanceof BlockItem blockItem ? blockItem.getBlock() : null;
            GenePlant plant = block == null ? null : GenePlant.of(block);
            if (plant == null) continue;
            plantMap.put(item, plant);
            if (!seedMap.containsKey(plant.block()) || item instanceof PlantSeedItem) seedMap.put(plant.block(), item);
        }
        plants = plantMap;
        seeds = seedMap;
    }

    /** The plant this item plants, or null. */
    public static @Nullable GenePlant plantFor(ItemStack stack) {
        build();
        return stack.isEmpty() ? null : plants.get(stack.getItem());
    }

    /** The item that plants this plant (GenePlant.block()). */
    public static Item seedFor(Block plant) {
        build();
        return seeds.getOrDefault(plant, Items.WHEAT_SEEDS);
    }

    public static ItemStack seedWith(Block plant, CropGenes genes, int count) {
        ItemStack seed = new ItemStack(seedFor(plant), count);
        seed.set(PCDataComponents.SEED_GENES.get(), genes);
        return seed;
    }

    /** Picking a grown plant in sticks (CropHarvest): a crop's soil gives up nutrients for it. */
    public static List<ItemStack> harvest(ServerLevel level, BlockPos pos, GenePlant plant, CropGenes genes, @Nullable Player player) {
        BlockPos farmland = pos.below();
        SoilData soil = Soil.get(level, farmland);
        Integer quality = soil != null ? Soil.harvestQuality(soil, plant.block(), Soil.water(level, farmland, soil), player) : null;
        List<ItemStack> drops = plant.pick(level, pos);
        CropHarvest.apply(drops, plant.block(), genes, true, quality, level.getRandom());
        if (soil != null) Soil.update(level, farmland, current -> Soil.afterHarvest(current, plant.block(), Soil.today(level)));
        return drops;
    }
}
