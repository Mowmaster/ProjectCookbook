package com.mowmaster.projectcookbook.Cooking;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.ArrayList;
import java.util.List;

/**
 * Data map value (projectcookbook:pot_recipes), keyed by the dish it makes: the ingredients (any order, one item each),
 * the seconds it cooks, how many servings it gives, and the liquid it cooks in (default 1 level of water; a stock or
 * broth recipe can ask for something else). A dish with a container (stew: bowl) is served into that
 * container; others are taken empty-handed.
 */
public record PotRecipe(List<Ingredient> ingredients, int seconds, int servings, Identifier liquid, int liquidLevels) {
    public static final int MAX_INGREDIENTS = 6;
    /** Levels of liquid a pot holds (a bucket's worth). */
    public static final int MAX_LIQUID = 3;
    public static final Identifier WATER = Identifier.withDefaultNamespace("water");

    public static final Codec<PotRecipe> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Ingredient.CODEC.listOf().fieldOf("ingredients").forGetter(PotRecipe::ingredients),
            Codec.intRange(1, 3600).fieldOf("seconds").forGetter(PotRecipe::seconds),
            Codec.intRange(1, 16).optionalFieldOf("servings", 1).forGetter(PotRecipe::servings),
            Identifier.CODEC.optionalFieldOf("liquid", WATER).forGetter(PotRecipe::liquid),
            Codec.intRange(1, MAX_LIQUID).optionalFieldOf("liquid_levels", 1).forGetter(PotRecipe::liquidLevels)
    ).apply(instance, PotRecipe::new));

    /** A recipe cooked in water (1 level). */
    public PotRecipe(List<Ingredient> ingredients, int seconds, int servings) {
        this(ingredients, seconds, servings, WATER, 1);
    }

    public boolean hasLiquid(@org.jspecify.annotations.Nullable Identifier potLiquid, int levels) {
        return liquid.equals(potLiquid) && levels >= liquidLevels;
    }

    public int ticks() {
        return seconds * 20;
    }

    /** Whether these items are exactly the recipe's ingredients, in any order. */
    public boolean matches(List<ItemStack> items) {
        if (items.size() != ingredients.size()) return false;
        List<ItemStack> left = new ArrayList<>(items);
        for (Ingredient ingredient : ingredients) {
            boolean found = false;
            for (int i = 0; i < left.size(); i++) {
                if (ingredient.test(left.get(i))) {
                    left.remove(i);
                    found = true;
                    break;
                }
            }
            if (!found) return false;
        }
        return true;
    }
}
