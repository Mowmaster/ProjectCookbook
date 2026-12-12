package com.mowmaster.projectcookbook.Farming;

import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Quality.QualityTier;
import com.mowmaster.projectcookbook.Registry.PCAttachments;
import com.mowmaster.projectcookbook.Registry.PCDataMaps;
import com.mowmaster.projectcookbook.Skills.Skill;
import com.mowmaster.projectcookbook.Skills.Skills;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.UnaryOperator;

/**
 * Advanced farming: soil and crop quality, on farmland tilled with a Cookbook hoe (vanilla farmland grows vanilla
 * crops). A grown crop's harvest gets a quality from the soil it grew in:
 * <ul>
 * <li>Nutrients: the nutrients the crop needs (CropNeeds), as a share of full, give up to Fine 3 stars.</li>
 * <li>Dry soil (under a quarter water) costs a star.</li>
 * <li>Rotation: a different crop than last time here is a star better.</li>
 * <li>Capped by the hoe the farmland was tilled with (its quality cap), and by the harvester's Farming skill.</li>
 * </ul>
 * Each harvest takes the crop's nutrients out of the soil, half as much again for each time in a row the same crop is
 * grown (up to 4: three times as much); fallow soil creeps back toward NATURAL; compost tops it up.
 *
 * Water is a nutrient too (0 to 100): each growth stage uses some (CropNeeds), rain puts some back (a unit a minute),
 * and water nearby keeps the soil at least 100% next to it, 75% a block further, then 50% and 25%. Advanced farmland
 * never dries out to dirt. A crop only grows while its soil's water and the climate (biome temperature) are in the
 * ranges it likes, and while it has some of the nutrients it needs.
 */
public final class Soil {
    private Soil() {}

    private static final long TICKS_PER_DAY = 24000L;
    /** Most quality nutrients alone give (Fine 3 stars). */
    private static final int MAX_NUTRIENT_QUALITY = QualityTier.FINE.lastLevel();
    /** Extra use per repeat of the same crop, and the most repeats counted. */
    private static final float REPEAT_USE = 0.5F;
    private static final int MAX_REPEATS = 4;

    public static long today(Level level) {
        return level.getOverworldClockTime() / TICKS_PER_DAY;
    }

    public static boolean isFarmland(BlockState state) {
        return state.getBlock() instanceof FarmlandBlock;
    }

    /** Whether a block can hold soil (SoilData): farmland, or a fertilizer block. */
    public static boolean isSoil(BlockState state) {
        return isFarmland(state) || state.getBlock() instanceof FertilizerBlock;
    }

    /** The soil (farmland or fertilizer) for a clicked or looked-at block, or a plant: see rootSoil. Null if none. */
    public static @Nullable BlockPos farmlandAt(Level level, BlockPos pos) {
        return rootSoil(level, pos);
    }

    /**
     * The soil block (farmland or fertilizer) a position is, or that the plant there grows from: the block under it,
     * following sugar cane, cactus, bamboo, kelp and hops down to their base, or for glow berry vines, the block they hang from.
     * Null if none.
     */
    public static @Nullable BlockPos rootSoil(Level level, BlockPos pos) {
        BlockState plant = level.getBlockState(pos);
        if (isSoil(plant)) return pos;
        GenePlant.Vine vine = GenePlant.Vine.of(plant.getBlock());
        BlockPos at = pos;
        for (int i = 0; i < 32; i++) {
            BlockPos next = vine != null ? at.relative(vine.toRoot()) : at.below();
            BlockState nextState = level.getBlockState(next);
            if (isSoil(nextState)) return next;
            if (!(vine != null || FertilizerBlock.supports(plant)) || !sameStem(plant, nextState)) return null;
            at = next;
        }
        return null;
    }

    /** Whether two blocks are parts of one plant's stem (a sugar cane column, a kelp or glow berry vine, bamboo...). */
    public static boolean sameStem(BlockState plant, BlockState other) {
        Block block = plantOf(plant.getBlock());
        return block != Blocks.AIR && block == plantOf(other.getBlock());
    }

