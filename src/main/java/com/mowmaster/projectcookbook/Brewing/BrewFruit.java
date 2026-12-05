package com.mowmaster.projectcookbook.Brewing;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.effect.MobEffect;

import java.util.Optional;

/**
 * Data map value (projectcookbook:brew_fruits), on fruit added to a brew after primary fermentation: the volume (mB)
 * and sugar each adds (it ferments too), the colour it lends the drink, and the effect it adds to drinking it (longer
 * the stronger its flavour).
 */
public record BrewFruit(int volume, int sugar, int color, Optional<Holder<MobEffect>> effect) {
    public static final Codec<BrewFruit> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.intRange(0, 1000).fieldOf("volume").forGetter(BrewFruit::volume),
            Codec.intRange(0, 1000).fieldOf("sugar").forGetter(BrewFruit::sugar),
            Codec.INT.fieldOf("color").forGetter(BrewFruit::color),
            BuiltInRegistries.MOB_EFFECT.holderByNameCodec().optionalFieldOf("effect").forGetter(BrewFruit::effect)
    ).apply(instance, BrewFruit::new));
}
