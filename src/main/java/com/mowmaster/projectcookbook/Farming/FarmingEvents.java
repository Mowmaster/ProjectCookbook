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
import net.neoforged.neoforge.event.level.block.CropGrowEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FarmlandBlock;

/**
 * Advanced farming at harvest: a grown crop on advanced farmland (tilled with a Cookbook hoe) gives produce with a
 * quality from the soil (Soil), and takes nutrients out of it. Tilling is in CookbookHoeItem, compost in CompostItem.
 */
@EventBusSubscriber(modid = PCReferences.MODID)
public final class FarmingEvents {
    private FarmingEvents() {}

    /** Crops on advanced soil only grow while water, climate and nutrients suit them (Soil.growthStatus). */
    @SubscribeEvent
    public static void onCropGrow(CropGrowEvent.Pre event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        BlockPos farmland = event.getPos().below();
        SoilData soil = Soil.get(level, farmland);
        if (soil == null) return;
        if (!Soil.growthStatus(level, farmland, soil, event.getState().getBlock()).grows()) event.setResult(CropGrowEvent.Pre.Result.DO_NOT_GROW);
    }

    /** Each growth stage uses the crop's water from the soil. */
    @SubscribeEvent
    public static void onCropGrown(CropGrowEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        BlockPos farmland = event.getPos().below();
        if (!Soil.isAdvanced(level, farmland)) return;
        int use = Soil.needs(event.getState().getBlock()).waterUse();
        Soil.update(level, farmland, soil -> soil.addWater(-use));
    }

    private static final int MINUTE = 20 * 60;
    /** Chunks around each player that the once-a-minute pass looks at. */
    private static final int PASS_RADIUS = 6;

    /**
     * Once a minute, for advanced soil near players: keep the farmland moist (it never dries to dirt; its water is
     * tracked instead), and in rain, a unit of water for soil open to the sky.
     */
    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.getGameTime() % MINUTE != 0) return;
        java.util.Set<Long> done = new java.util.HashSet<>();
        for (var player : level.players()) {
            int cx = player.blockPosition().getX() >> 4, cz = player.blockPosition().getZ() >> 4;
            for (int x = cx - PASS_RADIUS; x <= cx + PASS_RADIUS; x++) {
                for (int z = cz - PASS_RADIUS; z <= cz + PASS_RADIUS; z++) {
                    if (!done.add(net.minecraft.world.level.ChunkPos.pack(x, z))) continue;
                    net.minecraft.world.level.chunk.LevelChunk chunk = level.getChunkSource().getChunkNow(x, z);
                    if (chunk != null) passChunk(level, chunk);
                }
            }
        }
    }

    private static void passChunk(ServerLevel level, net.minecraft.world.level.chunk.LevelChunk chunk) {
        SoilMap map = chunk.getData(com.mowmaster.projectcookbook.Registry.PCAttachments.SOIL);
        java.util.List<BlockPos> rained = new java.util.ArrayList<>();
        map.forEach((pos, soil) -> {
            BlockState state = level.getBlockState(pos);
            if (!Soil.isFarmland(state)) return;
            if (state.getValue(FarmlandBlock.MOISTURE) < FarmlandBlock.MAX_MOISTURE) {
                level.setBlock(pos, state.setValue(FarmlandBlock.MOISTURE, FarmlandBlock.MAX_MOISTURE), Block.UPDATE_CLIENTS);
            }
            if (level.isRainingAt(pos.above())) {
                rained.add(pos);
            }
        });
        for (BlockPos pos : rained) Soil.update(level, pos, soil -> soil.addWater(1));
    }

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
        int quality = Soil.harvestQuality(soil, crop, Soil.water(level, farmland, soil), player);
        for (ItemEntity drop : event.getDrops()) {
            ItemStack stack = drop.getItem();
            if (stack.is(Tags.Items.SEEDS)) continue;
            drop.setItem(QualityHelper.withLevel(stack.copy(), quality));
        }
        Soil.update(level, farmland, current -> Soil.afterHarvest(current, crop, Soil.today(level)));
    }
}
