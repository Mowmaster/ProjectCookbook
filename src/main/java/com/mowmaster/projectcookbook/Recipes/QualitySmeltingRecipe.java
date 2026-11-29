package com.mowmaster.projectcookbook.Recipes;

import com.mowmaster.projectcookbook.Food.Freshness;
import com.mowmaster.projectcookbook.Quality.QualityHelper;
import com.mowmaster.projectcookbook.Registry.PCRecipeSerializers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SingleRecipeInput;

/** A SmeltingRecipe whose result keeps the input's quality (vanilla stations neither raise nor lower it). Same JSON as the vanilla recipe apart from the type. */
public class QualitySmeltingRecipe extends SmeltingRecipe {
    public QualitySmeltingRecipe(CommonInfo commonInfo, CookingBookInfo bookInfo, Ingredient input, ItemStackTemplate result, float experience, int cookingTime) {
        super(commonInfo, bookInfo, input, result, experience, cookingTime);
    }

    @Override
    public ItemStack assemble(SingleRecipeInput input) {
        // Hot foods come out fresh; the warm timer starts once they leave the furnace (Food/Freshness).
        return Freshness.markCooked(QualityHelper.copyLevel(input.item(), super.assemble(input)));
    }

    // SmeltingRecipe declares RecipeSerializer<SmeltingRecipe>; ours makes QualitySmeltingRecipe instances, which are SmeltingRecipes.
    @Override
    @SuppressWarnings("unchecked")
    public RecipeSerializer<SmeltingRecipe> getSerializer() {
        return (RecipeSerializer<SmeltingRecipe>) (RecipeSerializer<?>) PCRecipeSerializers.QUALITY_SMELTING.get();
    }
}
