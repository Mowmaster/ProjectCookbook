package com.mowmaster.projectcookbook.Food;

import com.mowmaster.projectcookbook.Registry.PCDataComponents;
import net.minecraft.util.Unit;
import net.minecraft.world.item.ItemStack;

/**
 * Food made at one of our workstations or machines (projectcookbook:prepared): only that gives food effects
 * (FoodEffects.compute). Cooked in a pan, pot or oven, cut on the cutting board, mixed, milled, churned, pressed, set,
 * fermented, pickled, smoked, cured, crushed or brewed. Food cooked in a vanilla furnace, smoker or campfire, crafted,
 * foraged or harvested isn't, so it gives none.
 */
public final class Prepared {
    private Prepared() {}

    /** Marks food as made at one of our stations (returns the same stack). */
    public static ItemStack mark(ItemStack stack) {
        if (!stack.isEmpty()) stack.set(PCDataComponents.PREPARED.get(), Unit.INSTANCE);
        return stack;
    }

    public static boolean is(ItemStack stack) {
        return stack.has(PCDataComponents.PREPARED.get());
    }
}
