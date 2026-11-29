package com.mowmaster.projectcookbook.Recipes;

import com.mowmaster.projectcookbook.Food.Freshness;
import com.mowmaster.projectcookbook.Quality.QualityHelper;
import com.mowmaster.projectcookbook.Registry.PCRecipeSerializers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.CampfireCookingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SingleRecipeInput;

/** A CampfireCookingRecipe whose result keeps the input's quality (vanilla stations neither raise nor lower it). Same JSON as the vanilla recipe apart from the type. */
public class QualityCampfireRecipe extends CampfireCookingRecipe {
    public QualityCampfireRecipe(CommonInfo commonInfo, CookingBookInfo bookInfo, Ingredient input, ItemStackTemplate result, float experience, int cookingTime) {
        super(commonInfo, bookInfo, input, result, experience, cookingTime);
    }

    @Override
    public ItemStack assemble(SingleRecipeInput input) {
        // Hot foods come out fresh; the warm timer starts once they leave the furnace (Food/Freshness).
        return Freshness.markCooked(QualityHelper.copyLevel(input.item(), super.assemble(input)));
    }

    // CampfireCookingRecipe declares RecipeSerializer<CampfireCookingRecipe>; ours makes QualityCampfireRecipe instances, which are CampfireCookingRecipes.
    @Override
    @SuppressWarnings("unchecked")
    public RecipeSerializer<CampfireCookingRecipe> getSerializer() {
        return (RecipeSerializer<CampfireCookingRecipe>) (RecipeSerializer<?>) PCRecipeSerializers.QUALITY_CAMPFIRE.get();
    }
}
