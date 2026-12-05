package com.mowmaster.projectcookbook.Brewing;

import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Registry.PCMobEffects;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

/** Lifesteal from aged drinks: an attacker with it heals for part of the damage it deals. */
@EventBusSubscriber(modid = PCReferences.MODID)
public final class BrewingEvents {
    private BrewingEvents() {}

    @SubscribeEvent
    public static void onDamage(LivingDamageEvent.Post event) {
        if (!(event.getSource().getEntity() instanceof LivingEntity attacker) || attacker.level().isClientSide()) return;
        MobEffectInstance lifesteal = attacker.getEffect(PCMobEffects.LIFESTEAL);
        if (lifesteal == null || event.getInflictedDamage() <= 0) return;
        attacker.heal(event.getInflictedDamage() * LifestealEffect.PER_LEVEL * (lifesteal.getAmplifier() + 1));
    }
}
