package com.mowmaster.projectcookbook.Fermenting;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Surströmming: cod brined until it's sour and pungent (FishBatch). Filling, but the smell when it's eaten turns the
 * stomachs of everyone else nearby (nausea), though not the one who loves it.
 */
public class SurstrommingItem extends Item {
    public static final double SMELL_RANGE = 6.0;
    public static final int NAUSEA_TICKS = 160;

    public SurstrommingItem(Properties properties) {
        super(properties);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity eater) {
        if (!level.isClientSide()) {
            for (Player nearby : level.getEntitiesOfClass(Player.class, eater.getBoundingBox().inflate(SMELL_RANGE), p -> p != eater)) {
                nearby.addEffect(new MobEffectInstance(MobEffects.NAUSEA, NAUSEA_TICKS));
            }
            level.playSound(null, eater.getX(), eater.getY(), eater.getZ(), SoundEvents.PUFFER_FISH_BLOW_UP, SoundSource.PLAYERS, 0.6F, 0.6F);
        }
        return super.finishUsingItem(stack, level, eater);
    }
}
