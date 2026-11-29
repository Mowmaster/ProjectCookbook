package com.mowmaster.projectcookbook.Plating;

import com.mowmaster.projectcookbook.Registry.PCMobEffects;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;

/**
 * Comfort effects for a meal eaten off a plate. Presentation points come from the plate (PlateTier) plus the
 * garnish. These don't touch the food's own quality buffs; they keep the player fuller for longer:
 * Satiated (slower hunger), Hearty (faster natural regeneration while well fed) and a little bonus saturation.
 */
public final class Presentation {
    private Presentation() {}

    public static int durationTicks(int presentation) {
        return 20 * (60 + 30 * presentation);
    }

    public static int amplifier(int presentation) {
        return presentation >= 8 ? 2 : presentation >= 5 ? 1 : 0;
    }

    public static float bonusSaturation(int presentation) {
        return 0.2F * presentation;
    }

    public static void applyComfort(Player player, int presentation) {
        if (presentation <= 0) return;
        int duration = durationTicks(presentation);
        int amplifier = amplifier(presentation);
        player.addEffect(new MobEffectInstance(PCMobEffects.SATIATED, duration, amplifier));
        player.addEffect(new MobEffectInstance(PCMobEffects.HEARTY, duration, amplifier));

        FoodData food = player.getFoodData();
        food.setSaturation(Math.min(food.getSaturationLevel() + bonusSaturation(presentation), food.getFoodLevel()));
    }
}
