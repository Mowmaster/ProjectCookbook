package com.mowmaster.projectcookbook.Arborist;

import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Registry.PCDataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * Wood chips, from stripping a log with a Cookbook axe: they remember their wood (projectcookbook:wood; "Oak Wood
 * Chips") and so its smoke for smoking meat (WoodTypes), and take the tree's quality.
 */
public class WoodChipsItem extends Item {
    public WoodChipsItem(Properties properties) {
        super(properties);
    }

    public static @Nullable Identifier wood(ItemStack stack) {
        return stack.get(PCDataComponents.WOOD.get());
    }

    public static ItemStack of(Item chips, Identifier wood, int count) {
        ItemStack stack = new ItemStack(chips, count);
        stack.set(PCDataComponents.WOOD.get(), wood);
        return stack;
    }

    @Override
    public Component getName(ItemStack stack) {
        Identifier wood = wood(stack);
        return wood == null ? super.getName(stack) : Component.translatable("item." + PCReferences.MODID + ".wood_chips.of", WoodTypes.name(wood));
    }
}
