package com.mowmaster.projectcookbook.Brewing;

import com.mowmaster.projectcookbook.Registry.PCDataComponents;
import net.minecraft.world.item.ItemStack;

/**
 * What finished drinks are carried in, besides buckets: bottles (BottleShape, a serving: 250 mB, or less once some has
 * been poured into glasses) and glasses (GlassItem: 50 or 100 mB). Their drink is projectcookbook:drink, and how much
 * of it projectcookbook:drink_amount (a bottle without it is full).
 */
public final class DrinkContainers {
    private DrinkContainers() {}

    public static final int BOTTLE = 250;

    /** Whether a stack holds a drink that can be poured out (a bottle of it, or a glass with some in). */
    public static boolean isPourable(ItemStack stack) {
        return BottleShape.isFilled(stack) || GlassItem.hasDrink(stack);
    }

    /** Whether a stack is an empty bottle or glass, to draw a drink into. */
    public static boolean isEmpty(ItemStack stack) {
        return BottleShape.ofEmpty(stack) != null || (stack.getItem() instanceof GlassItem && !GlassItem.hasDrink(stack));
    }

    /** How much a container holds when full. */
    public static int capacity(ItemStack stack) {
        return stack.getItem() instanceof GlassItem glass ? glass.type().capacity() : BOTTLE;
    }

    /** How much drink is in it (mB). */
    public static int amount(ItemStack stack) {
        if (stack.getItem() instanceof GlassItem) return stack.getOrDefault(PCDataComponents.DRINK_AMOUNT.get(), 0);
        if (BottleShape.isFilled(stack)) return stack.getOrDefault(PCDataComponents.DRINK_AMOUNT.get(), BOTTLE);
        return 0;
    }

    /** The container once poured out. */
    public static ItemStack emptied(ItemStack stack) {
        if (stack.getItem() instanceof GlassItem) return GlassItem.emptied(stack);
        return new ItemStack(BottleShape.emptyOf(stack));
    }

    /** An empty container filled with this much of a drink, on this day. */
    public static ItemStack fill(ItemStack empty, Drink drink, int amount, long day) {
        if (empty.getItem() instanceof GlassItem) return GlassItem.filled(empty, drink, amount, day);
        BottleShape shape = BottleShape.ofEmpty(empty);
        return DrinkItem.of(shape != null ? shape : BottleShape.CLASSIC, drink, day, amount);
    }
}
