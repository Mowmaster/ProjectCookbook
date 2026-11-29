package com.mowmaster.projectcookbook.Plating;

import com.mowmaster.projectcookbook.Food.Freshness;
import com.mowmaster.projectcookbook.Nutrition.NutritionEvents;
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

/**
 * Eating off a plate, a bite per click. Each bite gives its share of the food's nutrition and saturation; the last
 * bite applies the food's own effects (quality buffs), counts the meal toward the diet, applies the plate's comfort
 * effects and hands back any container (bowl).
 */
public final class PlateEating {
    private PlateEating() {}

    public static final int MAX_BITES = 4;

    /** Total nutrition and saturation of what's on the plate. */
    public record Nutrition(int nutrition, float saturation, boolean canAlwaysEat) {}

    public static Nutrition nutritionOf(PlateContents contents) {
        ItemStack food = contents.foodStack();
        FoodProperties props = food.get(DataComponents.FOOD);
        int nutrition = props != null ? props.nutrition() : 0;
        float saturation = props != null ? props.saturation() : 0.0F;
        boolean canAlwaysEat = props != null && props.canAlwaysEat();
        if (contents.portion()) {
            DishData dish = food.typeHolder().getData(PCDataMaps.DISHES);
            int portions = dish != null ? dish.portions() : 1;
            nutrition = dish != null && dish.nutrition().isPresent() ? dish.nutrition().get() : Math.max(1, nutrition / portions);
            saturation = dish != null && dish.saturation().isPresent() ? dish.saturation().get() : saturation / portions;
        }
        return new Nutrition(nutrition, saturation, canAlwaysEat);
    }

    /** Bites for a meal: about one per two nutrition, 1 to MAX_BITES. */
    public static int totalBites(PlateContents contents) {
        return Math.clamp((nutritionOf(contents).nutrition() + 1) / 2, 1, MAX_BITES);
    }

    /** Fraction of the food still on the plate, for the renderer. */
    public static float remaining(PlateContents contents) {
        int bites = totalBites(contents);
        return (float) (bites - contents.bitesTaken()) / bites;
    }

    /** Takes one bite (server). Returns false if the player is too full to eat. */
    public static boolean takeBite(ServerLevel level, BlockPos pos, ServerPlayer player, PlateBlockEntity plate, PlateContents contents) {
        Nutrition total = nutritionOf(contents);
        if (!player.canEat(total.canAlwaysEat())) {
            player.sendOverlayMessage(Component.translatable("plate." + PCReferences.MODID + ".full"));
            return false;
        }

        int bites = totalBites(contents);
        int bite = contents.bitesTaken();
        // Spread whole nutrition points over the bites so they add up exactly.
        int biteNutrition = total.nutrition() * (bite + 1) / bites - total.nutrition() * bite / bites;
        player.getFoodData().eat(new FoodProperties(biteNutrition, total.saturation() / bites, total.canAlwaysEat()));

        ItemStack food = contents.foodStack();
        biteEffects(level, pos, player, food);

        if (bite + 1 >= bites) {
            finishMeal(level, player, plate, contents, food, total);
        } else {
            plate.setContents(contents.withBiteTaken());
        }
        return true;
    }

    private static void finishMeal(ServerLevel level, ServerPlayer player, PlateBlockEntity plate, PlateContents contents, ItemStack food, Nutrition total) {
        // The food's own effects, quality buffs included
        Consumable consumable = food.get(DataComponents.CONSUMABLE);
        if (consumable != null) {
            for (ConsumeEffect effect : consumable.onConsumeEffects()) {
                effect.apply(level, food, player);
            }
        }

        NutritionEvents.recordMeal(player, food, total.nutrition());
        Freshness.applyEatingBonus(player, food, level, total.saturation());

        int presentation = plate.tier().presentation();
        if (contents.garnish().isPresent()) {
            Garnish garnish = contents.garnish().get().typeHolder().getData(PCDataMaps.GARNISHES);
            presentation += garnish != null ? garnish.presentation() : 1;
        }
        Presentation.applyComfort(player, presentation);

        // A whole food served on a plate gives back its container (stew bowls); portions already gave theirs at the serving dish.
        if (!contents.portion()) {
            UseRemainder remainder = food.get(DataComponents.USE_REMAINDER);
            if (remainder != null) give(player, remainder.convertInto().create(), level, plate.getBlockPos());
        }

        level.playSound(null, plate.getBlockPos(), SoundEvents.PLAYER_BURP, SoundSource.PLAYERS, 0.5F, level.getRandom().nextFloat() * 0.1F + 0.9F);
        plate.setContents(null);
    }

    /** Eats an empty trencher (server). Returns false if the player is too full. */
    public static boolean eatTrencher(ServerLevel level, BlockPos pos, ServerPlayer player, ItemStack trencherItem) {
        FoodProperties props = trencherItem.get(DataComponents.FOOD);
        if (props == null || !player.canEat(false)) {
            player.sendOverlayMessage(Component.translatable("plate." + PCReferences.MODID + ".full"));
            return false;
        }
        player.getFoodData().eat(props);
        NutritionEvents.recordMeal(player, trencherItem, props.nutrition());
        biteEffects(level, pos, player, trencherItem);
        level.removeBlock(pos, false);
        return true;
    }

    private static void biteEffects(ServerLevel level, BlockPos pos, Player player, ItemStack food) {
        level.playSound(null, pos, SoundEvents.GENERIC_EAT.value(), SoundSource.PLAYERS, 0.8F, level.getRandom().nextFloat() * 0.2F + 0.9F);
        level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, ItemStackTemplate.fromNonEmptyStack(food, 1)),
                pos.getX() + 0.5, pos.getY() + 0.15, pos.getZ() + 0.5, 6, 0.12, 0.05, 0.12, 0.05);
        level.gameEvent(player, GameEvent.EAT, pos);
    }

    static void give(Player player, ItemStack stack, Level level, BlockPos pos) {
        if (stack.isEmpty()) return;
        if (!player.getInventory().add(stack)) {
            Block.popResource(level, pos, stack);
        }
    }
}
