package com.mowmaster.projectcookbook.Recipes;

import com.mojang.serialization.MapCodec;
import com.mowmaster.projectcookbook.Dairy.CheeseWheelItem;
import com.mowmaster.projectcookbook.Registry.PCRecipeSerializers;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/** A waxed cheese wheel and a dye crafted together: the wax takes the dye's colour (CheeseWheelItem.dye). */
public class DyeCheeseRecipe extends CustomRecipe {
    public static final DyeCheeseRecipe INSTANCE = new DyeCheeseRecipe();
    public static final MapCodec<DyeCheeseRecipe> MAP_CODEC = MapCodec.unit(INSTANCE);
    public static final StreamCodec<RegistryFriendlyByteBuf, DyeCheeseRecipe> STREAM_CODEC = StreamCodec.unit(INSTANCE);

    /** The wheel (index 0) and dye (index 1), or null if the grid isn't exactly one waxed wheel and one dye. */
    private static ItemStack[] find(CraftingInput input) {
        ItemStack wheel = ItemStack.EMPTY, dye = ItemStack.EMPTY;
        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (stack.isEmpty()) continue;
            if (stack.getItem() instanceof CheeseWheelItem && wheel.isEmpty()) wheel = stack;
            else if (CheeseWheelItem.dyeColor(stack) >= 0 && dye.isEmpty()) dye = stack;
            else return null;
        }
        return wheel.isEmpty() || dye.isEmpty() || !CheeseWheelItem.isWaxed(wheel) ? null : new ItemStack[]{wheel, dye};
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return find(input) != null;
    }

    @Override
    public ItemStack assemble(CraftingInput input) {
        ItemStack[] found = find(input);
        if (found == null) return ItemStack.EMPTY;
        ItemStack wheel = found[0].copyWithCount(1);
        CheeseWheelItem.dye(wheel, CheeseWheelItem.dyeColor(found[1]));
        return wheel;
    }

    @Override
    public RecipeSerializer<DyeCheeseRecipe> getSerializer() {
        return PCRecipeSerializers.DYE_CHEESE.get();
    }
}