    /** The block that stands for a plant (its data map entry and the soil's memory of it): kelp for kelp plant, etc. */
    public static Block plantOf(Block block) {
        if (block == Blocks.KELP_PLANT) return Blocks.KELP;
        if (block == Blocks.CAVE_VINES_PLANT) return Blocks.CAVE_VINES;
        GenePlant.Vine vine = GenePlant.Vine.of(block);
        if (vine != null) return vine.block();
        if (block == Blocks.BAMBOO_SAPLING) return Blocks.BAMBOO;
        if (block == Blocks.TWISTING_VINES_PLANT) return Blocks.TWISTING_VINES;
        if (block == Blocks.WEEPING_VINES_PLANT) return Blocks.WEEPING_VINES;
        return block;
    }

    /** Forgets the soil at a position (a fertilizer block removed). */
    public static void clear(Level level, BlockPos pos) {
        LevelChunk chunk = level.getChunkAt(pos);
        if (chunk.getData(PCAttachments.SOIL).remove(pos)) chunk.markUnsaved();
    }

    /** The advanced soil at a position, with its fallow recovery up to today; null for vanilla farmland. */
    public static @Nullable SoilData get(Level level, BlockPos farmland) {
        SoilData soil = level.getChunkAt(farmland).getData(PCAttachments.SOIL).get(farmland);
        return soil == null ? null : soil.recovered(today(level));
    }

    public static boolean isAdvanced(Level level, BlockPos farmland) {
        return level.getChunkAt(farmland).getData(PCAttachments.SOIL).get(farmland) != null;
    }

    /** Changes advanced soil (does nothing for vanilla farmland). */
    public static void update(Level level, BlockPos farmland, UnaryOperator<SoilData> change) {
        LevelChunk chunk = level.getChunkAt(farmland);
        SoilMap map = chunk.getData(PCAttachments.SOIL);
        SoilData soil = map.get(farmland);
        if (soil == null) return;
        map.put(farmland, change.apply(soil.recovered(today(level))));
        chunk.markUnsaved();
    }

    /** Makes a position advanced soil tilled with this quality cap (keeping its nutrients if it was before). */
    public static void till(Level level, BlockPos farmland, int tilth) {
        LevelChunk chunk = level.getChunkAt(farmland);
        SoilMap map = chunk.getData(PCAttachments.SOIL);
        SoilData soil = map.get(farmland);
        map.put(farmland, soil == null ? SoilData.fresh(tilth) : soil.recovered(today(level)).withTilth(tilth));
        chunk.markUnsaved();
    }

    public static CropNeeds needs(Block crop) {
        crop = plantOf(crop);
        CropNeeds needs = crop.builtInRegistryHolder().getData(PCDataMaps.CROP_NUTRIENTS);
        return needs != null && needs.total() > 0 ? needs : CropNeeds.DEFAULT;
    }

    /** The share (0 to 100) of the nutrients this crop needs that the soil has. */
    public static int nutrientScore(SoilData soil, CropNeeds needs) {
        int total = needs.total();
        return (soil.nitrogen() * needs.nitrogen() + soil.phosphorus() * needs.phosphorus() + soil.potassium() * needs.potassium()) / total;
    }

    public static boolean isWet(BlockState farmland) {
        return farmland.getOptionalValue(FarmlandBlock.MOISTURE).map(moisture -> moisture >= FarmlandBlock.MAX_MOISTURE).orElse(true);
    }

    /** A different crop than last time here (rotation). */
    public static boolean isRotation(SoilData soil, Identifier crop) {
        return soil.lastCrop().map(last -> !last.equals(crop)).orElse(false);
    }

    public static boolean isRepeat(SoilData soil, Identifier crop) {
        return soil.lastCrop().map(crop::equals).orElse(false);
    }

