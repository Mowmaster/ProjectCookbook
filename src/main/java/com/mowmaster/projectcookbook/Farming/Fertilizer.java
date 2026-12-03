package com.mowmaster.projectcookbook.Farming;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * Data map value (projectcookbook:fertilizers) on items: what one adds to farmland's nitrogen, phosphorus and
 * potassium when used on it (or on the crop growing in it). sneak: only while sneaking (bone meal, which otherwise
 * grows the crop as in vanilla).
 */
public record Fertilizer(int nitrogen, int phosphorus, int potassium, boolean sneak) {
    public static final Codec<Fertilizer> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.intRange(0, 100).optionalFieldOf("n", 0).forGetter(Fertilizer::nitrogen),
            Codec.intRange(0, 100).optionalFieldOf("p", 0).forGetter(Fertilizer::phosphorus),
            Codec.intRange(0, 100).optionalFieldOf("k", 0).forGetter(Fertilizer::potassium),
            Codec.BOOL.optionalFieldOf("sneak", false).forGetter(Fertilizer::sneak)
    ).apply(instance, Fertilizer::new));
}
