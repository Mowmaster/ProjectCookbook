package com.mowmaster.projectcookbook.Farming;

import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Registry.PCAttachments;
import com.mowmaster.projectcookbook.Registry.PCDataComponents;
import com.mowmaster.projectcookbook.Quality.QualityHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.AttachedStemBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.gameevent.GameEvent;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.block.CropGrowEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Advanced farming in the world: plants on advanced soil (farmland tilled with a Cookbook hoe, or a fertilizer block)
 * grow only while water, climate and nutrients suit them, use water, and give produce a quality from the soil at harvest
 * (which uses up nutrients). Plants (GenePlant) planted
 * from seeds with genes keep them (PlantedGenes): their genes change how fast they grow, how much they give and the
 * water and climate they need, and their seeds keep them. Tilling is in CookbookHoeItem, compost in CompostItem, crop
 * sticks in CropSticksBlock.
 */
@EventBusSubscriber(modid = PCReferences.MODID)
public final class FarmingEvents {
    private FarmingEvents() {}

    // ---- Planting a seed with genes ----

    private record Planting(CropGenes genes, long time) {}

    /** The genes of the seed each player last right-clicked with (this tick), for the plant it places. */
    private static final Map<UUID, Planting> PLANTING = new HashMap<>();

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        Player player = event.getEntity();
        ItemStack stack = event.getItemStack();
        CropGenes genes = stack.get(PCDataComponents.SEED_GENES.get());
        GenePlant plantable = StickCrops.plantFor(stack);
        if (genes != null && plantable != null) {
            PLANTING.put(player.getUUID(), new Planting(genes, level.getGameTime()));
            // Also checked next tick, without the place event: where the plant would go, if it wasn't there already
            BlockPos clicked = event.getPos();
            BlockPos target = level.getBlockState(clicked).canBeReplaced() ? clicked : clicked.relative(event.getFace() != null ? event.getFace() : Direction.UP);
            GenePlant there = GenePlant.of(level.getBlockState(target));
            if (there == null || there.block() != plantable.block()) PENDING.add(new Pending(level.dimension(), target.immutable(), plantable.block(), genes, level.getGameTime()));
        } else {
            PLANTING.remove(player.getUUID());
        }

