package com.mowmaster.projectcookbook.Brewing;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

/**
 * Lifesteal: hitting something heals you for some of the damage dealt (15% a level; BrewingEvents). From deep, well
 * aged drinks (DrinkEffects).
 */
public class LifestealEffect extends MobEffect {
    public static final float PER_LEVEL = 0.15F;

    public LifestealEffect() {
        super(MobEffectCategory.BENEFICIAL, 0x8A0303);
    }
}
