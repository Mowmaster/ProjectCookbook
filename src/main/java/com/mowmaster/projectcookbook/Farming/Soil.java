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
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.UnaryOperator;

/**
 * Soil and crop quality. A grown crop's harvest gets a quality from the soil it grew in:
 * <ul>
 * <li>Nutrients: the nutrients the crop needs (CropNeeds), as a share of full, give up to Fine 3 stars.</li>
 * <li>Wet farmland is fine; dry costs a star.</li>
 * <li>Rotation: a different crop than last time here is a star better; the same crop again is a star worse, and takes
 *     half as much again out of the soil.</li>
 * <li>Capped by the hoe the farmland was tilled with (its quality cap), and by the harvester's Farming skill.</li>
 * </ul>
 * Each harvest takes the crop's nutrients out of the soil; fallow soil creeps back toward NATURAL; fertilizers top it up.
 */
public final class Soil {
    private Soil() {}

    private static final long TICKS_PER_DAY = 24000L;
    /** Most quality nutrients alone give (Fine 3 stars). */
    private static final int MAX_NUTRIENT_QUALITY = QualityTier.FINE.lastLevel();

    public static long today(Level level) {
        return level.getOverworldClockTime() / TICKS_PER_DAY;
    }

    public static boolean isFarmland(BlockState state) {
        return state.getBlock() instanceof FarmlandBlock;
    }

    /** The farmland for a clicked or looked-at block: itself, or the farmland under a crop. Null if neither. */
    public static @Nullable BlockPos farmlandAt(Level level, BlockPos pos) {
        if (isFarmland(level.getBlockState(pos))) return pos;
        BlockPos below = pos.below();
        return isFarmland(level.getBlockState(below)) ? below : null;
    }

    /** The soil at a farmland position, with its fallow recovery up to today. */
    public static SoilData get(Level level, BlockPos farmland) {
        LevelChunk chunk = level.getChunkAt(farmland);
        return chunk.getData(PCAttachments.SOIL).get(farmland).recovered(today(level));
    }

    public static void update(Level level, BlockPos farmland, UnaryOperator<SoilData> change) {
        LevelChunk chunk = level.getChunkAt(farmland);
        SoilMap map = chunk.getData(PCAttachments.SOIL);
        map.put(farmland, change.apply(map.get(farmland).recovered(today(level))));
        chunk.markUnsaved();
    }

    public static CropNeeds needs(Block crop) {
        CropNeeds needs = crop.builtInRegistryHolder().getData(PCDataMaps.CROP_NUTRIENTS);
        return needs != null && needs.total() > 0 ? needs : CropNeeds.DEFAULT;
    }

    /** The share (0 to 100) of the nutrients this crop needs that the soil has. */
    public static int nutrientScore(SoilData soil, CropNeeds needs) {
        int total = needs.total();
        return (soil.nitrogen() * needs.nitrogen() + soil.phosphorus() * needs.phosphorus() + soil.potassium() * needs.potassium()) / total;
    }

    public static boolean isWet(BlockState farmland) {
        return farmland.getOptionalValue(FarmlandBlock.MOISTURE).orElse(0) >= FarmlandBlock.MAX_MOISTURE;
    }

    /** -1 for the same crop as last time, +1 for a different one, 0 for fresh soil. */
    public static int rotation(SoilData soil, Identifier crop) {
        return soil.lastCrop().map(last -> last.equals(crop) ? -1 : 1).orElse(0);
    }

    /** The quality a crop here would be harvested at by this player (or by no one: Poor 3 stars at best). */
    public static int harvestQuality(SoilData soil, Block crop, BlockState farmland, @Nullable Player player) {
        Identifier id = BuiltInRegistries.BLOCK.getKey(crop);
        int level = Math.round(nutrientScore(soil, needs(crop)) / 100.0F * MAX_NUTRIENT_QUALITY);
        if (!isWet(farmland)) level--;
        level += rotation(soil, id);
        level = Math.min(level, soil.tilth());
        level = Math.min(level, player != null ? Skills.qualityCap(player, Skill.FARMING) : SoilData.DEFAULT_TILTH);
        return Mth.clamp(level, QualityTier.MIN_LEVEL, QualityTier.MAX_LEVEL);
    }

    /** The soil after a harvest: the crop's nutrients taken out (half as much again for the same crop twice). */
    public static SoilData afterHarvest(SoilData soil, Block crop, long day) {
        CropNeeds needs = needs(crop);
        Identifier id = BuiltInRegistries.BLOCK.getKey(crop);
        float use = rotation(soil, id) < 0 ? 1.5F : 1.0F;
        return soil.add(-Math.round(needs.nitrogen() * use), -Math.round(needs.phosphorus() * use), -Math.round(needs.potassium() * use)).harvested(id, day);
    }

    // ---- What readers see (MowLib's reading label, worked out on the server) ----

    private static MutableComponent line(String key, Object... args) {
        return Component.translatable("soil." + PCReferences.MODID + "." + key, args);
    }

    private static Component nutrient(String key, int value) {
        ChatFormatting color = value >= 70 ? ChatFormatting.DARK_GREEN : value >= SoilData.NATURAL ? ChatFormatting.GOLD : ChatFormatting.RED;
        return line(key, value).withStyle(color);
    }

    public static List<Component> describe(Level level, BlockPos farmland, Player player) {
        List<Component> lines = new ArrayList<>();
        SoilData soil = get(level, farmland);
        BlockState farmState = level.getBlockState(farmland);
        lines.add(Component.empty().append(nutrient("nitrogen", soil.nitrogen())).append("  ")
                .append(nutrient("phosphorus", soil.phosphorus())).append("  ").append(nutrient("potassium", soil.potassium())));
        lines.add(line(isWet(farmState) ? "wet" : "dry").withStyle(isWet(farmState) ? ChatFormatting.DARK_AQUA : ChatFormatting.GOLD));
        lines.add(line("tilth", QualityTier.describe(soil.tilth())).withStyle(ChatFormatting.GRAY));
        soil.lastCrop().ifPresent(last -> {
            Block block = BuiltInRegistries.BLOCK.getValue(last);
            lines.add(line("last_crop", block.getName()).withStyle(ChatFormatting.GRAY));
        });
        BlockState above = level.getBlockState(farmland.above());
        if (!above.isAir() && !isFarmland(above) && above.getBlock().builtInRegistryHolder().getData(PCDataMaps.CROP_NUTRIENTS) != null) {
            Block crop = above.getBlock();
            if (rotation(soil, BuiltInRegistries.BLOCK.getKey(crop)) < 0) lines.add(line("same_crop").withStyle(ChatFormatting.RED));
            lines.add(line("expected", QualityTier.describe(harvestQuality(soil, crop, farmState, player))));
        }
        return lines;
    }
}