        // Picking berries from a bush or vine with genes, or a bush on advanced soil
        if (stack.is(Items.BONE_MEAL)) return;
        if (pickBerries(level, event.getPos(), player)) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
        }
    }

    /** A planting with genes to check for next tick: if the plant is there then, it gets the genes. */
    private record Pending(net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> dimension, BlockPos pos, Block plant, CropGenes genes, long time) {}

    private static final List<Pending> PENDING = new ArrayList<>();

    @SubscribeEvent
    public static void onPlantingCheck(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || PENDING.isEmpty()) return;
        PENDING.removeIf(pending -> {
            if (pending.dimension() != level.dimension()) return false;
            if (level.getGameTime() <= pending.time()) return false;
            GenePlant there = GenePlant.of(level.getBlockState(pending.pos()));
            if (there != null && there.block() == pending.plant() && PlantedGenes.get(level, pending.pos()) == null) {
                PlantedGenes.put(level, pending.pos(), there, pending.genes());
            }
            return true;
        });
    }

    /** A plant placed by a player: it keeps the genes of the seed they used (none: any old genes there are cleared). */
    @SubscribeEvent
    public static void onPlaced(BlockEvent.EntityPlaceEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !(event.getEntity() instanceof Player player)) return;
        GenePlant plant = GenePlant.of(event.getPlacedBlock());
        if (plant == null) return;
        // Not a planting: the plant was already there and only changed (NeoForge reports every block an item changes as
        // placed, so bone meal growing a sapling a stage comes here too); its genes stay
        GenePlant before = GenePlant.of(event.getBlockSnapshot().getState());
        if (before != null && before.block() == plant.block()) return;
        // Planted from which hand: an item that plants this (no such item: something else placed it; leave it be)
        ItemStack seed = null;
        for (ItemStack held : new ItemStack[] {player.getMainHandItem(), player.getOffhandItem()}) {
            GenePlant planted = StickCrops.plantFor(held);
            if (planted != null && planted.block() == plant.block()) {
                seed = held;
                break;
            }
        }
        Planting planting = PLANTING.remove(player.getUUID());
        if (seed == null && planting == null) return;
        CropGenes genes = seed != null ? seed.get(PCDataComponents.SEED_GENES.get()) : null;
        if (genes == null && planting != null && planting.time() == level.getGameTime()) genes = planting.genes();
        if (genes != null) PlantedGenes.put(level, event.getPos(), plant, genes);
        else PlantedGenes.remove(level, event.getPos());
    }

    // ---- Growing ----

    /** Plants on advanced soil only grow while water, climate and nutrients suit them (as their genes change them). */
    @SubscribeEvent
    public static void onCropGrow(CropGrowEvent.Pre event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        BlockPos farmland = Soil.rootSoil(level, event.getPos());
        SoilData soil = farmland != null ? Soil.get(level, farmland) : null;
        if (soil == null) return;
        if (!Soil.growthStatus(level, farmland, soil, needs(level, event.getPos(), event.getState().getBlock())).grows()) {
            event.setResult(CropGrowEvent.Pre.Result.DO_NOT_GROW);
        }
    }

    /** Each growth stage uses the plant's water from advanced soil; growth genes sometimes grow it a stage more. */
    @SubscribeEvent
    public static void onCropGrown(CropGrowEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        BlockPos pos = event.getPos();
        BlockPos farmland = Soil.rootSoil(level, pos);
        if (farmland != null && Soil.isAdvanced(level, farmland)) {
            int use = needs(level, pos, event.getOriginalState().getBlock()).waterUse();
            Soil.update(level, farmland, soil -> soil.addWater(-use));
        }
        CropGenes genes = PlantedGenes.get(level, pos);
        if (genes == null || level.getRandom().nextFloat() >= genes.growthMultiplier() - 1.0F) return;
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof CropBlock crop && !crop.isMaxAge(state)) {
            level.setBlock(pos, crop.getStateForAge(crop.getAge(state) + 1), Block.UPDATE_CLIENTS);
        } else if (state.getBlock() instanceof SweetBerryBushBlock && state.getValue(SweetBerryBushBlock.AGE) < SweetBerryBushBlock.MAX_AGE) {
            level.setBlock(pos, state.setValue(SweetBerryBushBlock.AGE, state.getValue(SweetBerryBushBlock.AGE) + 1), Block.UPDATE_CLIENTS);
        }
    }

    /** A plant's needs, as its genes (if it was planted with any) change them. */
    private static CropNeeds needs(ServerLevel level, BlockPos pos, Block block) {
        CropGenes genes = PlantedGenes.get(level, pos);
        return genes != null ? genes.adjust(Soil.needs(block)) : Soil.needs(block);
    }

    // ---- Once a minute ----

    private static final int MINUTE = 20 * 60;
    /** Chunks around each player that the once-a-minute pass looks at. */
    private static final int PASS_RADIUS = 6;

    /**
     * Once a minute, for advanced soil near players: keep the farmland moist (it never dries to dirt; its water is
     * tracked instead), and in rain, a unit of water for soil open to the sky. Genes of plants that are gone are cleared.
     */
    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.getGameTime() % MINUTE != 0) return;
        PLANTING.clear();
        Set<Long> done = new HashSet<>();
        for (var player : level.players()) {
            int cx = player.blockPosition().getX() >> 4, cz = player.blockPosition().getZ() >> 4;
            for (int x = cx - PASS_RADIUS; x <= cx + PASS_RADIUS; x++) {
                for (int z = cz - PASS_RADIUS; z <= cz + PASS_RADIUS; z++) {
                    if (!done.add(ChunkPos.pack(x, z))) continue;
                    LevelChunk chunk = level.getChunkSource().getChunkNow(x, z);
                    if (chunk != null) passChunk(level, chunk);
                }
            }
        }
    }

    /** One in this many minute passes, sand or coarse dirt on soil that's wetter than fresh settles a step (DRY_STEP). */
    private static final int DRY_CHANCE = 10;
    /** Water a step takes: sand settling to coarse dirt, or coarse dirt to dirt. */
    private static final int DRY_STEP = 25;

    private static void passChunk(ServerLevel level, LevelChunk chunk) {
        PlantedGenes.prune(level, chunk);
        SoilMap map = chunk.getData(PCAttachments.SOIL);
        List<BlockPos> rained = new ArrayList<>();
        List<BlockPos> drying = new ArrayList<>();
        map.forEach((pos, soil) -> {
            BlockState state = level.getBlockState(pos);
            // Soil dug up and covered with sand or coarse dirt dries out as it settles back to dirt, down to fresh soil's water
            if ((state.is(Blocks.SAND) || state.is(Blocks.COARSE_DIRT)) && soil.water() > SoilData.FRESH_WATER && level.getRandom().nextInt(DRY_CHANCE) == 0) {
                drying.add(pos);
                return;
            }
            if (!Soil.isSoil(state)) return;
            if (Soil.isFarmland(state) && state.getValue(FarmlandBlock.MOISTURE) < FarmlandBlock.MAX_MOISTURE) {
                level.setBlock(pos, state.setValue(FarmlandBlock.MOISTURE, FarmlandBlock.MAX_MOISTURE), Block.UPDATE_CLIENTS);
            }
            if (level.isRainingAt(pos.above())) rained.add(pos);
        });
        for (BlockPos pos : rained) Soil.update(level, pos, soil -> soil.addWater(1));
        for (BlockPos pos : drying) {
            BlockState state = level.getBlockState(pos);
            level.setBlock(pos, (state.is(Blocks.SAND) ? Blocks.COARSE_DIRT : Blocks.DIRT).defaultBlockState(), Block.UPDATE_ALL);
            Soil.update(level, pos, soil -> soil.addWater(-Math.min(DRY_STEP, soil.water() - SoilData.FRESH_WATER)));
        }
    }

    // ---- Harvest ----

    /**
     * A plant broken: grown, its produce gets a quality from advanced soil (which gives up nutrients) and more from yield
     * genes, and its seeds keep its genes; not grown, what it gives back becomes its seed, with its genes.
     */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onHarvest(BlockDropsEvent event) {
        if (event.isCanceled()) return;
        BlockState state = event.getState();
        GenePlant plant = GenePlant.of(state);
        if (plant == null) return;
        ServerLevel level = event.getLevel();
        BlockPos pos = event.getPos();
        boolean grown = plant.isGrown(state);
        CropGenes genes = PlantedGenes.find(level, pos);
        BlockPos farmland = grown ? Soil.rootSoil(level, pos) : null;
        SoilData soil = farmland != null ? Soil.get(level, farmland) : null;
        Player player = event.getBreaker() instanceof Player breaker ? breaker : null;
        Integer quality = soil != null ? Soil.harvestQuality(soil, plant.block(), Soil.water(level, farmland, soil), player) : null;
        if (genes == null && quality == null) return;

        List<ItemEntity> entities = event.getDrops();
        List<ItemStack> drops = new ArrayList<>();
        for (ItemEntity entity : entities) drops.add(entity.getItem());
        CropHarvest.apply(drops, plant.block(), genes, grown, quality, level.getRandom());
        for (int i = 0; i < drops.size(); i++) {
            if (i < entities.size()) {
                entities.get(i).setItem(drops.get(i));
            } else {
                ItemEntity extra = new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, drops.get(i));
                extra.setDefaultPickUpDelay();
                entities.add(extra);
            }
        }
        // Crops are one block; a vine's genes stay with where it was planted until the vine is gone
        if (plant instanceof GenePlant.Crop) PlantedGenes.remove(level, pos);
        if (soil != null) Soil.update(level, farmland, current -> Soil.afterHarvest(current, plant.block(), Soil.today(level)));
    }

    /**
     * Other harvests that get a quality from the soil, which gives up nutrients for them: melons and pumpkins (the soil
     * under the stem they grew on), and plants grown on a fertilizer block (sugar cane, cactus, bamboo, kelp, grown
     * nether wart...; each block of a column is a harvest).
     */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onOtherHarvest(BlockDropsEvent event) {
        if (event.isCanceled() || event.getDrops().isEmpty()) return;
        BlockState state = event.getState();
        if (GenePlant.of(state) != null) return;
        ServerLevel level = event.getLevel();
        BlockPos pos = event.getPos();
        Player player = event.getBreaker() instanceof Player breaker ? breaker : null;
        Integer quality = null;
        if (state.is(Blocks.MELON) || state.is(Blocks.PUMPKIN)) {
            quality = fromStem(level, pos, state.is(Blocks.MELON) ? Blocks.MELON_STEM : Blocks.PUMPKIN_STEM, player);
        } else if (FertilizerBlock.supports(state)) {
            boolean ripe = !(state.getBlock() instanceof NetherWartBlock) || state.getValue(NetherWartBlock.AGE) >= NetherWartBlock.MAX_AGE;
            BlockPos root = ripe ? Soil.rootSoil(level, pos) : null;
            SoilData soil = root != null ? Soil.get(level, root) : null;
            if (soil != null) {
                Block plant = state.getBlock();
                quality = Soil.harvestQuality(soil, plant, Soil.water(level, root, soil), player);
                Soil.update(level, root, current -> Soil.afterHarvest(current, plant, Soil.today(level)));
            }
        }
        if (quality == null) return;
        for (ItemEntity drop : event.getDrops()) drop.setItem(QualityHelper.withLevel(drop.getItem().copy(), quality));
    }

    /** A melon's or pumpkin's quality from the advanced soil under the stem it grew from (null if none), which gives up nutrients. */
    private static @Nullable Integer fromStem(ServerLevel level, BlockPos fruit, Block stem, @Nullable Player player) {
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            BlockPos stemPos = fruit.relative(direction);
            BlockState stemState = level.getBlockState(stemPos);
            if (!(stemState.getBlock() instanceof AttachedStemBlock) || stemState.getValue(AttachedStemBlock.FACING) != direction.getOpposite()) continue;
            BlockPos farmland = stemPos.below();
            SoilData soil = Soil.get(level, farmland);
            if (soil == null) return null;
            int quality = Soil.harvestQuality(soil, stem, Soil.water(level, farmland, soil), player);
            Soil.update(level, farmland, current -> Soil.afterHarvest(current, stem, Soil.today(level)));
            return quality;
        }
        return null;
    }

    /**
     * Picking sweet or glow berries or hop cones (right-click) from a plant with genes, or a bush on advanced soil: as vanilla, but
     * the berries get more from yield genes and a quality from the soil, and a seed with the plant's genes comes too.
     * False (vanilla picks them) for plain plants.
     */
    private static boolean pickBerries(ServerLevel level, BlockPos pos, Player player) {
        BlockState state = level.getBlockState(pos);
        GenePlant plant = GenePlant.of(state);
        if (plant == null || plant instanceof GenePlant.Crop || !plant.isGrown(state)) return false;
        CropGenes genes = PlantedGenes.find(level, pos);
        BlockPos farmland = Soil.rootSoil(level, pos);
        SoilData soil = farmland != null ? Soil.get(level, farmland) : null;
        if (genes == null && soil == null) return false;

        Integer quality = soil != null ? Soil.harvestQuality(soil, plant.block(), Soil.water(level, farmland, soil), player) : null;
        List<ItemStack> drops;
        BlockState after;
        if (plant == GenePlant.Bush.INSTANCE) {
            drops = GenePlant.Bush.INSTANCE.pickAt(state.getValue(SweetBerryBushBlock.AGE), level.getRandom());
            after = state.setValue(SweetBerryBushBlock.AGE, 1);
            level.playSound(null, pos, SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES, SoundSource.BLOCKS, 1.0F, 0.8F + level.getRandom().nextFloat() * 0.4F);
        } else if (plant instanceof GenePlant.Vine vine) {
            drops = plant.pick(level, pos);
            after = state.setValue(vine.fruitProperty(), false);
            level.playSound(null, pos, SoundEvents.CAVE_VINES_PICK_BERRIES, SoundSource.BLOCKS, 1.0F, 0.8F + level.getRandom().nextFloat() * 0.4F);
        } else {
            return false;
        }
        CropHarvest.apply(drops, plant.block(), genes, true, quality, level.getRandom());
        for (ItemStack drop : drops) Block.popResource(level, pos, drop);
        level.setBlock(pos, after, Block.UPDATE_CLIENTS);
        level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(player, after));
        if (soil != null) Soil.update(level, farmland, current -> Soil.afterHarvest(current, plant.block(), Soil.today(level)));
        return true;
    }
}
