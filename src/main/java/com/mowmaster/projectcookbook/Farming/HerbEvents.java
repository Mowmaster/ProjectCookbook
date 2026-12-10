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

/** Wild herbs: breaking grass or a fern (not with shears) now and then drops a herb's seeds (any herb, at random). */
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
        RandomSource random = event.getLevel().getRandom();
        if (random.nextFloat() >= SEED_CHANCE) return;
        PCHerbs.Herb[] herbs = PCHerbs.Herb.values();
        PCHerbs.Herb herb = herbs[random.nextInt(herbs.length)];
        BlockPos pos = event.getPos();
        ItemEntity drop = new ItemEntity(event.getLevel(), pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, new ItemStack(PCHerbs.SEEDS.get(herb).get()));
        drop.setDefaultPickUpDelay();
        event.getDrops().add(drop);
    }
}
