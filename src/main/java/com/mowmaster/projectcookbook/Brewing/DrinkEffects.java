package com.mowmaster.projectcookbook.Brewing;

import com.mowmaster.projectcookbook.Quality.QualityTier;
import com.mowmaster.projectcookbook.Registry.PCDataMaps;
import com.mowmaster.projectcookbook.Registry.PCMobEffects;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;

/**
 * What drinking a drink does. Its alcohol sets how strong and long its effects are, its quality makes them last longer,
 * and its flavour depth (Ageing) turns a simple effect into a richer one. Its main effect is the drink's
 * (BrewKind.baseEffect: mead Regeneration, cider Haste):
 * <ul>
 * <li>Its main effect (stronger from 16% alcohol).</li>
 * <li>Depth 1: it lasts half as long again. Depth 2: Absorption too. Depth 3: Lifesteal too. Depth 4: its main effect and
 *     Lifesteal a level stronger.</li>
 * <li>Its fruit adds its own effect (projectcookbook:brew_fruits), longer the stronger the fruit's flavour.</li>
 * </ul>
 * Strong drinks (12% or more) make you dizzy for a moment; a drink that has turned makes you queasy and does little good.
 */
public final class DrinkEffects {
    private DrinkEffects() {}

    public static void apply(LivingEntity entity, Drink drink, long day) {
        Ageing.Aged aged = Ageing.of(drink, day);
        int tier = QualityTier.fromLevel(aged.quality()).ordinal();
        float seconds = (10.0F + aged.abv() * 2.0F) * (1.0F + 0.25F * tier);
        if (aged.depth() >= 1) seconds *= 1.5F;
        if (aged.turned()) seconds *= 0.25F;
        int ticks = Math.round(seconds * 20.0F);
        int strength = (aged.abv() >= 16.0F ? 1 : 0) + (aged.depth() >= 4 ? 1 : 0);

        entity.addEffect(new MobEffectInstance(drink.kind().baseEffect(), ticks, strength));
        if (aged.depth() >= 2) entity.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, ticks, 0));
        if (aged.depth() >= 3) entity.addEffect(new MobEffectInstance(PCMobEffects.LIFESTEAL, ticks, aged.depth() >= 4 ? 1 : 0));

        drink.fruit().map(BuiltInRegistries.ITEM::getValue).map(item -> item.builtInRegistryHolder().getData(PCDataMaps.BREW_FRUITS))
                .flatMap(BrewFruit::effect).ifPresent(effect -> entity.addEffect(new MobEffectInstance(effect, fruitTicks(aged, ticks), 0)));

        if (aged.abv() >= 12.0F) entity.addEffect(new MobEffectInstance(MobEffects.NAUSEA, 100, 0));
        if (aged.turned()) {
            entity.addEffect(new MobEffectInstance(MobEffects.NAUSEA, 200, 0));
            entity.addEffect(new MobEffectInstance(MobEffects.HUNGER, 300, 0));
        }
    }

    /** The fruit's effect lasts from 60% (crisp) to 140% (intense) of the drink's own. */
    private static int fruitTicks(Ageing.Aged aged, int ticks) {
        int step = aged.intensity().map(Enum::ordinal).orElse(0);
        return Math.round(ticks * (0.6F + 0.2F * step));
    }

    public static Holder<MobEffect> lifesteal() {
        return PCMobEffects.LIFESTEAL;
    }
}
