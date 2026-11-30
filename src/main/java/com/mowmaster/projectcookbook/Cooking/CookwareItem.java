package com.mowmaster.projectcookbook.Cooking;

import net.minecraft.world.item.Item;

/** A frying pan or cooking pot: right-click a stove with it to set it on the stove. */
public class CookwareItem extends Item {
    private final CookwareType type;

    public CookwareItem(CookwareType type, Properties properties) {
        super(properties);
        this.type = type;
    }

    public CookwareType type() {
        return type;
    }
}
