package com.mowmaster.projectcookbook.Brewing;

import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Registry.PCAttachments;
import com.mowmaster.projectcookbook.Registry.PCMobEffects;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Getting tipsy (TipsyEffect). The alcohol in what a player drinks (its volume times its strength) first goes into
 * what they can handle: 50 mL for every 10 experience levels (up to 500 mL at level 100), which they sober up from
 * slowly. Past that, every ML_PER_LEVEL mL is a level of tipsy more (up to 9), each lasting LEVEL_TICKS; when one runs
 * out it drops a level rather than ending. From level 6 on, milk doesn't cure it.
 */
@EventBusSubscriber(modid = PCReferences.MODID)
public final class Tipsy {
    private Tipsy() {}

    /** Pure alcohol (mL) a player handles for each 10 experience levels, and the most (at level 100). */
    public static final float TOLERANCE_PER_10_LEVELS = 50.0F;
    public static final int TOLERANCE_LEVELS = 100;
    /** Pure alcohol (mL) past what they handle for each level of tipsy. */
    public static final float ML_PER_LEVEL = 15.0F;
    /** How long each level lasts. */
    public static final int LEVEL_TICKS = 20 * 90;
    /** Sobering up: alcohol a player stops feeling each second. */
    public static final float SOBER_PER_SECOND = 0.05F;
    public static final int MAX_LEVEL = 9;
    /** Amplifier from which it brings nausea and the rest, and milk won't cure it (level 6). */
    public static final int NAUSEA_FROM = 5;

    /** What a player can drink before getting tipsy (pure alcohol, mL). */
    public static float tolerance(Player player) {
        return Math.min(player.experienceLevel, TOLERANCE_LEVELS) / 10 * TOLERANCE_PER_10_LEVELS;
    }

    /** Someone drank this much (mL) of a drink. */
    public static void drink(LivingEntity entity, Drink drink, int amount) {
        if (!(entity instanceof Player player) || player.getAbilities().instabuild) return;
        float alcohol = amount * Ageing.of(drink, Ageing.today(player.level())).abv() / 100.0F;
        AlcoholData data = player.getData(PCAttachments.ALCOHOL);
        float tolerance = tolerance(player);
        data.absorbed += alcohol;
        if (data.absorbed <= tolerance) return;
        data.excess += data.absorbed - tolerance;
        data.absorbed = tolerance;
        int levels = (int) (data.excess / ML_PER_LEVEL);
        if (levels <= 0) return;
        data.excess -= levels * ML_PER_LEVEL;
        MobEffectInstance current = player.getEffect(PCMobEffects.TIPSY);
        int level = Math.min(MAX_LEVEL, (current != null ? current.getAmplifier() + 1 : 0) + levels);
        set(player, level);
    }

    /** Makes it this level (1 to 9) for a fresh LEVEL_TICKS, or ends it (0). */
    private static void set(LivingEntity entity, int level) {
        ourRemoval = true;
        entity.removeEffect(PCMobEffects.TIPSY);
        ourRemoval = false;
        if (level > 0) entity.addEffect(new MobEffectInstance(PCMobEffects.TIPSY, LEVEL_TICKS, level - 1));
    }

    /** Whether we're removing it ourselves (to change its level), which milk's guard lets through. */
    private static boolean ourRemoval;

    /** Levels to drop to, next tick (an effect can't be added while effects are being ticked). */
    private static final Map<LivingEntity, Integer> STEP_DOWN = new WeakHashMap<>();

    /** A level ran out: drop to the one below (if any). */
    @SubscribeEvent
    public static void onExpired(MobEffectEvent.Expired event) {
        MobEffectInstance effect = event.getEffectInstance();
        if (effect == null || !effect.is(PCMobEffects.TIPSY) || event.getEntity().level().isClientSide()) return;
        if (effect.getAmplifier() > 0) STEP_DOWN.put(event.getEntity(), effect.getAmplifier());
    }

    /** From level 6 on, milk (or anything else clearing effects) can't cure it. */
    @SubscribeEvent
    public static void onRemove(MobEffectEvent.Remove event) {
        if (ourRemoval || !event.getEffect().is(PCMobEffects.TIPSY)) return;
        MobEffectInstance effect = event.getEffectInstance();
        if (effect != null && effect.getAmplifier() >= NAUSEA_FROM) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof LivingEntity entity) || entity.level().isClientSide()) return;
        Integer step = STEP_DOWN.remove(entity);
        if (step != null) set(entity, step);
        // Sobering up
        if (entity instanceof Player player && player.tickCount % 20 == 0) {
            AlcoholData data = player.getExistingDataOrNull(PCAttachments.ALCOHOL);
            if (data != null && (data.absorbed > 0 || data.excess > 0)) {
                data.absorbed = Math.max(0.0F, data.absorbed - SOBER_PER_SECOND);
                if (player.getEffect(PCMobEffects.TIPSY) == null) data.excess = Math.max(0.0F, data.excess - SOBER_PER_SECOND);
            }
        }
    }

    /** The alcohol a player has had (PCAttachments.ALCOHOL): within what they handle, and past it towards another level. */
    public static final class AlcoholData {
        public static final com.mojang.serialization.Codec<AlcoholData> CODEC = com.mojang.serialization.codecs.RecordCodecBuilder.create(instance -> instance.group(
                com.mojang.serialization.Codec.FLOAT.optionalFieldOf("absorbed", 0.0F).forGetter(d -> d.absorbed),
                com.mojang.serialization.Codec.FLOAT.optionalFieldOf("excess", 0.0F).forGetter(d -> d.excess)
        ).apply(instance, AlcoholData::new));

        float absorbed;
        float excess;

        public AlcoholData() {
        }

        private AlcoholData(float absorbed, float excess) {
            this.absorbed = absorbed;
            this.excess = excess;
        }
    }
}
