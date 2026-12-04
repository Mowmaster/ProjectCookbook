package com.mowmaster.projectcookbook.Arborist;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** A wood stave or barrel lid, of the wood it was split from (WoodItems). */
public class WoodPartItem extends Item {
    private final String itemName;

    public WoodPartItem(String itemName, Properties properties) {
        super(properties);
        this.itemName = itemName;
    }

    @Override
    public Component getName(ItemStack stack) {
        Component name = WoodItems.name(stack, itemName);
        return name != null ? name : super.getName(stack);
    }
}
