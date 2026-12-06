package com.mowmaster.projectcookbook.Recipes;

import com.mojang.serialization.MapCodec;
import com.mowmaster.projectcookbook.Brewing.GlassItem;
import com.mowmaster.projectcookbook.Registry.PCDataComponents;
import com.mowmaster.projectcookbook.Registry.PCRecipeSerializers;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.Unit;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/** A rocks or highball glass (empty or not) and a snowball: the glass iced (just for looks). */
public class IceGlassRecipe extends CustomRecipe {
    public static final IceGlassRecipe INSTANCE = new IceGlassRecipe();
    public static final MapCodec<IceGlassRecipe> MAP_CODEC = MapCodec.unit(INSTANCE);
    public static final StreamCodec<RegistryFriendlyByteBuf, IceGlassRecipe> STREAM_CODEC = StreamCodec.unit(INSTANCE);

    private static ItemStack glass(CraftingInput input) {
        ItemStack glass = ItemStack.EMPTY;
        boolean snow = false;
        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (stack.isEmpty()) continue;
            if (stack.getItem() instanceof GlassItem item && item.type().iceable() && !GlassItem.isIced(stack) && glass.isEmpty()) glass = stack;
            else if (stack.is(Items.SNOWBALL) && !snow) snow = true;
            else return ItemStack.EMPTY;
        }
        return snow ? glass : ItemStack.EMPTY;
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return !glass(input).isEmpty();
    }

    @Override
    public ItemStack assemble(CraftingInput input) {
        ItemStack glass = glass(input);
        if (glass.isEmpty()) return ItemStack.EMPTY;
        ItemStack iced = glass.copyWithCount(1);
        iced.set(PCDataComponents.ICED.get(), Unit.INSTANCE);
        return iced;
    }

    @Override
    public RecipeSerializer<IceGlassRecipe> getSerializer() {
        return PCRecipeSerializers.ICE_GLASS.get();
    }
}
