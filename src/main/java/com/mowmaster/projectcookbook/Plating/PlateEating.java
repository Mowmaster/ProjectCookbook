package com.mowmaster.projectcookbook.Plating;

import com.mowmaster.projectcookbook.Food.Freshness;
import com.mowmaster.projectcookbook.Nutrition.FoodGroup;
import com.mowmaster.projectcookbook.Nutrition.FoodGroups;
import com.mowmaster.projectcookbook.Nutrition.NutritionEvents;
import com.mowmaster.projectcookbook.Nutrition.NutritionRules;
import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Registry.PCDataMaps;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.item.component.UseRemainder;
import net.minecraft.world.item.consume_effects.ConsumeEffect;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.EnumSet;
import java.util.Set;

/**
 * Eating a plated meal, one bite at a time, from a placed plate or a held one.
 * Each bite gives its share of the current food's nutrition and saturation. Finishing a food applies its own effects
 * (quality buffs), counts it toward the diet, gives the fresh bonus and hands back any bowl. Finishing the whole meal
 * applies the comfort effects: plate presentation, garnish, and a bonus for a meal covering several food groups.
 */
public final class PlateEating {
    private PlateEating() {}

    public static final int MAX_BITES = 4;
    /** Extra presentation for each food group in the meal beyond the first, up to this much. */
    public static final int MAX_VARIETY_BONUS = 2;

    public record Nutrition(int nutrition, float saturation, boolean canAlwaysEat) {}

    /** What a bite did. contents is the meal afterwards (null once the meal is finished). */
    public record BiteResult(boolean ate, @Nullable PlateContents contents) {
        static BiteResult notEaten(PlateContents contents) {
            return new BiteResult(false, contents);
        }
    }

    public static Nutrition nutritionOf(Serving serving) {
        ItemStack food = serving.foodStack();
        FoodProperties props = food.get(DataComponents.FOOD);
        int nutrition = props != null ? props.nutrition() : 0;
        float saturation = props != null ? props.saturation() : 0.0F;
        boolean canAlwaysEat = props != null && props.canAlwaysEat();
        if (serving.portion()) {
            DishData dish = food.typeHolder().getData(PCDataMaps.DISHES);
            int portions = dish != null ? dish.portions() : 1;
            nutrition = dish != null && dish.nutrition().isPresent() ? dish.nutrition().get() : Math.max(1, nutrition / portions);
            saturation = dish != null && dish.saturation().isPresent() ? dish.saturation().get() : saturation / portions;
        }
        return new Nutrition(nutrition, saturation, canAlwaysEat);
    }

    /** Bites for one food: about one per two nutrition, 1 to MAX_BITES. */
    public static int totalBites(Serving serving) {
        return Math.clamp((nutritionOf(serving).nutrition() + 1) / 2, 1, MAX_BITES);
    }

    /** Fraction of a food still on the plate, for the renderer. */
    public static float remaining(Serving serving) {
        int bites = totalBites(serving);
        return Math.max(0.0F, (float) (bites - serving.bitesTaken()) / bites);
    }

    /** Whether the player can take a bite right now (server and client agree). */
    public static boolean canEat(Player player, @Nullable PlateContents contents) {
        Serving current = contents != null ? contents.current() : null;
        return current != null && player.canEat(nutritionOf(current).canAlwaysEat());
    }

    public static void tooFull(Player player) {
        player.sendOverlayMessage(Component.translatable("plate." + PCReferences.MODID + ".full"));
    }

    /** Takes one bite of the meal (server). at: where the food is, for sounds and crumbs. */
    public static BiteResult bite(ServerLevel level, ServerPlayer player, PlateContents contents, PlateTier tier, Vec3 at) {
        Serving current = contents.current();
        if (current == null) return new BiteResult(false, null);
        Nutrition total = nutritionOf(current);
        if (!player.canEat(total.canAlwaysEat())) {
            tooFull(player);
            return BiteResult.notEaten(contents);
        }

        int bites = totalBites(current);
        int bite = current.bitesTaken();
        // Spread whole nutrition points over the bites so they add up exactly.
        int biteNutrition = total.nutrition() * (bite + 1) / bites - total.nutrition() * bite / bites;
        player.getFoodData().eat(new FoodProperties(biteNutrition, total.saturation() / bites, total.canAlwaysEat()));

        ItemStack food = current.foodStack();
        biteEffects(level, at, player, food);

        PlateContents after = contents.withCurrentBiteTaken();
        if (bite + 1 >= bites) finishServing(level, player, current, food, total, at);
        if (after.isFinished()) {
            finishMeal(level, player, after, tier, at);
            return new BiteResult(true, null);
        }
        return new BiteResult(true, after);
    }

