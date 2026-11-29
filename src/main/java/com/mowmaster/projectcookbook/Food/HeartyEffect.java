package com.mowmaster.projectcookbook.Food;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/**
 * Hearty: extra natural regeneration while well fed (food bar at 18 or more). Heals half a heart every
 * 5s at level I, 3.5s at II, 2.5s at III, on top of vanilla regeneration and without costing hunger.
 */
public class HeartyEffect extends MobEffect {
    public HeartyEffect() {
        super(MobEffectCategory.BENEFICIAL, 0xD9534F);
    }

    public static int interval(int amplifier) {
        return amplifier >= 2 ? 50 : amplifier == 1 ? 70 : 100;
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return duration % interval(amplifier) == 0;
    }

    @Override
    public boolean applyEffectTick(ServerLevel level, LivingEntity entity, int amplifier) {
        if (entity instanceof Player player && player.getFoodData().getFoodLevel() >= 18 && player.isHurt()) {
            player.heal(1.0F);
        }
        return true;
    }
}
