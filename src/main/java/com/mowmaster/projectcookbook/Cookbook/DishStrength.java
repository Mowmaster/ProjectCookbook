package com.mowmaster.projectcookbook.Cookbook;

import com.mojang.serialization.Codec;
import com.mowmaster.projectcookbook.Registry.PCDataComponents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;

import java.util.Map;

/**
 * How strong a serving from a pot is in each of its recipe's key ingredients (projectcookbook:dish_strength): 1 is as the
 * recipe asks, 2 twice as much of it in each serving, 0.5 half (watered down). Kept on the dish for food effects to read
 * (later: twice the chicken, twice what the chicken gives). For now its overall strength (the average) scales the food's
 * nutrition and saturation, between MIN and MAX.
 */
public final class DishStrength {
    private DishStrength() {}

    public static final Codec<Map<Identifier, Float>> CODEC = Codec.unboundedMap(Identifier.CODEC, Codec.floatRange(0.0F, 64.0F));
    public static final float MIN = 0.25F;
    public static final float MAX = 3.0F;

    /** The average strength (1 if there's nothing to go by). */
    public static float overall(Map<Identifier, Float> strength) {
        if (strength.isEmpty()) return 1.0F;
        float sum = 0;
        for (float value : strength.values()) sum += value;
        return Math.max(MIN, Math.min(MAX, sum / strength.size()));
    }

    /** Puts the strengths on a served dish and scales its food by the overall strength (unless it's exactly as asked). */
    public static void apply(ItemStack dish, Map<Identifier, Float> strength) {
        if (dish.isEmpty() || strength.isEmpty()) return;
        float overall = overall(strength);
        if (Math.abs(overall - 1.0F) < 0.01F) return;
        dish.set(PCDataComponents.DISH_STRENGTH.get(), Map.copyOf(strength));
        FoodProperties food = dish.get(DataComponents.FOOD);
        if (food != null) {
            dish.set(DataComponents.FOOD, new FoodProperties(Math.max(1, Math.round(food.nutrition() * overall)), food.saturation() * overall, food.canAlwaysEat()));
        }
    }
}
