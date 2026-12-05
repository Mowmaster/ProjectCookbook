package com.mowmaster.projectcookbook.Brewing;

import com.mowmaster.projectcookbook.Registry.PCBrewing;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

import java.util.function.Supplier;

/**
 * The bottles a drink can be drawn into, each an empty bottle and the drink item it fills: the plain glass bottle, a
 * tall bottle, a flask and a jug. They all hold a serving (250 mB); they're for showing off (and labelling, BottleLabel).
 */
public enum BottleShape {
    CLASSIC(() -> Items.GLASS_BOTTLE, () -> PCBrewing.DRINK_BOTTLE.get()),
    TALL(() -> PCBrewing.TALL_BOTTLE.get(), () -> PCBrewing.DRINK_TALL_BOTTLE.get()),
    FLASK(() -> PCBrewing.FLASK.get(), () -> PCBrewing.DRINK_FLASK.get()),
    JUG(() -> PCBrewing.JUG.get(), () -> PCBrewing.DRINK_JUG.get());

    private final Supplier<Item> empty;
    private final Supplier<? extends Item> filled;

    BottleShape(Supplier<Item> empty, Supplier<? extends Item> filled) {
        this.empty = empty;
        this.filled = filled;
    }

    public Item empty() {
        return empty.get();
    }

    public Item filled() {
        return filled.get();
    }

    /** The shape of an empty bottle, or null if it isn't one. */
    public static @Nullable BottleShape ofEmpty(ItemStack stack) {
        for (BottleShape shape : values()) {
            if (stack.is(shape.empty())) return shape;
        }
        return null;
    }

    /** Whether an item is a bottle of a drink (any shape). */
    public static boolean isFilled(ItemStack stack) {
        return stack.getItem() instanceof DrinkItem;
    }

    /** The empty bottle a drink's bottle leaves (a glass bottle if it isn't one). */
    public static Item emptyOf(ItemStack filled) {
        return filled.getItem() instanceof DrinkItem drink ? drink.shape().empty() : Items.GLASS_BOTTLE;
    }
}
