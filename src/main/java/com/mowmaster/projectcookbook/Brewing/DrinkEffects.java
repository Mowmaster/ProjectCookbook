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
 * (BrewKind.baseEffect: mead Regeneration, cider Haste, beer Strength):
 * <ul>
 * <li>Its main effect (stronger from 16% alcohol).</li>
 * <li>Depth 1: it lasts half as long again. Depth 2: Absorption too. Depth 3: Lifesteal too. Depth 4: its main effect and
 *     Lifesteal a level stronger.</li>
 * <li>Its fruit adds its own effect (projectcookbook:brew_fruits), longer the stronger the fruit's flavour.</li>
 * <li>A mead of one flower's honey has the flower's effect, evolving with its depth (Apiarist/FlowerHoney).</li>
 * <li>Beer: bittering hops add Resistance, hop flavour a little food, hop aroma Luck (longer the more hops), and each
 *     spice its own effect (projectcookbook:brew_spices).</li>
 * </ul>
 * Strong drinks (12% or more) make you dizzy for a moment; a drink that has turned makes you queasy and does little good.
 * Fruit and grain drinks (not mead) build on effects you already have from food: their level and time are added on, and
 * an effect you don't have yet comes twice as strong and twice as long (Food/FoodEffects.enhance).
 */
public final class DrinkEffects {
    private DrinkEffects() {}

    public static void apply(LivingEntity entity, Drink drink, long day) {
        apply(entity, drink, day, 1.0F, true);
    }

    /**
     * Drinking some of a drink: a full bottle is 1 (a glass less, its share of a bottle), its effects that much as long.
     * Glasses are sipped: no dizziness from strong drinks (nausea false).
     */
    public static void apply(LivingEntity entity, Drink drink, long day, float share, boolean nausea) {
        // Fruit and grain drinks build on the matching effects food gave (Food/FoodEffects.enhance); mead doesn't
        boolean enhances = drink.kind().enhancesFood();
        for (MobEffectInstance effect : effects(drink, day, share, nausea)) {
            if (enhances && effect.getEffect().value().isBeneficial()) com.mowmaster.projectcookbook.Food.FoodEffects.enhance(entity, effect);
            else entity.addEffect(effect);
        }
    }

    /** What drinking this share of a bottle of it does (see apply). */
    public static java.util.List<MobEffectInstance> effects(Drink drink, long day, float share, boolean nausea) {
        java.util.List<MobEffectInstance> out = new java.util.ArrayList<>();
        Ageing.Aged aged = Ageing.of(drink, day);
        int tier = QualityTier.fromLevel(aged.quality()).ordinal();
        float seconds = (10.0F + aged.abv() * 2.0F) * (1.0F + 0.25F * tier);
        if (aged.depth() >= 1) seconds *= 1.5F;
        if (aged.turned()) seconds *= 0.25F;
        int ticks = Math.max(20, Math.round(seconds * 20.0F * share));
        int strength = (aged.abv() >= 16.0F ? 1 : 0) + (aged.depth() >= 4 ? 1 : 0);

        out.add(new MobEffectInstance(drink.kind().baseEffect(), ticks, strength));
        if (aged.depth() >= 2) out.add(new MobEffectInstance(MobEffects.ABSORPTION, ticks, 0));
        if (aged.depth() >= 3) out.add(new MobEffectInstance(PCMobEffects.LIFESTEAL, ticks, aged.depth() >= 4 ? 1 : 0));

        drink.fruit().ifPresent(id -> {
            BrewFruit fruit = BuiltInRegistries.ITEM.getValue(id).builtInRegistryHolder().getData(PCDataMaps.BREW_FRUITS);
            if (fruit != null) {
                fruit.effect().ifPresent(effect -> out.add(new MobEffectInstance(effect, fruitTicks(aged, ticks), 0)));
            } else {
                // A flower mead (from one flower's honey): the flower's effect, evolving as it ages
                out.addAll(com.mowmaster.projectcookbook.Apiarist.FlowerHoney.meadEffects(id, aged.depth(), ticks));
            }
        });

        // Beer: bittering hops toughen (Resistance), hop flavour feeds a little, aroma brings Luck; spices add their own effects
        drink.beer().ifPresent(beer -> {
            if (beer.bitterLevel() > 0) out.add(new MobEffectInstance(MobEffects.RESISTANCE, ticks * beer.bitterLevel() / 3, 0));
            if (beer.flavourLevel() > 0) out.add(new MobEffectInstance(MobEffects.SATURATION, Math.max(1, Math.round(beer.flavourLevel() * share)), 0));
            if (beer.aromaLevel() > 0) out.add(new MobEffectInstance(MobEffects.LUCK, ticks * beer.aromaLevel() / 3, 0));
            for (net.minecraft.resources.Identifier id : beer.spices()) {
                BrewSpice spice = BrewSpice.of(id);
                if (spice != null) spice.effect().ifPresent(effect -> out.add(new MobEffectInstance(effect, ticks / 2, 0)));
            }
        });

        if (nausea && aged.abv() >= 12.0F) out.add(new MobEffectInstance(MobEffects.NAUSEA, 100, 0));
        if (aged.turned()) {
            out.add(new MobEffectInstance(MobEffects.NAUSEA, Math.round(200 * share), 0));
            out.add(new MobEffectInstance(MobEffects.HUNGER, Math.round(300 * share), 0));
        }
        return out;
    }

    /** Tooltip: "Strength II (0:45), Absorption (0:45)". */
    public static net.minecraft.network.chat.MutableComponent describe(java.util.List<MobEffectInstance> effects) {
        net.minecraft.network.chat.MutableComponent text = net.minecraft.network.chat.Component.empty();
        for (int i = 0; i < effects.size(); i++) {
            MobEffectInstance effect = effects.get(i);
            if (i > 0) text.append(", ");
            text.append(effect.getEffect().value().getDisplayName());
            if (effect.getAmplifier() > 0) text.append(" ").append(net.minecraft.network.chat.Component.translatable("enchantment.level." + (effect.getAmplifier() + 1)));
            int seconds = effect.getDuration() / 20;
            text.append(String.format(" (%d:%02d)", seconds / 60, seconds % 60));
        }
        return text;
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
