package com.mowmaster.projectcookbook.Brewing;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;

/**
 * Tipsy, levels 1 to 9 (amplifier 0 to 8), from drinking more alcohol than you can handle (Tipsy):
 * <ol>
 * <li>a slight blur; 2: more blur (Client/TipsyClient)</li>
 * <li value="3">the controls are back to front</li>
 * <li>the world slowly turns; 5: faster</li>
 * <li value="6">nausea; 7: and blindness; 8: and night vision (here on, milk won't cure it)</li>
 * <li value="9">and withering</li>
 * </ol>
 * Each level lasts its own while; when it runs out it only drops a level (Tipsy).
 */
public class TipsyEffect extends MobEffect {
    public TipsyEffect() {
        super(MobEffectCategory.HARMFUL, 0xC98A3C);
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return amplifier >= Tipsy.NAUSEA_FROM && duration % 20 == 0;
    }

    @Override
    public boolean applyEffectTick(ServerLevel level, LivingEntity entity, int amplifier) {
        if (amplifier >= Tipsy.NAUSEA_FROM) entity.addEffect(new MobEffectInstance(MobEffects.NAUSEA, 100, 0, false, false));
        if (amplifier >= Tipsy.NAUSEA_FROM + 1) entity.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60, 0, false, false));
        if (amplifier >= Tipsy.NAUSEA_FROM + 2) entity.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 300, 0, false, false));
        if (amplifier >= Tipsy.NAUSEA_FROM + 3) entity.addEffect(new MobEffectInstance(MobEffects.WITHER, 60, 0, false, false));
        return true;
    }
}
