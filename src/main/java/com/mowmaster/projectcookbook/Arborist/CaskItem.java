package com.mowmaster.projectcookbook.Arborist;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

/** A cask, named and tinted for its wood ("Oak Cask", or "Wooden Cask" for mixed woods). */
public class CaskItem extends BlockItem {
    public CaskItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public Component getName(ItemStack stack) {
        Component name = WoodItems.name(stack, "cask");
        return name != null ? name : super.getName(stack);
    }
}
