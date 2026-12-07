package com.mowmaster.projectcookbook.Dairy;

import com.mowmaster.projectcookbook.Arborist.WoodItems;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

/** A butter churn, named and tinted for the wood of the cask it was made from ("Oak Butter Churn"). */
public class ButterChurnItem extends BlockItem {
    public ButterChurnItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public Component getName(ItemStack stack) {
        Component name = WoodItems.name(stack, "butter_churn");
        return name != null ? name : super.getName(stack);
    }
}
