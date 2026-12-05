package com.mowmaster.projectcookbook.Recipes;

import com.mojang.serialization.MapCodec;
import com.mowmaster.projectcookbook.Brewing.BottleShape;
import com.mowmaster.projectcookbook.Brewing.Drink;
import com.mowmaster.projectcookbook.Registry.PCDataComponents;
import com.mowmaster.projectcookbook.Registry.PCRecipeSerializers;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/**
 * A bottle of a drink and a honeycomb crafted together: the bottle is sealed with wax, and stops ageing for good
 * (Drink.asWaxed; DrinkItem stops it on the day it's taken).
 */
public class WaxBottleRecipe extends CustomRecipe {
    public static final WaxBottleRecipe INSTANCE = new WaxBottleRecipe();
    public static final MapCodec<WaxBottleRecipe> MAP_CODEC = MapCodec.unit(INSTANCE);
    public static final StreamCodec<RegistryFriendlyByteBuf, WaxBottleRecipe> STREAM_CODEC = StreamCodec.unit(INSTANCE);

    /** The bottle, or empty if the grid isn't exactly one unwaxed bottle and one honeycomb. */
    private static ItemStack bottle(CraftingInput input) {
        ItemStack bottle = ItemStack.EMPTY;
        boolean wax = false;
        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (stack.isEmpty()) continue;
            if (BottleShape.isFilled(stack) && bottle.isEmpty()) bottle = stack;
            else if (stack.is(Items.HONEYCOMB) && !wax) wax = true;
            else return ItemStack.EMPTY;
        }
        Drink drink = bottle.isEmpty() ? null : bottle.get(PCDataComponents.DRINK.get());
        return wax && drink != null && !drink.waxed() ? bottle : ItemStack.EMPTY;
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return !bottle(input).isEmpty();
    }

    @Override
    public ItemStack assemble(CraftingInput input) {
        ItemStack bottle = bottle(input);
        if (bottle.isEmpty()) return ItemStack.EMPTY;
        ItemStack waxed = bottle.copyWithCount(1);
        Drink drink = waxed.get(PCDataComponents.DRINK.get());
        if (drink != null) waxed.set(PCDataComponents.DRINK.get(), drink.asWaxed());
        waxed.set(PCDataComponents.WAXED.get(), net.minecraft.util.Unit.INSTANCE);
        return waxed;
    }

    @Override
    public RecipeSerializer<WaxBottleRecipe> getSerializer() {
        return PCRecipeSerializers.WAX_BOTTLE.get();
    }
}