    private static void finishServing(ServerLevel level, ServerPlayer player, Serving serving, ItemStack food, Nutrition total, Vec3 at) {
        // The food's own effects, quality buffs included
        Consumable consumable = food.get(DataComponents.CONSUMABLE);
        if (consumable != null) {
            for (ConsumeEffect effect : consumable.onConsumeEffects()) {
                effect.apply(level, food, player);
            }
        }
        // What went into it (Food/FoodEffects)
        com.mowmaster.projectcookbook.Food.FoodEffects.eat(player, food);
        NutritionEvents.recordMeal(player, food, total.nutrition());
        Freshness.applyEatingBonus(player, food, level, total.saturation());

        // A whole food served on a plate gives back its container (stew bowls); portions gave theirs at the serving dish.
        if (!serving.portion()) {
            UseRemainder remainder = food.get(DataComponents.USE_REMAINDER);
            if (remainder != null) give(player, remainder.convertInto().create(), level, BlockPos.containing(at.x, at.y, at.z));
        }
    }

    private static void finishMeal(ServerLevel level, ServerPlayer player, PlateContents meal, PlateTier tier, Vec3 at) {
        int presentation = tier.presentation();
        if (meal.garnish().isPresent()) {
            Garnish garnish = meal.garnish().get().typeHolder().getData(PCDataMaps.GARNISHES);
            presentation += garnish != null ? garnish.presentation() : 1;
        }
        presentation += varietyBonus(meal);
        // A garnish with an effect of its own adds it (Food/FoodEffects)
        meal.garnish().ifPresent(garnish -> com.mowmaster.projectcookbook.Food.FoodEffects.eat(player, garnish.create()));
        Presentation.applyComfort(player, presentation);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.PLAYER_BURP, SoundSource.PLAYERS, 0.5F, level.getRandom().nextFloat() * 0.1F + 0.9F);
    }

    /** +1 presentation per food group in the meal beyond the first, up to MAX_VARIETY_BONUS. */
    public static int varietyBonus(PlateContents meal) {
        Set<FoodGroup> groups = EnumSet.noneOf(FoodGroup.class);
        for (Serving serving : meal.servings()) {
            FoodGroups foodGroups = NutritionRules.groupsFor(serving.foodStack());
            if (foodGroups != null) groups.addAll(foodGroups.values().keySet());
        }
        return Math.clamp(groups.size() - 1, 0, MAX_VARIETY_BONUS);
    }

    /** Eats an empty trencher (server); the caller removes it. Returns false if the player is too full. */
    public static boolean eatTrencher(ServerLevel level, Vec3 at, ServerPlayer player, ItemStack trencherItem) {
        FoodProperties props = trencherItem.get(DataComponents.FOOD);
        if (props == null || !player.canEat(false)) {
            tooFull(player);
            return false;
        }
        player.getFoodData().eat(props);
        NutritionEvents.recordMeal(player, trencherItem, props.nutrition());
        biteEffects(level, at, player, trencherItem);
        return true;
    }

    /** Where a held meal is eaten from: just in front of the player's mouth. */
    public static Vec3 mouth(Player player) {
        return player.getEyePosition().add(player.getLookAngle().scale(0.4)).subtract(0, 0.15, 0);
    }

    public static void biteEffects(ServerLevel level, Vec3 at, Player player, ItemStack food) {
        level.playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_EAT.value(), SoundSource.PLAYERS, 0.8F, level.getRandom().nextFloat() * 0.2F + 0.9F);
        level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, ItemStackTemplate.fromNonEmptyStack(food, 1)),
                at.x, at.y, at.z, 6, 0.12, 0.05, 0.12, 0.05);
        level.gameEvent(player, GameEvent.EAT, BlockPos.containing(at.x, at.y, at.z));
    }

    static void give(Player player, ItemStack stack, Level level, BlockPos pos) {
        if (stack.isEmpty()) return;
        if (!player.getInventory().add(stack)) {
            Block.popResource(level, pos, stack);
        }
    }
}
