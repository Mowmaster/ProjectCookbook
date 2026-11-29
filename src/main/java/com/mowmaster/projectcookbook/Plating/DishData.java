package com.mowmaster.projectcookbook.Plating;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.Optional;

/**
 * Data map value (projectcookbook:dishes): an item that goes in a serving dish and is served as several portions.
 * Each portion's nutrition and saturation default to the item's food values divided by the portions; set them for
 * dishes without food values (cake).
 */
public record DishData(int portions, Optional<Integer> nutrition, Optional<Float> saturation) {
    public static final Codec<DishData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.intRange(1, 32).fieldOf("portions").forGetter(DishData::portions),
            Codec.intRange(0, 20).optionalFieldOf("nutrition").forGetter(DishData::nutrition),
            Codec.floatRange(0.0F, 20.0F).optionalFieldOf("saturation").forGetter(DishData::saturation)
    ).apply(instance, DishData::new));

    public static DishData of(int portions) {
        return new DishData(portions, Optional.empty(), Optional.empty());
    }

    public static DishData of(int portions, int nutrition, float saturation) {
        return new DishData(portions, Optional.of(nutrition), Optional.of(saturation));
    }
}
