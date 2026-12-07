package com.mowmaster.projectcookbook.Recipes;

import com.mojang.serialization.MapCodec;
import com.mowmaster.projectcookbook.Arborist.WoodItems;
import com.mowmaster.projectcookbook.Arborist.WoodTypes;
import com.mowmaster.projectcookbook.Registry.PCArborist;
import com.mowmaster.projectcookbook.Registry.PCDairy;
import com.mowmaster.projectcookbook.Registry.PCRecipeSerializers;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/** A cask and a stick (for the dasher), anywhere in the grid: a butter churn of the cask's wood. */
public class ButterChurnRecipe extends CustomRecipe {
    public static final ButterChurnRecipe INSTANCE = new ButterChurnRecipe();
    public static final MapCodec<ButterChurnRecipe> MAP_CODEC = MapCodec.unit(INSTANCE);
    public static final StreamCodec<RegistryFriendlyByteBuf, ButterChurnRecipe> STREAM_CODEC = StreamCodec.unit(INSTANCE);

    /** The cask, or empty if the grid isn't exactly a cask and a stick. */
    private static ItemStack cask(CraftingInput input) {
        ItemStack cask = ItemStack.EMPTY;
        int sticks = 0;
        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (stack.isEmpty()) continue;
            if (stack.is(PCArborist.CASK_ITEM.get()) && cask.isEmpty()) cask = stack;
            else if (stack.is(Items.STICK)) sticks++;
            else return ItemStack.EMPTY;
        }
        return sticks == 1 ? cask : ItemStack.EMPTY;
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return !cask(input).isEmpty();
    }

    @Override
    public ItemStack assemble(CraftingInput input) {
        ItemStack cask = cask(input);
        if (cask.isEmpty()) return ItemStack.EMPTY;
        Identifier wood = WoodItems.wood(cask);
        return WoodItems.withWood(new ItemStack(PCDairy.BUTTER_CHURN_ITEM.get()), wood == null ? WoodTypes.MIXED : wood);
    }

    @Override
    public RecipeSerializer<ButterChurnRecipe> getSerializer() {
        return PCRecipeSerializers.BUTTER_CHURN.get();
    }
}
