package com.mowmaster.projectcookbook.Brewing;

import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;

/** One of our empty bottles (tall bottle, flask, jug): right-click the top of a block to set it down (BottleEntity). */
public class EmptyBottleItem extends Item {
    public EmptyBottleItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        return BottleEntity.place(context);
    }
}
