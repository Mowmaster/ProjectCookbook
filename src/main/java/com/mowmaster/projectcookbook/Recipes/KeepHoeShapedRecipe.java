package com.mowmaster.projectcookbook.Recipes;

import com.mojang.serialization.MapCodec;
import com.mowmaster.projectcookbook.Farming.CookbookHoeItem;
import com.mowmaster.projectcookbook.Registry.PCRecipeSerializers;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.RecipeBookCategory;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * A shaped recipe that gives back the Cookbook hoe used in it (crop sticks, breeder sticks): the hoe is a tool here,
 * not an ingredient. Wraps a vanilla ShapedRecipe, so its JSON is "minecraft:crafting_shaped"'s apart from the type.
 */
public class KeepHoeShapedRecipe implements CraftingRecipe {
    public static final MapCodec<KeepHoeShapedRecipe> MAP_CODEC = ShapedRecipe.MAP_CODEC.xmap(KeepHoeShapedRecipe::new, KeepHoeShapedRecipe::inner);
    public static final StreamCodec<RegistryFriendlyByteBuf, KeepHoeShapedRecipe> STREAM_CODEC = ShapedRecipe.STREAM_CODEC.map(KeepHoeShapedRecipe::new, KeepHoeShapedRecipe::inner);

    private final ShapedRecipe inner;

    public KeepHoeShapedRecipe(ShapedRecipe inner) {
        this.inner = inner;
    }

    public ShapedRecipe inner() {
        return inner;
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return inner.matches(input, level);
    }

    @Override
    public ItemStack assemble(CraftingInput input) {
        return inner.assemble(input);
    }

    @Override
    public NonNullList<ItemStack> getRemainingItems(CraftingInput input) {
        NonNullList<ItemStack> remaining = CraftingRecipe.defaultCraftingReminder(input);
        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (stack.getItem() instanceof CookbookHoeItem) remaining.set(i, stack.copyWithCount(1));
        }
        return remaining;
    }

    @Override
    public RecipeSerializer<? extends CraftingRecipe> getSerializer() {
        return PCRecipeSerializers.KEEP_HOE_SHAPED.get();
    }

    @Override
    public CraftingBookCategory category() {
        return inner.category();
    }

    @Override
    public boolean showNotification() {
        return inner.showNotification();
    }

    @Override
    public String group() {
        return inner.group();
    }

    @Override
    public PlacementInfo placementInfo() {
        return inner.placementInfo();
    }

    @Override
    public RecipeBookCategory recipeBookCategory() {
        return inner.recipeBookCategory();
    }

    @Override
    public List<RecipeDisplay> display() {
        return inner.display();
    }
}
