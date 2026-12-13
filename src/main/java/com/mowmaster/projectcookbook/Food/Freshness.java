package com.mowmaster.projectcookbook.Food;

import com.mowmaster.projectcookbook.Registry.PCDataComponents;
import com.mowmaster.projectcookbook.Registry.PCDataMaps;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/**
 * Warm meals and chilled treats. Foods in projectcookbook:serving_temperatures get a FreshState component when
 * cooked (hot) or chilled on ice (cold). While it lasts, eating them gives an extra quality star for the food's buffs
 * and bonus saturation; afterwards they're ordinary food again.
 */
public final class Freshness {
    private Freshness() {}

    /** Expiry times are rounded up to this many ticks, so food warmed or chilled together still stacks. */
    public static final long ROUNDING = 400L;
    /** Extra saturation, as a share of the food's own, for eating it fresh. */
    public static final float BONUS_SATURATION = 0.5F;
    /** Extra quality stars for the food's own buffs when eaten fresh. */
    public static final int QUALITY_BONUS = 1;

    public static @Nullable ServingTemperature servingTemperature(ItemStack stack) {
        return stack.isEmpty() ? null : stack.typeHolder().getData(PCDataMaps.SERVING_TEMPERATURES);
    }

    public static @Nullable FreshState get(ItemStack stack) {
        return stack.get(PCDataComponents.FRESH.get());
    }

    public static boolean isFresh(ItemStack stack, Level level) {
        FreshState state = get(stack);
        return state != null && state.isActive(level.getGameTime());
    }

    private static long expiry(Level level, int seconds) {
        long end = level.getGameTime() + seconds * 20L;
        return (end + ROUNDING - 1) / ROUNDING * ROUNDING;
    }

    /** Just cooked: hot foods are marked fresh, timer not started yet (see FreshState.PENDING). */
    public static ItemStack markCooked(ItemStack result) {
        ServingTemperature serving = servingTemperature(result);
        if (serving != null && serving.temperature() == Temperature.HOT) {
            result.set(PCDataComponents.FRESH.get(), new FreshState(Temperature.HOT, FreshState.PENDING));
        }
        return result;
    }

    /**
     * Starts the timer of freshly cooked food (it left the furnace) and clears warmth or chill that has worn off,
     * so the food stacks with plain food again. Returns true if the stack changed.
     */
    public static boolean update(ItemStack stack, Level level) {
        FreshState state = get(stack);
        if (state == null) return false;
        if (state.isPending()) {
            ServingTemperature serving = servingTemperature(stack);
            int seconds = serving != null ? serving.seconds() : 120;
            stack.set(PCDataComponents.FRESH.get(), new FreshState(state.temperature(), expiry(level, seconds)));
            return true;
        }
        if (!state.isActive(level.getGameTime())) {
            stack.remove(PCDataComponents.FRESH.get());
            return true;
        }
        return false;
    }

    /** Warm food as warm as it gets (a warmer box): the food's full warm time from now. Returns false if it isn't a warm food. */
    public static boolean warmToMax(ItemStack stack, Level level) {
        if (!isWarmFood(stack)) return false;
        ServingTemperature serving = servingTemperature(stack);
        stack.set(PCDataComponents.FRESH.get(), new FreshState(Temperature.HOT, expiry(level, serving.seconds())));
        return true;
    }

    /**
     * Whether a warmer box takes this food: it's best served warm, and was cooked at one of our stations (Food/Prepared;
     * food from a vanilla furnace, smoker or campfire never comes out warm).
     */
    public static boolean isWarmFood(ItemStack stack) {
        if (!Prepared.is(stack)) return false;
        ServingTemperature serving = servingTemperature(stack);
        return serving != null && serving.temperature() == Temperature.HOT;
    }

    /**
     * Food out of cookware that had started to cool: keeps only part of its warm time (fraction 0 to 1); none at all
     * from cold cookware.
     */
    public static void scaleWarmth(ItemStack stack, Level level, float fraction) {
        FreshState state = get(stack);
        if (state == null || state.temperature() != Temperature.HOT || fraction >= 1.0F) return;
        if (fraction <= 0.0F) {
            stack.remove(PCDataComponents.FRESH.get());
            return;
        }
        long now = level.getGameTime();
        long left = Math.max(0, state.expiresAt() - now);
        long end = now + (long) (left * fraction);
        stack.set(PCDataComponents.FRESH.get(), new FreshState(Temperature.HOT, (end + ROUNDING - 1) / ROUNDING * ROUNDING));
    }

    /** Chills a cold treat. Returns false if the item isn't one. */
    public static boolean chill(ItemStack stack, Level level) {
        ServingTemperature serving = servingTemperature(stack);
        if (serving == null || serving.temperature() != Temperature.COLD) return false;
        stack.set(PCDataComponents.FRESH.get(), new FreshState(Temperature.COLD, expiry(level, serving.seconds())));
        return true;
    }

    public static int qualityBonus(ItemStack stack, Level level) {
        return isFresh(stack, level) ? QUALITY_BONUS : 0;
    }

    /** The fresh bonus for eating the food: extra saturation on top of what it gave. */
    public static void applyEatingBonus(Player player, ItemStack eaten, Level level, float saturation) {
        if (!isFresh(eaten, level) || saturation <= 0) return;
        FoodData food = player.getFoodData();
        food.setSaturation(Math.min(food.getSaturationLevel() + saturation * BONUS_SATURATION, food.getFoodLevel()));
    }

    /** Seconds of warmth or chill left, or -1 for food still in the furnace. */
    public static long secondsLeft(FreshState state, long gameTime) {
        return state.isPending() ? -1 : Math.max(0, (state.expiresAt() - gameTime) / 20);
    }

    /** Client: a wisp of steam, or a few frost sparkles, at a point. */
    public static void spawnParticles(Level level, FreshState state, double x, double y, double z, RandomSource random) {
        if (state.temperature() == Temperature.HOT) {
            level.addParticle(ParticleTypes.WHITE_SMOKE, x + (random.nextDouble() - 0.5) * 0.2, y, z + (random.nextDouble() - 0.5) * 0.2, 0.0, 0.03, 0.0);
        } else {
            level.addParticle(ParticleTypes.SNOWFLAKE, x + (random.nextDouble() - 0.5) * 0.3, y + 0.05, z + (random.nextDouble() - 0.5) * 0.3, 0.0, 0.01, 0.0);
        }
    }
}
