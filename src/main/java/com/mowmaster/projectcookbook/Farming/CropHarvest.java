package com.mowmaster.projectcookbook.Farming;

import com.mowmaster.projectcookbook.Quality.QualityHelper;
import com.mowmaster.projectcookbook.Registry.PCDataComponents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.common.Tags;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * What genes and soil do to a gene plant's drops (GenePlant.block()), in sticks or planted in the world. Grown: its seeds keep its genes (one is
 * added if it drops none, as carrots don't), and its produce gets more from yield genes and the soil's quality. Not
 * grown: what it gives back to plant again becomes its seed, with its genes.
 */
public final class CropHarvest {
    private CropHarvest() {}

    /** Changes the drops in place (and may add a seed at the end). */
    public static void apply(List<ItemStack> drops, Block crop, @Nullable CropGenes genes, boolean grown, @Nullable Integer quality, RandomSource random) {
        Item seed = StickCrops.seedFor(crop);
        boolean seeded = false;
        for (int i = 0; i < drops.size(); i++) {
            ItemStack stack = drops.get(i);
            boolean isSeed = stack.is(seed) || stack.is(Tags.Items.SEEDS);
            if (!grown) {
                if (genes != null && (isSeed || plantsThis(stack, crop))) drops.set(i, StickCrops.seedWith(crop, genes, stack.getCount()));
                continue;
            }
            if (isSeed) {
                if (genes != null) {
                    stack.set(PCDataComponents.SEED_GENES.get(), genes);
                    seeded |= stack.is(seed);
                }
                continue;
            }
            ItemStack produce = stack;
            if (genes != null) {
                float more = stack.getCount() * genes.yieldMultiplier();
                int count = (int) more + (random.nextFloat() < more - (int) more ? 1 : 0);
                produce = stack.copyWithCount(Math.min(count, stack.getMaxStackSize()));
            }
            drops.set(i, quality != null ? QualityHelper.withLevel(produce.copy(), quality) : produce);
        }
        if (grown && genes != null && !seeded) drops.add(StickCrops.seedWith(crop, genes, 1));
    }

    private static boolean plantsThis(ItemStack stack, Block crop) {
        GenePlant plant = StickCrops.plantFor(stack);
        return plant != null && plant.block() == crop;
    }
}
