package com.mowmaster.projectcookbook.Cookbook;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Registry.PCDataMaps;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Data map value (projectcookbook:cookbook), keyed by the dish it makes: a recipe in the cookbook. Which bookmark it's
 * filed under, where it's cooked, its steps (each an ingredient and how many units; key ingredients must go in for the
 * dish to come out, the rest are optional), how many servings it gives, and what unlocks it: nothing (every cook knows
 * it), or a group a cookbook of regional dishes or a single recipe page adds (CookbookUnlocks, later).
 */
public record CookbookRecipe(CookbookCategory category, Station station, List<Step> steps, int servings, Optional<String> unlock) {
    /** Where a recipe is cooked. */
    public enum Station implements StringRepresentable {
        SKILLET, POT, STOCK_POT, OVEN, CUTTING_BOARD, CURING_RACK, SMOKER;

        public static final Codec<Station> CODEC = StringRepresentable.fromEnum(Station::values);

        @Override
        public String getSerializedName() {
            return name().toLowerCase();
        }

        public Component displayName() {
            return Component.translatable("cookbook." + PCReferences.MODID + ".station." + getSerializedName());
        }
    }

    /** One step: an ingredient, how many units of it, and whether the dish needs it. */
    public record Step(Ingredient ingredient, int count, boolean key) {
        public static final Codec<Step> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Ingredient.CODEC.fieldOf("ingredient").forGetter(Step::ingredient),
                Codec.intRange(1, 4096).optionalFieldOf("count", 1).forGetter(Step::count),
                Codec.BOOL.optionalFieldOf("key", true).forGetter(Step::key)
        ).apply(instance, Step::new));

        public static Step of(Item item, int count) {
            return new Step(Ingredient.of(item), count, true);
        }

        public static Step optional(Item item, int count) {
            return new Step(Ingredient.of(item), count, false);
        }

        /** What to show for it: its first item, as many as it takes (capped at a stack). */
        public ItemStack icon() {
            return ingredient.items().findFirst().map(item -> new ItemStack(item, Math.min(64, count))).orElse(ItemStack.EMPTY);
        }
    }

    public static final Codec<CookbookRecipe> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            CookbookCategory.CODEC.fieldOf("category").forGetter(CookbookRecipe::category),
            Station.CODEC.fieldOf("station").forGetter(CookbookRecipe::station),
            Step.CODEC.listOf().fieldOf("steps").forGetter(CookbookRecipe::steps),
            Codec.intRange(1, 64).optionalFieldOf("servings", 1).forGetter(CookbookRecipe::servings),
            Codec.STRING.optionalFieldOf("unlock").forGetter(CookbookRecipe::unlock)
    ).apply(instance, CookbookRecipe::new));

    public CookbookRecipe(CookbookCategory category, Station station, List<Step> steps, int servings) {
        this(category, station, steps, servings, Optional.empty());
    }

    public static @Nullable CookbookRecipe of(Holder<Item> dish) {
        return dish.getData(PCDataMaps.COOKBOOK);
    }

    public static @Nullable CookbookRecipe of(Item dish) {
        return of(dish.builtInRegistryHolder());
    }

    /** The recipe for an item by its id, or null. */
    public static @Nullable CookbookRecipe of(Identifier dish) {
        return BuiltInRegistries.ITEM.get(dish).map(CookbookRecipe::of).orElse(null);
    }

    /** Every cook knows it without unlocking it. */
    public boolean known() {
        return unlock.isEmpty();
    }

    /** The dishes with recipes under a bookmark that a cook knows, by name. */
    public static List<Item> dishes(CookbookCategory category) {
        return dishes(recipe -> recipe.category() == category);
    }

    /** Every dish with a recipe a cook knows, by name (the All Recipes bookmark). */
    public static List<Item> allDishes() {
        return dishes(recipe -> true);
    }

    private static List<Item> dishes(java.util.function.Predicate<CookbookRecipe> filter) {
        List<Item> dishes = new ArrayList<>();
        for (Map.Entry<net.minecraft.resources.ResourceKey<Item>, CookbookRecipe> entry : BuiltInRegistries.ITEM.getDataMap(PCDataMaps.COOKBOOK).entrySet()) {
            if (filter.test(entry.getValue()) && entry.getValue().known()) dishes.add(BuiltInRegistries.ITEM.getValueOrThrow(entry.getKey()));
        }
        dishes.sort(Comparator.comparing(item -> new ItemStack(item).getHoverName().getString()));
        return dishes;
    }
}
