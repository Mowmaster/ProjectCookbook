package com.mowmaster.projectcookbook.Pantry;

import com.mowmaster.projectcookbook.Registry.PCDataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.block.Block;

import java.util.function.Consumer;

/** A storage canister or bag as an item: it keeps what it holds, its label and colour (from its block entity). */
public class PantryStorageItem extends BlockItem {
    public PantryStorageItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, tooltip, flag);
        int capacity = getBlock() instanceof PantryStorageBlock storage ? storage.capacity() : 0;
        for (Component line : Pantry.tooltip(Pantry.contentsOf(stack), stack.get(PCDataComponents.PANTRY_LABEL.get()), capacity)) tooltip.accept(line);
    }
}
