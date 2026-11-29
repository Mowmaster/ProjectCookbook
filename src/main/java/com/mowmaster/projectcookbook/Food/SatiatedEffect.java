package com.mowmaster.projectcookbook.Food;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Satiated: hunger drains more slowly. Every tick it takes back part of the exhaustion gained since the last tick
 * (25% at level I, 35% at II, 45% at III). FoodData.exhaustionLevel is made public by the access transformer.
 */
public class SatiatedEffect extends MobEffect {
    private static final Map<Player, Float> LAST_EXHAUSTION = new WeakHashMap<>();

    public SatiatedEffect() {
        super(MobEffectCategory.BENEFICIAL, 0xE0A458);
    }

    public static float reduction(int amplifier) {
        return Math.min(0.25F + 0.10F * amplifier, 0.75F);
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return true;
    }

    @Override
    public void onEffectStarted(LivingEntity entity, int amplifier) {
        if (entity instanceof Player player) LAST_EXHAUSTION.remove(player);
    }

    @Override
    public boolean applyEffectTick(ServerLevel level, LivingEntity entity, int amplifier) {
        if (entity instanceof Player player) {
            FoodData food = player.getFoodData();
            float now = food.exhaustionLevel;
            Float last = LAST_EXHAUSTION.get(player);
            // Exhaustion drops when it spends 4 points on hunger; only increases are reduced.
            if (last != null && now > last) {
                now = last + (now - last) * (1.0F - reduction(amplifier));
                food.exhaustionLevel = now;
            }
            LAST_EXHAUSTION.put(player, now);
        }
        return true;
    }
}