    /** The quality a crop here would be harvested at by this player (or by no one: Poor 3 stars at best). */
    public static int harvestQuality(SoilData soil, Block crop, int water, @Nullable Player player) {
        return harvestQuality(soil, crop, water, player, Skill.FARMING);
    }

    /** As harvestQuality, capped by another skill (Arborist for trees). */
    public static int harvestQuality(SoilData soil, Block crop, int water, @Nullable Player player, Skill skill) {
        crop = plantOf(crop);
        int level = Math.round(nutrientScore(soil, needs(crop)) / 100.0F * MAX_NUTRIENT_QUALITY);
        // Dry soil (under a quarter full) costs a star
        if (hydrationLevel(water) == 0) level--;
        if (isRotation(soil, BuiltInRegistries.BLOCK.getKey(crop))) level++;
        level = Math.min(level, soil.tilth());
        level = Math.min(level, player != null ? Skills.qualityCap(player, skill) : SoilData.DEFAULT_TILTH);
        return Mth.clamp(level, QualityTier.MIN_LEVEL, QualityTier.MAX_LEVEL);
    }

    // ---- Water and climate ----

    /** Below this share of what it needs, a crop starves and stops growing. */
    public static final int STARVING_SCORE = 10;

    /** The water nearby keeps the soil at: 100 next to water, 75, 50, 25 further out (4 blocks across), else 0. */
    public static int sourceWater(Level level, BlockPos farmland) {
        int nearest = Integer.MAX_VALUE;
        for (BlockPos pos : BlockPos.betweenClosed(farmland.offset(-4, 0, -4), farmland.offset(4, 1, 4))) {
            if (level.getFluidState(pos).is(net.minecraft.tags.FluidTags.WATER)) {
                int distance = Math.max(Math.abs(pos.getX() - farmland.getX()), Math.abs(pos.getZ() - farmland.getZ()));
                nearest = Math.min(nearest, Math.max(1, distance));
            }
        }
        return nearest > 4 ? 0 : 100 - 25 * (nearest - 1);
    }

    /** The soil's water, or what nearby water keeps it at, whichever is more. */
    public static int water(Level level, BlockPos farmland, SoilData soil) {
        return Math.max(soil.water(), sourceWater(level, farmland));
    }

    /** Hydration shown in 5 levels: 0 dry, then a level for each quarter (4 is full). */
    public static int hydrationLevel(int water) {
        return Math.min(4, water / 25);
    }

    public static float temperature(Level level, BlockPos pos) {
        return level.getBiome(pos).value().getBaseTemperature();
    }

    /** Whether a crop on this soil grows right now, or why not. */
    public static GrowthStatus growthStatus(Level level, BlockPos farmland, SoilData soil, Block crop) {
        return growthStatus(level, farmland, soil, needs(crop));
    }

    /** As growthStatus, for a crop's needs as its genes change them (CropGenes.adjust). */
    public static GrowthStatus growthStatus(Level level, BlockPos farmland, SoilData soil, CropNeeds needs) {
        if (nutrientScore(soil, needs) < STARVING_SCORE) return GrowthStatus.STARVING;
        int water = water(level, farmland, soil);
        if (water < needs.waterMin()) return GrowthStatus.TOO_DRY;
        if (water > needs.waterMax()) return GrowthStatus.TOO_WET;
        float temperature = temperature(level, farmland.above());
        if (temperature < needs.coldest()) return GrowthStatus.TOO_COLD;
        if (temperature > needs.hottest()) return GrowthStatus.TOO_HOT;
        return GrowthStatus.GROWING;
    }

    /** How hard this harvest is on the soil: 1, plus half for each time in a row the same crop was grown (up to 3). */
    public static float useMultiplier(SoilData soil, Identifier crop) {
        int repeats = isRepeat(soil, crop) ? Math.min(MAX_REPEATS, soil.repeats() + 1) : 0;
        return 1.0F + REPEAT_USE * repeats;
    }

