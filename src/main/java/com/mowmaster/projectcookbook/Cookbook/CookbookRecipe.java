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
 * filed under, where it's cooked, its steps (each an ingredient and how many of it; key ingredients must go in for the
 * dish to come out, the rest are optional), how many servings it gives, what unlocks it (nothing: every cook knows it;
 * or a group a cookbook of regional dishes or a single recipe page adds, later), and for a pot its cook time and the
 * liquid it cooks in (in units: a bucket is 16, a bottle 4), and for one made by hand how much work it takes (cuts on a
 * cutting board, stirs in a mixing bowl).
 *
 * In a pot more of something than the recipe asks still makes the dish (Cooktop): more liquid makes more servings,
 * each weaker; more of an ingredient makes each serving stronger in it (DishStrength).
 */
public record CookbookRecipe(CookbookCategory category, Station station, List<Step> steps, int servings, Optional<String> unlock,
                             int seconds, Optional<Liquid> liquid, int work) {
    /** A liquid a pot recipe cooks in, and how many units of it (Cooktop.BUCKET_UNITS a bucket). */
    public record Liquid(Identifier id, int units) {
        public static final Codec<Liquid> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Identifier.CODEC.fieldOf("id").forGetter(Liquid::id),
                Codec.intRange(1, 1024).fieldOf("units").forGetter(Liquid::units)
        ).apply(instance, Liquid::new));

        public Component name() {
            return Component.translatable(id.toLanguageKey("liquid"));
        }
    }

    /** Where a recipe is cooked. */
    public enum Station implements StringRepresentable {
        SKILLET, POT, STOCK_POT, OVEN, CUTTING_BOARD, CURING_RACK, SMOKER, MIXING_BOWL, HOOK;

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

        /** For a step taking any of several items (a tag): each in turn, a second apiece (tick: game time). */
        public ItemStack icon(long tick) {
            List<Holder<Item>> items = ingredient.items().toList();
            if (items.size() <= 1) return icon();
            return new ItemStack(items.get((int) ((tick / 20) % items.size())), Math.min(64, count));
        }

        /** Whether it takes any of several items (a tag, or a list). */
        public boolean substitutes() {
            return ingredient.items().limit(2).count() > 1;
        }
    }

    public static final Codec<CookbookRecipe> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            CookbookCategory.CODEC.fieldOf("category").forGetter(CookbookRecipe::category),
            Station.CODEC.fieldOf("station").forGetter(CookbookRecipe::station),
            Step.CODEC.listOf().fieldOf("steps").forGetter(CookbookRecipe::steps),
            Codec.intRange(1, 64).optionalFieldOf("servings", 1).forGetter(CookbookRecipe::servings),
            Codec.STRING.optionalFieldOf("unlock").forGetter(CookbookRecipe::unlock),
            Codec.intRange(1, 3600).optionalFieldOf("seconds", 30).forGetter(CookbookRecipe::seconds),
            Liquid.CODEC.optionalFieldOf("liquid").forGetter(CookbookRecipe::liquid),
            Codec.intRange(1, 64).optionalFieldOf("work", 3).forGetter(CookbookRecipe::work)
    ).apply(instance, CookbookRecipe::new));

    public CookbookRecipe(CookbookCategory category, Station station, List<Step> steps, int servings) {
        this(category, station, steps, servings, Optional.empty(), 30, Optional.empty(), 3);
    }

    /**
     * A prepared recipe, made by hand: cuts on a cutting board or stirs in a mixing bowl (work), unlocked by a group
     * (null: every cook knows it), and the liquid it takes (null: none).
     */
    public static CookbookRecipe prepared(CookbookCategory category, Station station, List<Step> steps, int servings, int work,
                                          @Nullable String unlock, @Nullable Liquid liquid) {
        return new CookbookRecipe(category, station, steps, servings, Optional.ofNullable(unlock), 30, Optional.ofNullable(liquid), work);
    }

    /** A pot recipe: its cook time, and the liquid it cooks in (null: none). */
    public static CookbookRecipe pot(CookbookCategory category, List<Step> steps, int servings, int seconds, @Nullable Liquid liquid) {
        return new CookbookRecipe(category, Station.POT, steps, servings, Optional.empty(), seconds, Optional.ofNullable(liquid), 3);
    }

    public int ticks() {
        return seconds * 20;
    }

    /** Whether it's cooked in a pot (a stock pot too). */
    public boolean inPot() {
        return station == Station.POT || station == Station.STOCK_POT;
    }

    /** Whether an item could go into it: it matches one of its steps. */
    public boolean uses(ItemStack stack) {
        for (Step step : steps) if (step.ingredient().test(stack)) return true;
        return false;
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

    /** Whether this player knows it (CookbookKnowledge). */
    public boolean knownBy(net.minecraft.world.entity.player.Player player, Identifier dish) {
        return CookbookKnowledge.knows(player, dish, this);
    }

    /** The dishes with recipes under a bookmark that this player knows, by name (null player: only those every cook knows). */
    public static List<Item> dishes(CookbookCategory category, net.minecraft.world.entity.player.@Nullable Player player) {
        return dishes(recipe -> recipe.category() == category, player);
    }

    /** Every dish with a recipe this player knows, by name (the All Recipes bookmark). */
    public static List<Item> allDishes(net.minecraft.world.entity.player.@Nullable Player player) {
        return dishes(recipe -> true, player);
    }

    private static List<Item> dishes(java.util.function.Predicate<CookbookRecipe> filter, net.minecraft.world.entity.player.@Nullable Player player) {
        List<Item> dishes = new ArrayList<>();
        for (Map.Entry<net.minecraft.resources.ResourceKey<Item>, CookbookRecipe> entry : BuiltInRegistries.ITEM.getDataMap(PCDataMaps.COOKBOOK).entrySet()) {
            CookbookRecipe recipe = entry.getValue();
            boolean known = player != null ? recipe.knownBy(player, entry.getKey().identifier()) : recipe.known();
            if (filter.test(recipe) && known) dishes.add(BuiltInRegistries.ITEM.getValueOrThrow(entry.getKey()));
        }
        dishes.sort(Comparator.comparing(item -> new ItemStack(item).getHoverName().getString()));
        return dishes;
    }
}
