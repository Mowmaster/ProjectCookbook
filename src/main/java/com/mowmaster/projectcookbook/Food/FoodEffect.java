package com.mowmaster.projectcookbook.Food;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.item.Item;

import java.util.List;
import java.util.Optional;

/**
 * Data map value (projectcookbook:food_effects), on an ingredient or food: the effect it brings to whatever it's eaten in
 * (FoodEffects). Proteins strengthen, dairy makes you resilient, vegetables help with the world around you, fruit helps you
 * get around, grains keep you going. Every cut of one creature has the same effect; each vegetable, grain, fruit and milk
 * its own. How refined or processed it is sets its potency (milk 0.5, butter 1, cheese 1.5), and ageing (cured, fermented,
 * aged cheese) how much longer it lasts.
 *
 * @param effect      its effect (none for one that only adds its parts, or only poisons)
 * @param milk        a dairy food: its effect is its milk's (MilkKind: cow, goat, mare), whatever its effect says
 * @param potency     how much of its effect it brings (1: as much as a plain serving)
 * @param duration    how much longer what it's eaten in lasts (1: no longer; aged and cured things more)
 * @param poisonous   it turns a dish's effects into their opposites (EffectProfile)
 * @param ingredients what a dish without a cookbook recipe is made of (rabbit stew: rabbit, carrot, potato, mushroom), or what
 *                    a seasoning blend is made of
 * @param seasoning   an herb or spice: it goes in by the unit, a pinch for the whole batch, and every serving gets all of it;
 *                    each level of its effect takes four times as much as the last (1 unit I, 4 II, 16 III, 64 IV)
 * @param raw         a raw ingredient (meat, fish, eggs, milk, farmed produce): eaten as it is it does nothing; only what's
 *                    made from it brings its effect (foraged foods aren't raw: they're eaten as found)
 */
public record FoodEffect(Optional<Holder<MobEffect>> effect, boolean milk, float potency, float duration, boolean poisonous, List<Holder<Item>> ingredients,
                         boolean seasoning, boolean raw) {
    public static final Codec<FoodEffect> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            BuiltInRegistries.MOB_EFFECT.holderByNameCodec().optionalFieldOf("effect").forGetter(FoodEffect::effect),
            Codec.BOOL.optionalFieldOf("milk", false).forGetter(FoodEffect::milk),
            Codec.floatRange(0.0F, 16.0F).optionalFieldOf("potency", 1.0F).forGetter(FoodEffect::potency),
            Codec.floatRange(0.0F, 4.0F).optionalFieldOf("duration", 1.0F).forGetter(FoodEffect::duration),
            Codec.BOOL.optionalFieldOf("poisonous", false).forGetter(FoodEffect::poisonous),
            BuiltInRegistries.ITEM.holderByNameCodec().listOf().optionalFieldOf("ingredients", List.of()).forGetter(FoodEffect::ingredients),
            Codec.BOOL.optionalFieldOf("seasoning", false).forGetter(FoodEffect::seasoning),
            Codec.BOOL.optionalFieldOf("raw", false).forGetter(FoodEffect::raw)
    ).apply(instance, FoodEffect::new));

    public static FoodEffect of(Holder<MobEffect> effect, float potency, float duration) {
        return new FoodEffect(Optional.of(FoodEffects.registered(effect)), false, potency, duration, false, List.of(), false, false);
    }

    /** An herb or spice (see seasoning). */
    public static FoodEffect seasoning(Holder<MobEffect> effect, float potency, float duration) {
        return new FoodEffect(Optional.of(FoodEffects.registered(effect)), false, potency, duration, false, List.of(), true, false);
    }

    /** A blend of herbs or spices, going in by the unit (Italian seasoning). */
    public static FoodEffect blend(List<Holder<Item>> herbs) {
        return new FoodEffect(Optional.empty(), false, 1.0F, 1.0F, false, herbs, true, false);
    }

    /** The same, as a raw ingredient (see raw). */
    public FoodEffect asRaw() {
        return new FoodEffect(effect, milk, potency, duration, poisonous, ingredients, seasoning, true);
    }

    public static FoodEffect dairy(float potency, float duration) {
        return new FoodEffect(Optional.empty(), true, potency, duration, false, List.of(), false, false);
    }

    public static FoodEffect poison() {
        return new FoodEffect(Optional.empty(), false, 1.0F, 1.0F, true, List.of(), false, false);
    }

    public static FoodEffect madeOf(List<Holder<Item>> ingredients) {
        return new FoodEffect(Optional.empty(), false, 1.0F, 1.0F, false, ingredients, false, false);
    }
}
