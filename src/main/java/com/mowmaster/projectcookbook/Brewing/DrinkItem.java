package com.mowmaster.projectcookbook.Brewing;

import com.mowmaster.projectcookbook.Quality.QualityHelper;
import com.mowmaster.projectcookbook.Quality.QualityTier;
import com.mowmaster.projectcookbook.Registry.PCBrewing;
import com.mowmaster.projectcookbook.Registry.PCDataComponents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/**
 * A bottle of a finished drink (projectcookbook:drink), its liquid in the drink's colour. Drunk: for now, mead
 * regenerates (longer the stronger and better it is), and strong drinks (12% or more) make you a little dizzy.
 * Ageing (casks, bottles) and richer effects come next.
 */
public class DrinkItem extends Item {
    public DrinkItem(Properties properties) {
        super(properties);
    }

    public static @Nullable Drink drink(ItemStack stack) {
        return stack.get(PCDataComponents.DRINK.get());
    }

    public static ItemStack of(Drink drink) {
        ItemStack stack = new ItemStack(PCBrewing.DRINK_BOTTLE.get());
        stack.set(PCDataComponents.DRINK.get(), drink);
        stack.set(DataComponents.DYED_COLOR, new DyedItemColor(drink.color()));
        return QualityHelper.withLevel(stack, drink.quality());
    }

    @Override
    public Component getName(ItemStack stack) {
        Drink drink = drink(stack);
        return drink != null ? drink.name() : super.getName(stack);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        player.startUsingItem(hand);
        return InteractionResult.CONSUME;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return 32;
    }

    @Override
    public ItemUseAnimation getUseAnimation(ItemStack stack) {
        return ItemUseAnimation.DRINK;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        Drink drink = drink(stack);
        if (drink != null && level instanceof ServerLevel) {
            int quality = QualityTier.fromLevel(drink.quality()).ordinal();
            int seconds = Math.round((5 + drink.abv() * 2) * (1.0F + 0.25F * quality));
            entity.addEffect(new MobEffectInstance(MobEffects.REGENERATION, seconds * 20, 0));
            if (drink.abv() >= 12.0F) entity.addEffect(new MobEffectInstance(MobEffects.NAUSEA, 100, 0));
        }
        entity.playSound(SoundEvents.GENERIC_DRINK.value(), 1.0F, 1.0F);
        if (entity instanceof Player player && player.getAbilities().instabuild) return stack;
        stack.shrink(1);
        if (stack.isEmpty()) return new ItemStack(Items.GLASS_BOTTLE);
        if (entity instanceof Player player && !player.getInventory().add(new ItemStack(Items.GLASS_BOTTLE))) {
            net.minecraft.world.level.block.Block.popResource(level, player.blockPosition(), new ItemStack(Items.GLASS_BOTTLE));
        }
        return stack;
    }
}
