package com.mowmaster.projectcookbook.Cooking;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/** Data map value (projectcookbook:stove_fuels): seconds of stove heat one item gives. */
public record StoveFuel(int seconds) {
    public static final Codec<StoveFuel> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.intRange(1, 36000).fieldOf("seconds").forGetter(StoveFuel::seconds)
    ).apply(instance, StoveFuel::new));
}
