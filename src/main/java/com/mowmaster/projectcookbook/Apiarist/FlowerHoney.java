package com.mowmaster.projectcookbook.Apiarist;

import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Quality.QualityHelper;
import com.mowmaster.projectcookbook.Quality.QualityTier;
import com.mowmaster.projectcookbook.Registry.PCDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.SuspiciousStewEffects;
import net.minecraft.world.level.block.SuspiciousEffectHolder;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Honey from one flower (projectcookbook:honey_flower on a honey bottle, named "Dandelion Honey"): drinking it gives
 * the flower's effect, the one it gives a suspicious stew (any flower that has one, modded too), for longer the better
 * the honey. Mead brewed from it keeps the effect, and ageing evolves it (DrinkEffects): it lasts longer, at depth 2 a
 * harmful effect mellows into a good one, at depth 3 it's a level stronger, and at depth 4 a good one gains a companion.
 */
public final class FlowerHoney {
    private FlowerHoney() {}

    /** How much longer honey's effect lasts than the flower's stew effect. */
    private static final int HONEY_LONGER = 4;

    public static @Nullable Identifier flower(ItemStack stack) {
        return stack.get(PCDataComponents.HONEY_FLOWER.get());
    }

    /** Makes a honey bottle this flower's honey ("Dandelion Honey"). */
    public static ItemStack withFlower(ItemStack honey, Identifier flower) {
        honey.set(PCDataComponents.HONEY_FLOWER.get(), flower);
        honey.set(DataComponents.ITEM_NAME, Component.translatable("item." + PCReferences.MODID + ".flower_honey", flowerName(flower)));
        return honey;
    }

    public static Component flowerName(Identifier flower) {
        return BuiltInRegistries.ITEM.getValue(flower).getDefaultInstance().getHoverName();
    }

    /** A flower's effects (its suspicious stew effects), or none. */
    public static List<SuspiciousStewEffects.Entry> effects(Identifier flower) {
        SuspiciousEffectHolder holder = SuspiciousEffectHolder.tryGet(BuiltInRegistries.ITEM.getValue(flower));
        return holder != null ? holder.getSuspiciousEffects().effects() : List.of();
    }

    /** Drinking flower honey: its flower's effects, longer the better the honey. */
    public static void drink(LivingEntity entity, ItemStack honey) {
        Identifier flower = flower(honey);
        if (flower == null) return;
        float longer = HONEY_LONGER * QualityTier.durationMultiplier(QualityHelper.getLevel(honey));
        for (SuspiciousStewEffects.Entry entry : effects(flower)) {
            entity.addEffect(new MobEffectInstance(entry.effect(), Math.max(20, Math.round(entry.duration() * longer)), 0));
        }
    }

    // ---- Evolving in a mead ----

    /** Harmful flower effects an aged mead mellows into good ones. */
    private static final Map<MobEffect, Holder<MobEffect>> MELLOWS = Map.of(
            MobEffects.POISON.value(), MobEffects.REGENERATION,
            MobEffects.WITHER.value(), MobEffects.RESISTANCE,
            MobEffects.WEAKNESS.value(), MobEffects.STRENGTH,
            MobEffects.BLINDNESS.value(), MobEffects.NIGHT_VISION,
            MobEffects.NAUSEA.value(), MobEffects.SPEED);

    /** Good flower effects a fully aged mead adds a companion to. */
    private static final Map<MobEffect, Holder<MobEffect>> COMPANIONS = Map.of(
            MobEffects.SATURATION.value(), MobEffects.ABSORPTION,
            MobEffects.NIGHT_VISION.value(), MobEffects.INVISIBILITY,
            MobEffects.FIRE_RESISTANCE.value(), MobEffects.RESISTANCE,
            MobEffects.JUMP_BOOST.value(), MobEffects.SLOW_FALLING,
            MobEffects.REGENERATION.value(), MobEffects.HEALTH_BOOST,
            MobEffects.SPEED.value(), MobEffects.HASTE,
            MobEffects.STRENGTH.value(), MobEffects.HEALTH_BOOST,
            MobEffects.RESISTANCE.value(), MobEffects.ABSORPTION);

    /** A flower mead's effects, as its flavour depth (0 to 4) evolves them, for this long. */
    public static List<MobEffectInstance> meadEffects(Identifier flower, int depth, int ticks) {
        List<MobEffectInstance> out = new ArrayList<>();
        int duration = Math.round(ticks * (0.5F + 0.25F * depth));
        int amplifier = depth >= 3 ? 1 : 0;
        for (SuspiciousStewEffects.Entry entry : effects(flower)) {
            Holder<MobEffect> effect = entry.effect();
            if (depth >= 2 && !effect.value().isBeneficial() && MELLOWS.containsKey(effect.value())) effect = MELLOWS.get(effect.value());
            out.add(new MobEffectInstance(effect, duration, amplifier));
            if (depth >= 4 && COMPANIONS.containsKey(effect.value())) out.add(new MobEffectInstance(COMPANIONS.get(effect.value()), duration / 2, 0));
        }
        return out;
    }

    /** Tooltip: "Flower honey: Night Vision". */
    public static @Nullable Component describe(ItemStack honey) {
        Identifier flower = flower(honey);
        if (flower == null) return null;
        MutableComponent names = Component.empty();
        List<SuspiciousStewEffects.Entry> effects = effects(flower);
        for (int i = 0; i < effects.size(); i++) {
            if (i > 0) names.append(", ");
            names.append(effects.get(i).effect().value().getDisplayName());
        }
        if (effects.isEmpty()) names.append(Component.translatable("honey." + PCReferences.MODID + ".no_effect"));
        return Component.translatable("honey." + PCReferences.MODID + ".effect", names).withStyle(ChatFormatting.LIGHT_PURPLE);
    }
}
