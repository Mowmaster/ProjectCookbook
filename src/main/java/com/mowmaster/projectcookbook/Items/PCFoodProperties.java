package com.mowmaster.projectcookbook.Items;

import com.mowmaster.projectcookbook.Food.QualityScaledEffects;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.item.component.Consumables;

public class PCFoodProperties
{
    public static final FoodProperties PRIMITIVE_CARBS = new FoodProperties.Builder().nutrition(5).saturationModifier(0.6F).build();

    // Speed II for 60s with a 25% chance at Common quality; QualityScaledEffects scales all three by the bread's quality.
    public static final Consumable PRIMITIVE_CARBS_EFFECT = Consumables.defaultFood()
            .onConsume(QualityScaledEffects.of(new MobEffectInstance(MobEffects.SPEED, 1200, 1), 0.25f))
            .build();

}
