package com.mowmaster.projectcookbook.Food;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import org.jspecify.annotations.Nullable;

/**
 * A food effect: what it does is its attribute modifiers (added where it's registered, PCMobEffects), code that checks for
 * it (FoodEffectEvents), or a tick every so often while it lasts (interval ticks at level I, each level above halving it,
 * down to every 5 ticks; 1 = every tick).
 */
public class FoodMobEffect extends MobEffect {
    @FunctionalInterface
    public interface Tick {
        void apply(ServerLevel level, LivingEntity entity, int amplifier);
    }

    private final int interval;
    private final @Nullable Tick tick;

    public FoodMobEffect(MobEffectCategory category, int color) {
        this(category, color, 0, null);
    }

    public FoodMobEffect(MobEffectCategory category, int color, int interval, @Nullable Tick tick) {
        super(category, color);
        this.interval = interval;
        this.tick = tick;
    }

    // Checked every tick against the entity's own clock, so an effect that never ends (a masterwork feast) ticks too
    @Override
    public boolean shouldApplyEffectTickThisTick(int remainingDuration, int amplifier) {
        return tick != null;
    }

    @Override
    public boolean applyEffectTick(ServerLevel level, LivingEntity entity, int amplifier) {
        int every = interval <= 1 ? 1 : Math.max(5, interval >> amplifier);
        if (tick != null && entity.tickCount % every == 0) tick.apply(level, entity, amplifier);
        return true;
    }
}
