package com.mowmaster.projectcookbook.Farming;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * Data map value (projectcookbook:compostables) on items: what a layer of it in a compost bin gives (nitrogen: wool,
 * feathers, grass, leaves; phosphorus: seeds, bones, fish; potassium: fruit, flowers, straw, kelp, sticks), and whether
 * it's meat (a bin with meat takes four times as long).
 */
public record Compostable(CompostElement element, boolean meat) {
    public static final Codec<Compostable> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            CompostElement.CODEC.fieldOf("element").forGetter(Compostable::element),
            Codec.BOOL.optionalFieldOf("meat", false).forGetter(Compostable::meat)
    ).apply(instance, Compostable::new));
}
