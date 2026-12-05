package com.mowmaster.projectcookbook.Brewing;

import com.mowmaster.projectcookbook.Quality.QualityHelper;
import com.mowmaster.projectcookbook.Registry.PCBrewing;
import com.mowmaster.projectcookbook.Registry.PCDataComponents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/**
 * A bottle of a finished drink (projectcookbook:drink), its liquid in the drink's colour, in one of the bottle shapes
 * (BottleShape); a label (BottleLabel) names it. It keeps ageing in the bottle
 * (slowly: Ageing). Drunk, it does what DrinkEffects says, for the drink as it is that day.
 */
public class DrinkItem extends Item {
    private final BottleShape shape;

    public DrinkItem(BottleShape shape, Properties properties) {
        super(properties);
        this.shape = shape;
    }

    /** The bottle it's in (and leaves when drunk). */
    public BottleShape shape() {
        return shape;
    }

    public static @Nullable Drink drink(ItemStack stack) {
        return stack.get(PCDataComponents.DRINK.get());
    }

    /** A bottle of this drink, bottled on this day (bottle ageing counts on from it). */
    public static ItemStack of(Drink drink, long day) {
        return of(BottleShape.CLASSIC, drink, day);
    }

    /** A bottle of this shape of this drink, bottled on this day. */
    public static ItemStack of(BottleShape shape, Drink drink, long day) {
        drink = drink.bottled(day);
        ItemStack stack = new ItemStack(shape.filled());
        stack.set(PCDataComponents.DRINK.get(), drink);
        stack.set(DataComponents.DYED_COLOR, new DyedItemColor(Ageing.of(drink, day).color()));
        return QualityHelper.withLevel(stack, drink.quality());
    }

    @Override
    public Component getName(ItemStack stack) {
        BottleLabel label = stack.get(PCDataComponents.BOTTLE_LABEL.get());
        if (label != null && label.text().isPresent()) return Component.literal(label.text().get());
        Drink drink = drink(stack);
        return drink != null ? drink.name() : super.getName(stack);
    }

    /** A bottle just sealed with wax stops ageing on the day it's taken from the crafting grid. */
    @Override
    public void onCraftedBy(ItemStack stack, Player player) {
        super.onCraftedBy(stack, player);
        stopAgeingIfWaxed(stack, player.level());
    }

    /** (And on any later tick, if it was made some other way.) */
    @Override
    public void inventoryTick(ItemStack stack, ServerLevel level, net.minecraft.world.entity.Entity entity, net.minecraft.world.entity.EquipmentSlot slot) {
        super.inventoryTick(stack, level, entity, slot);
        stopAgeingIfWaxed(stack, level);
    }

    private static void stopAgeingIfWaxed(ItemStack stack, Level level) {
        Drink drink = drink(stack);
        if (drink == null || !drink.waxed() || drink.bottledDay() < 0) return;
        stack.set(PCDataComponents.DRINK.get(), drink.sealedOn(Ageing.today(level)));
    }

    /** Sneak and right-click the top of a block: sets the bottle down there (BottleEntity). */
    @Override
    public InteractionResult useOn(net.minecraft.world.item.context.UseOnContext context) {
        if (context.getPlayer() == null || !context.getPlayer().isSecondaryUseActive()) return InteractionResult.PASS;
        return BottleEntity.place(context);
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
        if (drink != null && level instanceof ServerLevel) DrinkEffects.apply(entity, drink, Ageing.today(level));
        entity.playSound(SoundEvents.GENERIC_DRINK.value(), 1.0F, 1.0F);
        if (entity instanceof Player player && player.getAbilities().instabuild) return stack;
        stack.shrink(1);
        if (stack.isEmpty()) return new ItemStack(shape.empty());
        if (entity instanceof Player player && !player.getInventory().add(new ItemStack(shape.empty()))) {
            net.minecraft.world.level.block.Block.popResource(level, player.blockPosition(), new ItemStack(shape.empty()));
        }
        return stack;
    }
}
