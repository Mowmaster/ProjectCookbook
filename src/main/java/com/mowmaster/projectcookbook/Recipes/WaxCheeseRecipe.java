package com.mowmaster.projectcookbook.Recipes;

import com.mojang.serialization.MapCodec;
import com.mowmaster.projectcookbook.Brewing.Ageing;
import com.mowmaster.projectcookbook.Dairy.Cheese;
import com.mowmaster.projectcookbook.Dairy.CheeseWheelItem;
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

/** A cheese wheel and a honeycomb crafted together: the wheel is waxed and never goes mouldy (not one that already has). */
public class WaxCheeseRecipe extends CustomRecipe {
    public static final WaxCheeseRecipe INSTANCE = new WaxCheeseRecipe();
    public static final MapCodec<WaxCheeseRecipe> MAP_CODEC = MapCodec.unit(INSTANCE);
    public static final StreamCodec<RegistryFriendlyByteBuf, WaxCheeseRecipe> STREAM_CODEC = StreamCodec.unit(INSTANCE);

    /** The wheel, or empty if the grid isn't exactly one unwaxed wheel and one honeycomb. */
    private static ItemStack wheel(CraftingInput input) {
        ItemStack wheel = ItemStack.EMPTY;
        boolean wax = false;
        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (stack.isEmpty()) continue;
            if (stack.getItem() instanceof CheeseWheelItem && wheel.isEmpty()) wheel = stack;
            else if (stack.is(Items.HONEYCOMB) && !wax) wax = true;
            else return ItemStack.EMPTY;
        }
        return wax && !wheel.isEmpty() && CheeseWheelItem.cheese(wheel) != null && !CheeseWheelItem.isWaxed(wheel) && !CheeseWheelItem.isBlue(wheel) && !CheeseWheelItem.isInoculated(wheel) ? wheel : ItemStack.EMPTY;
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        ItemStack wheel = wheel(input);
        if (wheel.isEmpty()) return false;
        Cheese cheese = CheeseWheelItem.cheese(wheel);
        return cheese != null && !cheese.mouldy(Ageing.today(level), false, false);
    }

    @Override
    public ItemStack assemble(CraftingInput input) {
        ItemStack wheel = wheel(input);
        if (wheel.isEmpty()) return ItemStack.EMPTY;
        ItemStack waxed = wheel.copyWithCount(1);
        waxed.set(PCDataComponents.WAXED.get(), net.minecraft.util.Unit.INSTANCE);
        return waxed;
    }

    @Override
    public RecipeSerializer<WaxCheeseRecipe> getSerializer() {
        return PCRecipeSerializers.WAX_CHEESE.get();
    }
}
