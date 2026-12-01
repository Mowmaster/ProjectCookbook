package com.mowmaster.projectcookbook.Butchery;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * A butcher's knife (wood to netherite, PCButchery). Animals it kills leave a carcass (ButcheryEvents); on the meat
 * hook it skins and cuts carcasses (HangingCarcassEntity). How much it can raise a cut's quality is data
 * (projectcookbook:quality_tools), so better knives make better cuts.
 */
public class ItemButchersKnife extends Item {
    public ItemButchersKnife(Properties properties) {
        super(properties);
    }

    public static boolean isKnife(ItemStack stack) {
        return stack.getItem() instanceof ItemButchersKnife;
    }
}
