package com.mowmaster.projectcookbook.Brewing;

import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Registry.PCBrewing;
import com.mowmaster.projectcookbook.Registry.PCDataComponents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DyedItemColor;
import org.jspecify.annotations.Nullable;

/** A bucket of a finished drink (1000 mB), to fill a cask with. */
public class DrinkBucketItem extends Item {
    public DrinkBucketItem(Properties properties) {
        super(properties);
    }

    public static @Nullable Drink drink(ItemStack stack) {
        return stack.get(PCDataComponents.DRINK.get());
    }

    public static ItemStack of(Drink drink) {
        ItemStack stack = new ItemStack(PCBrewing.DRINK_BUCKET.get());
        stack.set(PCDataComponents.DRINK.get(), drink);
        stack.set(DataComponents.DYED_COLOR, new DyedItemColor(drink.color()));
        return stack;
    }

    @Override
    public Component getName(ItemStack stack) {
        Drink drink = drink(stack);
        return drink != null ? Component.translatable("item." + PCReferences.MODID + ".drink_bucket.of", drink.name()) : super.getName(stack);
    }
}
