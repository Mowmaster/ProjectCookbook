package com.mowmaster.projectcookbook.Farming;

import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Registry.PCHerbs;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.BlockDropsEvent;

/**
 * Wild herbs and crops: breaking grass or a fern (not with shears) now and then drops a herb's or field crop's seeds
 * (any of them, at random).
 */
@EventBusSubscriber(modid = PCReferences.MODID)
public final class HerbEvents {
    private HerbEvents() {}

    public static final float SEED_CHANCE = 1.0F / 30.0F;

    @SubscribeEvent
    public static void onGrassBroken(BlockDropsEvent event) {
        if (event.isCanceled()) return;
        BlockState state = event.getState();
        boolean grass = state.is(Blocks.SHORT_GRASS) || state.is(Blocks.TALL_GRASS) || state.is(Blocks.FERN) || state.is(Blocks.LARGE_FERN);
        if (!grass || event.getTool().is(Items.SHEARS)) return;
        // Only once the player has found the mod (the cookbook, or one of its tools)
        if (!com.mowmaster.projectcookbook.Hud.Discovery.foundBy(event.getBreaker())) return;
        RandomSource random = event.getLevel().getRandom();
        if (random.nextFloat() >= SEED_CHANCE) return;
        java.util.List<net.minecraft.world.item.Item> seeds = new java.util.ArrayList<>();
        for (var herb : PCHerbs.Herb.values()) seeds.add(PCHerbs.SEEDS.get(herb).get());
        for (var crop : com.mowmaster.projectcookbook.Registry.PCCrops.Crop.values()) seeds.add(com.mowmaster.projectcookbook.Registry.PCCrops.SEEDS.get(crop).get());
        BlockPos pos = event.getPos();
        ItemEntity drop = new ItemEntity(event.getLevel(), pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, new ItemStack(seeds.get(random.nextInt(seeds.size()))));
        drop.setDefaultPickUpDelay();
        event.getDrops().add(drop);
    }
}
