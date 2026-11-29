package com.mowmaster.projectcookbook.Food;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * Data map value (projectcookbook:serving_temperatures): a food that's better warm (fresh from cooking) or chilled
 * (held against ice or snow), and for how many seconds it stays that way.
 */
public record ServingTemperature(Temperature temperature, int seconds) {
    public static final Codec<ServingTemperature> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Temperature.CODEC.fieldOf("temperature").forGetter(ServingTemperature::temperature),
            Codec.intRange(1, 24000).fieldOf("seconds").forGetter(ServingTemperature::seconds)
    ).apply(instance, ServingTemperature::new));

    public static ServingTemperature hot(int seconds) {
        return new ServingTemperature(Temperature.HOT, seconds);
    }

    public static ServingTemperature cold(int seconds) {
        return new ServingTemperature(Temperature.COLD, seconds);
    }
}
