package com.mowmaster.projectcookbook.Food;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.mowmaster.projectcookbook.Quality.QualityHelper;
import com.mowmaster.projectcookbook.Quality.QualityTier;
import com.mowmaster.projectcookbook.Registry.PCConsumeEffects;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.consume_effects.ConsumeEffect;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Consume effect for quality foods. The eaten stack's quality scales:
 * the effects' duration, amplifier (Masterwork only) and chance, and bonus saturation on top of the food's own.
 *
 * @param effects         base effects, as eaten at Common 1 star (Poor gives half the duration and chance)
 * @param probability     base chance of the effects, as at Common 1 star
 * @param bonusSaturation whether higher qualities add saturation
 */
public record QualityScaledEffects(List<MobEffectInstance> effects, float probability, boolean bonusSaturation) implements ConsumeEffect {
    public static final MapCodec<QualityScaledEffects> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            MobEffectInstance.CODEC.listOf().optionalFieldOf("effects", List.of()).forGetter(QualityScaledEffects::effects),
            Codec.floatRange(0.0F, 1.0F).optionalFieldOf("probability", 1.0F).forGetter(QualityScaledEffects::probability),
            Codec.BOOL.optionalFieldOf("bonus_saturation", true).forGetter(QualityScaledEffects::bonusSaturation)
    ).apply(instance, QualityScaledEffects::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, QualityScaledEffects> STREAM_CODEC = StreamCodec.composite(
            MobEffectInstance.STREAM_CODEC.apply(ByteBufCodecs.list()), QualityScaledEffects::effects,
            ByteBufCodecs.FLOAT, QualityScaledEffects::probability,
            ByteBufCodecs.BOOL, QualityScaledEffects::bonusSaturation,
            QualityScaledEffects::new);

    /** Bonus saturation only, no effects. */
    public static QualityScaledEffects saturationOnly() {
        return new QualityScaledEffects(List.of(), 1.0F, true);
    }

    public static QualityScaledEffects of(MobEffectInstance effect, float probability) {
        return new QualityScaledEffects(List.of(effect), probability, true);
    }

    @Override
    public Type<QualityScaledEffects> getType() {
        return PCConsumeEffects.QUALITY_SCALED_EFFECTS.get();
    }

    @Override
    public boolean apply(Level level, ItemStack stack, LivingEntity entity) {
        if (level.isClientSide()) return false;
        // A warm meal or chilled treat eaten fresh counts as one star better.
        int qualityLevel = QualityHelper.getLevel(stack) + Freshness.qualityBonus(stack, level);
        boolean applied = false;

        if (!effects.isEmpty() && level.getRandom().nextFloat() < Math.min(1.0F, probability * QualityTier.chanceMultiplier(qualityLevel))) {
            for (MobEffectInstance effect : effects) {
                int duration = effect.isInfiniteDuration() ? effect.getDuration() : Math.max(1, Math.round(effect.getDuration() * QualityTier.durationMultiplier(qualityLevel)));
                int amplifier = Math.min(effect.getAmplifier() + QualityTier.amplifierBonus(qualityLevel), MobEffectInstance.MAX_AMPLIFIER);
                applied |= entity.addEffect(new MobEffectInstance(effect.getEffect(), duration, amplifier, effect.isAmbient(), effect.isVisible(), effect.showIcon()));
            }
        }

        float extraSaturation = QualityTier.bonusSaturation(qualityLevel);
        if (bonusSaturation && extraSaturation > 0.0F && entity instanceof Player player) {
            FoodProperties food = stack.get(DataComponents.FOOD);
            if (food != null) {
                FoodData foodData = player.getFoodData();
                // Saturation can't go above the food level, the same limit vanilla uses.
                float saturation = Math.min(foodData.getSaturationLevel() + food.saturation() * extraSaturation, foodData.getFoodLevel());
                foodData.setSaturation(saturation);
                applied = true;
            }
        }
        return applied;
    }
}
