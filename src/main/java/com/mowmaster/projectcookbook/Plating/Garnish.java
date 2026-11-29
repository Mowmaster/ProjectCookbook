package com.mowmaster.projectcookbook.Plating;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/** Data map value (projectcookbook:garnishes): an item that can garnish a plated meal, and the presentation it adds. */
public record Garnish(int presentation) {
    public static final Codec<Garnish> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.intRange(0, 8).optionalFieldOf("presentation", 1).forGetter(Garnish::presentation)
    ).apply(instance, Garnish::new));
}
