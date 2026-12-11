package com.mowmaster.projectcookbook.Food;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.effect.MobEffect;

import java.util.Optional;

/**
 * Data map value (projectcookbook:effect_profiles), on a mob effect: what it grows into in an exquisite or masterwork dish
 * (a companion effect alongside it), and what it turns into in a dish with something poisonous in it.
 */
public record EffectProfile(Optional<Holder<MobEffect>> evolved, Optional<Holder<MobEffect>> opposite) {
    public static final Codec<EffectProfile> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            BuiltInRegistries.MOB_EFFECT.holderByNameCodec().optionalFieldOf("evolved").forGetter(EffectProfile::evolved),
            BuiltInRegistries.MOB_EFFECT.holderByNameCodec().optionalFieldOf("opposite").forGetter(EffectProfile::opposite)
    ).apply(instance, EffectProfile::new));

    public static EffectProfile of(Holder<MobEffect> evolved, Holder<MobEffect> opposite) {
        return new EffectProfile(Optional.of(FoodEffects.registered(evolved)), Optional.of(FoodEffects.registered(opposite)));
    }
}
