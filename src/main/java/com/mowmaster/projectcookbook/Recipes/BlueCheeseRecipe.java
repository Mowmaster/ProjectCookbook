package com.mowmaster.projectcookbook.Recipes;

import com.mojang.serialization.MapCodec;
import com.mowmaster.projectcookbook.Brewing.Ageing;
import com.mowmaster.projectcookbook.Dairy.CheeseWheelItem;
import com.mowmaster.projectcookbook.Registry.PCDairy;
import com.mowmaster.projectcookbook.Registry.PCRecipeSerializers;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/**
 * A cheese wheel, blue mould and a stick or iron nugget crafted together: the mould rubbed in and the wheel pierced at
 * once, so it's blue cheese (CheeseWheelItem.inoculate, pierce). Only a whole, unwaxed wheel that's still fresh or young.
 */
public class BlueCheeseRecipe extends CustomRecipe {
    public static final BlueCheeseRecipe INSTANCE = new BlueCheeseRecipe();
    public static final MapCodec<BlueCheeseRecipe> MAP_CODEC = MapCodec.unit(INSTANCE);
    public static final StreamCodec<RegistryFriendlyByteBuf, BlueCheeseRecipe> STREAM_CODEC = StreamCodec.unit(INSTANCE);

    /** The wheel, or empty if the grid isn't exactly one wheel, one blue mould and one piercer. */
    private static ItemStack wheel(CraftingInput input) {
        ItemStack wheel = ItemStack.EMPTY;
        boolean mould = false, piercer = false;
        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (stack.isEmpty()) continue;
            if (stack.getItem() instanceof CheeseWheelItem && wheel.isEmpty()) wheel = stack;
            else if (stack.is(PCDairy.BLUE_MOULD.get()) && !mould) mould = true;
            else if (CheeseWheelItem.isPiercer(stack) && !piercer) piercer = true;
            else return ItemStack.EMPTY;
        }
        return mould && piercer ? wheel : ItemStack.EMPTY;
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        ItemStack wheel = wheel(input);
        return !wheel.isEmpty() && CheeseWheelItem.canInoculate(wheel, Ageing.today(level));
    }

    @Override
    public ItemStack assemble(CraftingInput input) {
        ItemStack wheel = wheel(input);
        if (wheel.isEmpty()) return ItemStack.EMPTY;
        ItemStack blue = wheel.copyWithCount(1);
        CheeseWheelItem.inoculate(blue);
        CheeseWheelItem.pierce(blue);
        return blue;
    }

    @Override
    public RecipeSerializer<BlueCheeseRecipe> getSerializer() {
        return PCRecipeSerializers.BLUE_CHEESE.get();
    }
}
