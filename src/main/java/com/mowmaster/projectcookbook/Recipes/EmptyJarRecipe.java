package com.mowmaster.projectcookbook.Recipes;

import com.mojang.serialization.MapCodec;
import com.mowmaster.projectcookbook.Pantry.PantryContents;
import com.mowmaster.projectcookbook.Pantry.PantryLabel;
import com.mowmaster.projectcookbook.Pantry.SpiceJarItem;
import com.mowmaster.projectcookbook.Registry.PCRecipeSerializers;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/**
 * A spice jar on its own in the grid: the same jar, emptied. A label stays on it, but forgets its spice (the next one
 * put in sets it again).
 */
public class EmptyJarRecipe extends CustomRecipe {
    public static final EmptyJarRecipe INSTANCE = new EmptyJarRecipe();
    public static final MapCodec<EmptyJarRecipe> MAP_CODEC = MapCodec.unit(INSTANCE);
    public static final StreamCodec<RegistryFriendlyByteBuf, EmptyJarRecipe> STREAM_CODEC = StreamCodec.unit(INSTANCE);

    private static ItemStack jar(CraftingInput input) {
        ItemStack jar = ItemStack.EMPTY;
        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (stack.isEmpty()) continue;
            if (!jar.isEmpty() || !(stack.getItem() instanceof SpiceJarItem)) return ItemStack.EMPTY;
            jar = stack;
        }
        return jar;
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        ItemStack jar = jar(input);
        return !jar.isEmpty() && (!SpiceJarItem.contents(jar).isEmpty() || (SpiceJarItem.label(jar) != null && SpiceJarItem.label(jar).filter().isPresent()));
    }

    @Override
    public ItemStack assemble(CraftingInput input) {
        ItemStack jar = jar(input).copyWithCount(1);
        SpiceJarItem.setContents(jar, PantryContents.EMPTY);
        if (SpiceJarItem.label(jar) != null) SpiceJarItem.setLabel(jar, PantryLabel.BLANK);
        return jar;
    }

    @Override
    public RecipeSerializer<EmptyJarRecipe> getSerializer() {
        return PCRecipeSerializers.EMPTY_JAR.get();
    }
}
