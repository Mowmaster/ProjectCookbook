package com.mowmaster.projectcookbook.Brewing;

import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Registry.PCDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Unit;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * A drinking glass (GlassType): empty, or holding a little of a drink (projectcookbook:drink, and how much,
 * projectcookbook:drink_amount): for the last of a jar or cask that won't fill a bottle, or poured from a bottle (use a
 * bottle with an empty glass in your other hand). What's in a glass doesn't age, and glasses can't be labelled.
 * Drinking one gives its share of a bottle's effects (and no dizziness, however strong). Rocks and highball glasses
 * can be iced (crafted with a snowball, or used on snow): just for looks. They're set down like bottles (BottleEntity).
 */
public class GlassItem extends Item {
    private final GlassType type;

    public GlassItem(GlassType type, Properties properties) {
        super(properties);
        this.type = type;
    }

    public GlassType type() {
        return type;
    }

    public static boolean hasDrink(ItemStack stack) {
        return stack.getItem() instanceof GlassItem && stack.has(PCDataComponents.DRINK.get());
    }

    public static boolean isIced(ItemStack stack) {
        return stack.has(PCDataComponents.ICED.get());
    }

    /** One of these glasses holding this much of a drink (it stops ageing in the glass). */
    public static ItemStack filled(ItemStack glass, Drink drink, int amount, long day) {
        ItemStack stack = glass.copyWithCount(1);
        Drink poured = drink.unbottled(day);
        stack.set(PCDataComponents.DRINK.get(), poured);
        stack.set(PCDataComponents.DRINK_AMOUNT.get(), amount);
        stack.set(DataComponents.DYED_COLOR, new DyedItemColor(Ageing.of(poured, day).color()));
        return stack;
    }

    /** The glass emptied (still iced, if it was). */
    public static ItemStack emptied(ItemStack glass) {
        ItemStack stack = new ItemStack(glass.getItem());
        if (isIced(glass)) stack.set(PCDataComponents.ICED.get(), Unit.INSTANCE);
        return stack;
    }

    @Override
    public Component getName(ItemStack stack) {
        Drink drink = stack.get(PCDataComponents.DRINK.get());
        return drink != null ? Component.translatable("item." + PCReferences.MODID + ".glass_of", drink.name()) : super.getName(stack);
    }

    // ---- Drinking ----

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!hasDrink(player.getItemInHand(hand))) return InteractionResult.PASS;
        player.startUsingItem(hand);
        return InteractionResult.CONSUME;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return hasDrink(stack) ? 20 : 0;
    }

    @Override
    public ItemUseAnimation getUseAnimation(ItemStack stack) {
        return hasDrink(stack) ? ItemUseAnimation.DRINK : ItemUseAnimation.NONE;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        Drink drink = stack.get(PCDataComponents.DRINK.get());
        int amount = DrinkContainers.amount(stack);
        if (drink != null && level instanceof ServerLevel) {
            DrinkEffects.apply(entity, drink, Ageing.today(level), amount / (float) DrinkContainers.BOTTLE, false);
            Tipsy.drink(entity, drink, amount);
        }
        entity.playSound(SoundEvents.GENERIC_DRINK.value(), 0.8F, 1.1F);
        if (entity instanceof Player player && player.getAbilities().instabuild) return stack;
        ItemStack empty = emptied(stack);
        stack.shrink(1);
        if (stack.isEmpty()) return empty;
        if (entity instanceof Player player && !player.getInventory().add(empty)) net.minecraft.world.level.block.Block.popResource(level, player.blockPosition(), empty);
        return stack;
    }

    // ---- Icing, and setting it down ----

    /** On snow: ices it (rocks and highball glasses). Sneak (full) or not (empty) on the top of a block: sets it down. */
    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockState state = level.getBlockState(pos);
        ItemStack stack = context.getItemInHand();
        if (type.iceable() && !isIced(stack) && (state.is(Blocks.SNOW) || state.is(Blocks.SNOW_BLOCK) || state.is(Blocks.POWDER_SNOW))) {
            if (!level.isClientSide()) {
                ItemStack iced = stack.copyWithCount(1);
                iced.set(PCDataComponents.ICED.get(), Unit.INSTANCE);
                stack.shrink(1);
                Player player = context.getPlayer();
                if (player != null) {
                    if (stack.isEmpty()) player.setItemInHand(context.getHand(), iced);
                    else if (!player.getInventory().add(iced)) net.minecraft.world.level.block.Block.popResource(level, player.blockPosition(), iced);
                }
                level.playSound(null, pos, SoundEvents.SNOW_BREAK, SoundSource.PLAYERS, 0.8F, 1.4F);
            }
            return InteractionResult.SUCCESS;
        }
        Player player = context.getPlayer();
        if (hasDrink(stack) && (player == null || !player.isSecondaryUseActive())) return InteractionResult.PASS;
        return BottleEntity.place(context);
    }

    // ---- What's in it ----

    /** Tooltip lines: how much of what, how long it aged in all, and what drinking it does. */
    public static List<Component> describe(ItemStack stack, long day) {
        List<Component> lines = new ArrayList<>();
        String key = "glass." + PCReferences.MODID + ".";
        GlassType type = stack.getItem() instanceof GlassItem glass ? glass.type() : GlassType.ROCKS;
        Drink drink = stack.get(PCDataComponents.DRINK.get());
        if (drink == null) {
            lines.add(Component.translatable(key + "empty", type.capacity()).withStyle(ChatFormatting.GRAY));
            return lines;
        }
        int amount = DrinkContainers.amount(stack);
        Ageing.Aged aged = Ageing.of(drink, day);
        lines.add(Component.translatable(key + "holds", amount, type.capacity(), String.format("%.1f", aged.abv())).withStyle(ChatFormatting.GOLD));
        float days = drink.totalDays(day);
        if (days > 0) lines.add(Component.translatable(key + "aged", String.format("%.0f", days)).withStyle(ChatFormatting.DARK_AQUA));
        lines.add(Component.translatable(key + "effects", DrinkEffects.describe(DrinkEffects.effects(drink, day, amount / (float) DrinkContainers.BOTTLE, false)))
                .withStyle(ChatFormatting.BLUE));
        return lines;
    }
}
