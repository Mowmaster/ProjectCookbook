package com.mowmaster.projectcookbook.Brewing;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * Data map value (projectcookbook:brew_fruits), on fruit added to a brew after primary fermentation: the volume (mB)
 * and sugar each adds (it ferments too), and the colour it lends the drink.
 */
public record BrewFruit(int volume, int sugar, int color) {
    public static final Codec<BrewFruit> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.intRange(0, 1000).fieldOf("volume").forGetter(BrewFruit::volume),
            Codec.intRange(0, 1000).fieldOf("sugar").forGetter(BrewFruit::sugar),
            Codec.INT.fieldOf("color").forGetter(BrewFruit::color)
    ).apply(instance, BrewFruit::new));
}