    /** The soil after a harvest: the crop's nutrients taken out. */
    public static SoilData afterHarvest(SoilData soil, Block crop, long day) {
        crop = plantOf(crop);
        CropNeeds needs = needs(crop);
        Identifier id = BuiltInRegistries.BLOCK.getKey(crop);
        float use = useMultiplier(soil, id);
        return soil.add(-Math.round(needs.nitrogen() * use), -Math.round(needs.phosphorus() * use), -Math.round(needs.potassium() * use)).harvested(id, day);
    }

    // ---- What players read (the reading HUD's paper, worked out on the server) ----

    private static MutableComponent line(String key, Object... args) {
        return Component.translatable("soil." + PCReferences.MODID + "." + key, args);
    }

    /** A nutrient in its own colour (nitrogen blue, phosphorus gold, potassium purple: CompostElement.color). */
    private static Component nutrient(String key, int value) {
        return line(key, value).withStyle(CompostElement.valueOf(key.toUpperCase()).color());
    }

    /**
     * The top HUD's soil lines (Hud: compact), the server's to work out like describe: the three nutrients on one line in
     * their colours; the water (the client puts a raindrop by it) and the crop's growth; the crop's genes, if it has any.
     * Empty for anything that isn't advanced soil (a log's tree: the client shortens the paper instead).
     */
    public static List<Component> describeCompact(Level level, BlockPos farmland) {
        List<Component> lines = new ArrayList<>();
        if (com.mowmaster.projectcookbook.Arborist.Trees.isLog(level.getBlockState(farmland))) return lines;
        SoilData soil = get(level, farmland);
        if (soil == null) return lines;
        lines.add(Component.empty()
                .append(Component.literal("N " + soil.nitrogen()).withStyle(CompostElement.NITROGEN.color())).append("  ")
                .append(Component.literal("P " + soil.phosphorus()).withStyle(CompostElement.PHOSPHORUS.color())).append("  ")
                .append(Component.literal("K " + soil.potassium()).withStyle(CompostElement.POTASSIUM.color())));
        MutableComponent water = Component.literal(water(level, farmland, soil) + "%").withStyle(ChatFormatting.DARK_AQUA);
        BlockState above = level.getBlockState(farmland.above());
        CropSticksBlockEntity sticks = level.getBlockEntity(farmland.above()) instanceof CropSticksBlockEntity found && found.crop() != null ? found : null;
        GenePlant plant = sticks != null ? sticks.plant() : GenePlant.of(above);
        if (plant != null) {
            int age = sticks != null ? Math.min(sticks.age(), plant.maxAge()) : plant.ageOf(above);
            water.append(Component.literal("  ").append(line("compact_growth", age, plant.maxAge()).withStyle(ChatFormatting.DARK_GREEN)));
        }
        lines.add(water);
        CropGenes genes = sticks != null ? sticks.genes() : PlantedGenes.get(level, farmland.above());
        if (genes != null) lines.add(line("genes", genes.describe()));
        return lines;
    }

