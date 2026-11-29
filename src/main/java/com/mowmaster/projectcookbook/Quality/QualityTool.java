package com.mowmaster.projectcookbook.Quality;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * Data map value (projectcookbook:quality_tools) for items that work as tools in quality recipes.
 * Tools don't count toward the ingredient average.
 *
 * @param maxLevel the best quality level this tool can produce (0-14; primitive tools cap low)
 * @param bonus    levels (grades) added on top of the ingredient average; better tools add a little more
 */
public record QualityTool(int maxLevel, int bonus) {
    public static final Codec<QualityTool> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.intRange(QualityTier.MIN_LEVEL, QualityTier.MAX_LEVEL).optionalFieldOf("max_level", QualityTier.MAX_LEVEL).forGetter(QualityTool::maxLevel),
            Codec.intRange(0, QualityTier.MAX_LEVEL).optionalFieldOf("bonus", 0).forGetter(QualityTool::bonus)
    ).apply(instance, QualityTool::new));
}
