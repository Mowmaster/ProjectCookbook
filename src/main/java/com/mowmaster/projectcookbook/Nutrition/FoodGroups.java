package com.mowmaster.projectcookbook.Nutrition;

import com.mojang.serialization.Codec;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

/**
 * Data map value (projectcookbook:food_groups): how much of each food group one item counts as.
 * Bread is {"grain": 1.0}; a stew might be {"protein": 0.5, "vegetable": 0.5}.
 * It also marks an item as a quality ingredient: items with food groups count toward a recipe's quality.
 */
public record FoodGroups(Map<FoodGroup, Float> values) {
    public static final Codec<FoodGroups> CODEC = Codec.unboundedMap(FoodGroup.CODEC, Codec.floatRange(0.0F, 16.0F))
            .xmap(FoodGroups::new, FoodGroups::values);

    public FoodGroups {
        // EnumMap keeps the groups in enum order for tooltips
        values = values.isEmpty() ? Map.of() : Collections.unmodifiableMap(new EnumMap<>(values));
    }

    public static FoodGroups of(FoodGroup group) {
        return new FoodGroups(Map.of(group, 1.0F));
    }

    public static FoodGroups of(FoodGroup a, float amountA, FoodGroup b, float amountB) {
        return new FoodGroups(Map.of(a, amountA, b, amountB));
    }

    public static FoodGroups of(FoodGroup a, float amountA, FoodGroup b, float amountB, FoodGroup c, float amountC) {
        return new FoodGroups(Map.of(a, amountA, b, amountB, c, amountC));
    }

    public float get(FoodGroup group) {
        return values.getOrDefault(group, 0.0F);
    }
}