    /** The lines about the soil at a position, or an empty list if it isn't farmland. */
    public static List<Component> describe(Level level, BlockPos farmland, Player player) {
        if (com.mowmaster.projectcookbook.Arborist.Trees.isLog(level.getBlockState(farmland))) return com.mowmaster.projectcookbook.Arborist.Trees.describe(level, farmland, player);
        List<Component> lines = new ArrayList<>();
        BlockState farmState = level.getBlockState(farmland);
        SoilData soil = get(level, farmland);
        CropSticksBlockEntity sticks = level.getBlockEntity(farmland.above()) instanceof CropSticksBlockEntity found && found.crop() != null ? found : null;
        if (soil == null) {
            if (isFarmland(farmState)) {
                lines.add(line("vanilla").withStyle(ChatFormatting.BOLD));
                lines.add(line("vanilla_how").withStyle(ChatFormatting.GRAY));
                if (sticks != null) {
                    lines.add(Component.empty());
                    lines.add(sticks.crop().getName().copy().withStyle(ChatFormatting.UNDERLINE));
                    sticksLines(lines, sticks);
                }
            }
            return lines;
        }
        lines.add(line(farmState.getBlock() instanceof FertilizerBlock ? "title_fertilizer" : "title").withStyle(ChatFormatting.BOLD));
        lines.add(nutrient("nitrogen", soil.nitrogen()));
        lines.add(nutrient("phosphorus", soil.phosphorus()));
        lines.add(nutrient("potassium", soil.potassium()));
        int water = water(level, farmland, soil);
        int hydration = hydrationLevel(water);
        lines.add(line("water", "▮".repeat(hydration) + "▯".repeat(4 - hydration), water)
                .withStyle(hydration == 0 ? ChatFormatting.GOLD : ChatFormatting.DARK_AQUA));
        int source = sourceWater(level, farmland);
        if (source > 0) lines.add(line("water_source", source).withStyle(ChatFormatting.GRAY));
        lines.add(line("tilth", QualityTier.describe(soil.tilth())).withStyle(ChatFormatting.GRAY));
        soil.lastCrop().ifPresent(last -> {
            Block block = BuiltInRegistries.BLOCK.getValue(last);
            lines.add(line(soil.repeats() > 0 ? "last_crop_repeats" : "last_crop", block.getName(), soil.repeats() + 1).withStyle(ChatFormatting.GRAY));
        });
        BlockState above = level.getBlockState(farmland.above());
        CropGenes planted = sticks == null ? PlantedGenes.get(level, farmland.above()) : null;
        Block crop = sticks != null ? sticks.crop()
                : plantOf(above.getBlock()).builtInRegistryHolder().getData(PCDataMaps.CROP_NUTRIENTS) != null || planted != null ? above.getBlock() : null;
        if (crop != null) {
            Identifier id = BuiltInRegistries.BLOCK.getKey(crop);
            lines.add(Component.empty());
            lines.add(crop.getName().copy().withStyle(ChatFormatting.UNDERLINE));
            CropGenes genes = sticks != null ? sticks.genes() : planted;
            CropNeeds needs = genes != null ? genes.adjust(needs(crop)) : needs(crop);
            GenePlant plant = GenePlant.of(above);
            boolean grown = sticks != null ? sticks.isGrown() : plant != null && plant.isGrown(above);
            if (sticks != null) sticksLines(lines, sticks);
            else if (planted != null) lines.add(line("genes", planted.describe()));
            GrowthStatus status = grown ? GrowthStatus.GROWN : growthStatus(level, farmland, soil, needs);
            lines.add(status.displayName(needs.waterMin(), needs.waterMax()));
            lines.add(line("likes", needs.waterMin(), needs.waterMax(), String.format("%.1f", needs.coldest()), String.format("%.1f", needs.hottest()),
                    String.format("%.2f", temperature(level, farmland.above()))).withStyle(ChatFormatting.DARK_GRAY));
            if (isRotation(soil, id)) lines.add(line("rotation").withStyle(ChatFormatting.DARK_GREEN));
            float use = useMultiplier(soil, id);
            if (use > 1.0F) lines.add(line("same_crop", String.format("%.1f", use)).withStyle(ChatFormatting.GOLD));
            lines.add(line("expected", QualityTier.describe(harvestQuality(soil, crop, water, player))));
        }
        return lines;
    }

    /** A crop in sticks: how grown it is, its genes, and (breeder sticks) whether it's been crossbred. */
    private static void sticksLines(List<Component> lines, CropSticksBlockEntity sticks) {
        int max = sticks.plant().maxAge();
        lines.add(line("stage", Math.min(sticks.age(), max), max).withStyle(ChatFormatting.GRAY));
        lines.add(line("genes", sticks.genes().describe()));
        if (sticks.isBreeder()) {
            lines.add(line(sticks.bred() ? "bred" : "breeds_at", sticks.crossAge(), max).withStyle(ChatFormatting.DARK_PURPLE));
        }
    }
}
