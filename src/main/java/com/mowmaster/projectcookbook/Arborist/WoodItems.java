package com.mowmaster.projectcookbook.Arborist;

import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Registry.PCDataComponents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DyedItemColor;
import org.jspecify.annotations.Nullable;

/**
 * Things made of a wood (staves, barrel lids, casks): they remember it (projectcookbook:wood), are tinted its colour
 * (minecraft:dyed_color, kept out of the tooltip) and named after it ("Oak Stave"; "Wooden Cask" for mixed woods).
 */
public final class WoodItems {
    private WoodItems() {}

    public static @Nullable Identifier wood(ItemStack stack) {
        return stack.get(PCDataComponents.WOOD.get());
    }

    public static ItemStack withWood(ItemStack stack, Identifier wood) {
        stack.set(PCDataComponents.WOOD.get(), wood);
        stack.set(DataComponents.DYED_COLOR, new DyedItemColor(WoodTypes.color(wood)));
        return stack;
    }

    /** "Oak Stave": item.projectcookbook.<name>.of with the wood's name (the plain name without a wood). */
    public static @Nullable Component name(ItemStack stack, String itemName) {
        Identifier wood = wood(stack);
        return wood == null ? null : Component.translatable("item." + PCReferences.MODID + "." + itemName + ".of", WoodTypes.name(wood));
    }
}
