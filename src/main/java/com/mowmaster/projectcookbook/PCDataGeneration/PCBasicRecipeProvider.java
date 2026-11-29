package com.mowmaster.projectcookbook.PCDataGeneration;

import com.mowmaster.projectcookbook.Items.FirstDraftItemRegistry;
import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Recipes.QualityCampfireRecipe;
import com.mowmaster.projectcookbook.Recipes.QualitySmeltingRecipe;
import com.mowmaster.projectcookbook.Recipes.QualitySmokingRecipe;
import net.minecraft.advancements.Advancement;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.MultiRegistryBootstrap;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.SimpleCookingRecipeBuilder;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.ItemLike;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.crafting.DataComponentIngredient;

import java.util.List;

public class PCBasicRecipeProvider extends RecipeProvider {


    protected PCBasicRecipeProvider(BootstrapContext<Recipe<?>> recipeOutput, BootstrapContext<Advancement> advancementOutput) {
        super(recipeOutput, advancementOutput);
    }

    public static MultiRegistryBootstrap create()
    {
        return RecipeProvider.asBootstrap(PCBasicRecipeProvider::new);
    }

    @Override
    protected void buildRecipes() {

        // Quality recipes: their results get a quality from the inputs (QualityHelper). quality = QualityRecipeOutput.wrap(output)
        RecipeOutput quality = QualityRecipeOutput.wrap(output);

        // Bread keeps the dough's quality
        SimpleCookingRecipeBuilder.generic(Ingredient.of(FirstDraftItemRegistry.FIRSTDRAFT_DOUGH_SOURDOUGH_PRIMITIVE.get()), RecipeCategory.FOOD, CookingBookCategory.FOOD,
                        FirstDraftItemRegistry.FIRSTDRAFT_BREAD_SOURDOUGH.get(), 0.1f, 400, QualitySmeltingRecipe::new)
                .unlockedBy(getHasName(FirstDraftItemRegistry.FIRSTDRAFT_DOUGH_SOURDOUGH_PRIMITIVE.get()), has(FirstDraftItemRegistry.FIRSTDRAFT_DOUGH_SOURDOUGH_PRIMITIVE.get()))
                .save(output, "bread_sourdough_from_smelting_dough_sourdough");

        // Vanilla meat, fish and potato cooking, replaced (same ids) so cooked food keeps the raw ingredient's quality
        vanillaQualityCooking(Items.BEEF, Items.COOKED_BEEF);
        vanillaQualityCooking(Items.PORKCHOP, Items.COOKED_PORKCHOP);
        vanillaQualityCooking(Items.CHICKEN, Items.COOKED_CHICKEN);
        vanillaQualityCooking(Items.MUTTON, Items.COOKED_MUTTON);
        vanillaQualityCooking(Items.RABBIT, Items.COOKED_RABBIT);
        vanillaQualityCooking(Items.COD, Items.COOKED_COD);
        vanillaQualityCooking(Items.SALMON, Items.COOKED_SALMON);
        vanillaQualityCooking(Items.POTATO, Items.BAKED_POTATO);
        oreSmelting(List.of(FirstDraftItemRegistry.FIRSTDRAFT_WATER), RecipeCategory.FOOD, CookingBookCategory.FOOD, FirstDraftItemRegistry.FIRSTDRAFT_SALT.get(),0.1f,100, PCReferences.MODID);

        shapeless(RecipeCategory.FOOD, FirstDraftItemRegistry.FIRSTDRAFT_MORTAR_AND_PESTLE.get(),1)
                .requires(Items.STICK)
                .requires(Items.BOWL)
                .unlockedBy(getHasName(Items.BOWL), has(Items.BOWL))
                .save(output, PCReferences.MODID+".mortar_and_pestle");
        shapeless(RecipeCategory.FOOD, FirstDraftItemRegistry.STONE_MORTAR_AND_PESTLE.get(),1)
                .requires(Items.SMOOTH_STONE)
                .requires(Items.COBBLESTONE)
                .unlockedBy(getHasName(FirstDraftItemRegistry.FIRSTDRAFT_MORTAR_AND_PESTLE.get()), has(FirstDraftItemRegistry.FIRSTDRAFT_MORTAR_AND_PESTLE.get()))
                .save(output, PCReferences.MODID+".stone_mortar_and_pestle");
        shapeless(RecipeCategory.FOOD, FirstDraftItemRegistry.FIRSTDRAFT_WATER.get(),8)
                .requires(Items.WATER_BUCKET)
                .unlockedBy(getHasName(Items.WATER_BUCKET), has(Items.WATER_BUCKET))
                .save(output, PCReferences.MODID+".simple_water_from_bucket");
        Ingredient waterBottleIngredient = DataComponentIngredient.of(Items.POTION.canFitInsideContainerItems(), DataComponents.POTION_CONTENTS, new PotionContents(Potions.WATER));
        shapeless(RecipeCategory.FOOD, FirstDraftItemRegistry.FIRSTDRAFT_WATER.get(),2)
                .requires(waterBottleIngredient)
                .unlockedBy(getHasName(Items.GLASS_BOTTLE), has(Items.GLASS_BOTTLE))
                .save(output,PCReferences.MODID+".simple_water_from_waterbottle");
        shapeless(RecipeCategory.FOOD, FirstDraftItemRegistry.FIRSTDRAFT_FLOUR_WHEAT_WHOLE.get(),1)
                .requires(FirstDraftItemRegistry.FIRSTDRAFT_MORTAR_AND_PESTLE.get())
                .requires(Items.WHEAT)
                .unlockedBy(getHasName(Items.WHEAT), has(Items.WHEAT))
                .save(quality,PCReferences.MODID+".mnp_wheat_to_whole_wheat");
        shapeless(RecipeCategory.FOOD, FirstDraftItemRegistry.FIRSTDRAFT_FLOUR_WHEAT_WHOLE.get(),1)
                .requires(FirstDraftItemRegistry.STONE_MORTAR_AND_PESTLE.get())
                .requires(Items.WHEAT)
                .unlockedBy(getHasName(FirstDraftItemRegistry.STONE_MORTAR_AND_PESTLE.get()), has(FirstDraftItemRegistry.STONE_MORTAR_AND_PESTLE.get()))
                .save(quality,PCReferences.MODID+".stone_mnp_wheat_to_whole_wheat");
        shapeless(RecipeCategory.FOOD, FirstDraftItemRegistry.FIRSTDRAFT_TOOL_YEAST_PRIMITIVE.get(),1)
                .requires(FirstDraftItemRegistry.FIRSTDRAFT_FLOUR_WHEAT_WHOLE.get())
                .requires(FirstDraftItemRegistry.FIRSTDRAFT_WATER.get())
                .requires(Items.GLASS_BOTTLE)
                .unlockedBy(getHasName(FirstDraftItemRegistry.FIRSTDRAFT_FLOUR_WHEAT_WHOLE.get()), has(FirstDraftItemRegistry.FIRSTDRAFT_FLOUR_WHEAT_WHOLE.get()))
                .save(output,PCReferences.MODID+".tool_prim_yeast");
        shapeless(RecipeCategory.FOOD, FirstDraftItemRegistry.FIRSTDRAFT_TOOL_YEAST_PRIMITIVE.get(),1)
                .requires(FirstDraftItemRegistry.FIRSTDRAFT_FLOUR_WHEAT_WHOLE.get())
                .requires(FirstDraftItemRegistry.FIRSTDRAFT_TOOL_YEAST_PRIMITIVE.get())
                .requires(Items.GLASS_BOTTLE)
                .unlockedBy(getHasName(FirstDraftItemRegistry.FIRSTDRAFT_TOOL_YEAST_PRIMITIVE.get()), has(FirstDraftItemRegistry.FIRSTDRAFT_TOOL_YEAST_PRIMITIVE.get()))
                .save(output,PCReferences.MODID+".recharge_tool_yeast");
        shapeless(RecipeCategory.FOOD, FirstDraftItemRegistry.FIRSTDRAFT_YEAST_PRIMITIVE.get(),1)
                .requires(FirstDraftItemRegistry.FIRSTDRAFT_TOOL_YEAST_PRIMITIVE.get())
                .unlockedBy(getHasName(FirstDraftItemRegistry.FIRSTDRAFT_TOOL_YEAST_PRIMITIVE.get()), has(FirstDraftItemRegistry.FIRSTDRAFT_TOOL_YEAST_PRIMITIVE.get()))
                .save(quality,PCReferences.MODID+".primitive_yeast");
        shapeless(RecipeCategory.FOOD, FirstDraftItemRegistry.FIRSTDRAFT_DOUGH_SOURDOUGH_PRIMITIVE.get(),1)
                .requires(FirstDraftItemRegistry.FIRSTDRAFT_WATER.get())
                .requires(FirstDraftItemRegistry.FIRSTDRAFT_YEAST_PRIMITIVE.get())
                .requires(FirstDraftItemRegistry.FIRSTDRAFT_SALT.get())
                .requires(Items.SUGAR)
                .requires(FirstDraftItemRegistry.FIRSTDRAFT_FLOUR_WHEAT_WHOLE.get())
                .unlockedBy(getHasName(Items.WHEAT), has(Items.WHEAT))
                .save(quality,PCReferences.MODID+".dough_one");
        shapeless(RecipeCategory.FOOD, FirstDraftItemRegistry.FIRSTDRAFT_DOUGH_SOURDOUGH_PRIMITIVE.get(),2)
                .requires(FirstDraftItemRegistry.FIRSTDRAFT_WATER.get())
                .requires(FirstDraftItemRegistry.FIRSTDRAFT_YEAST_PRIMITIVE.get())
                .requires(FirstDraftItemRegistry.FIRSTDRAFT_SALT.get())
                .requires(Items.SUGAR)
                .requires(FirstDraftItemRegistry.FIRSTDRAFT_FLOUR_WHEAT_WHOLE.get())
                .requires(FirstDraftItemRegistry.FIRSTDRAFT_FLOUR_WHEAT_WHOLE.get())
                .unlockedBy(getHasName(Items.WHEAT), has(Items.WHEAT))
                .save(quality,PCReferences.MODID+".dough_two");
        shapeless(RecipeCategory.FOOD, FirstDraftItemRegistry.FIRSTDRAFT_DOUGH_SOURDOUGH_PRIMITIVE.get(),3)
                .requires(FirstDraftItemRegistry.FIRSTDRAFT_WATER.get())
                .requires(FirstDraftItemRegistry.FIRSTDRAFT_YEAST_PRIMITIVE.get())
                .requires(FirstDraftItemRegistry.FIRSTDRAFT_SALT.get())
                .requires(Items.SUGAR)
                .requires(FirstDraftItemRegistry.FIRSTDRAFT_FLOUR_WHEAT_WHOLE.get())
                .requires(FirstDraftItemRegistry.FIRSTDRAFT_FLOUR_WHEAT_WHOLE.get())
                .requires(FirstDraftItemRegistry.FIRSTDRAFT_FLOUR_WHEAT_WHOLE.get())
                .unlockedBy(getHasName(Items.WHEAT), has(Items.WHEAT))
                .save(quality,PCReferences.MODID+".dough_three");
        shapeless(RecipeCategory.FOOD, FirstDraftItemRegistry.FIRSTDRAFT_DOUGH_SOURDOUGH_PRIMITIVE.get(),4)
                .requires(FirstDraftItemRegistry.FIRSTDRAFT_WATER.get())
                .requires(FirstDraftItemRegistry.FIRSTDRAFT_YEAST_PRIMITIVE.get())
                .requires(FirstDraftItemRegistry.FIRSTDRAFT_SALT.get())
                .requires(Items.SUGAR)
                .requires(FirstDraftItemRegistry.FIRSTDRAFT_FLOUR_WHEAT_WHOLE.get())
                .requires(FirstDraftItemRegistry.FIRSTDRAFT_FLOUR_WHEAT_WHOLE.get())
                .requires(FirstDraftItemRegistry.FIRSTDRAFT_FLOUR_WHEAT_WHOLE.get())
                .requires(FirstDraftItemRegistry.FIRSTDRAFT_FLOUR_WHEAT_WHOLE.get())
                .unlockedBy(getHasName(Items.WHEAT), has(Items.WHEAT))
                .save(quality,PCReferences.MODID+".dough_four");
        shapeless(RecipeCategory.FOOD, FirstDraftItemRegistry.FIRSTDRAFT_DOUGH_SOURDOUGH_PRIMITIVE.get(),5)
                .requires(FirstDraftItemRegistry.FIRSTDRAFT_WATER.get())
                .requires(FirstDraftItemRegistry.FIRSTDRAFT_YEAST_PRIMITIVE.get())
                .requires(FirstDraftItemRegistry.FIRSTDRAFT_SALT.get())
                .requires(Items.SUGAR)
                .requires(FirstDraftItemRegistry.FIRSTDRAFT_FLOUR_WHEAT_WHOLE.get())
                .requires(FirstDraftItemRegistry.FIRSTDRAFT_FLOUR_WHEAT_WHOLE.get())
                .requires(FirstDraftItemRegistry.FIRSTDRAFT_FLOUR_WHEAT_WHOLE.get())
                .requires(FirstDraftItemRegistry.FIRSTDRAFT_FLOUR_WHEAT_WHOLE.get())
                .requires(FirstDraftItemRegistry.FIRSTDRAFT_FLOUR_WHEAT_WHOLE.get())
                .unlockedBy(getHasName(Items.WHEAT), has(Items.WHEAT))
                .save(quality,PCReferences.MODID+".dough_five");



    }

    /** Furnace, smoker and campfire recipes with vanilla's ids, times and experience, as quality recipes. */
    private void vanillaQualityCooking(Item raw, Item cooked) {
        String name = getItemName(cooked);
        // The furnace recipe's id is the default one (the result's id), which save(output, name) refuses
        SimpleCookingRecipeBuilder.generic(Ingredient.of(raw), RecipeCategory.FOOD, CookingBookCategory.FOOD, cooked, 0.35f, 200, QualitySmeltingRecipe::new)
                .unlockedBy(getHasName(raw), has(raw))
                .save(output);
        SimpleCookingRecipeBuilder.generic(Ingredient.of(raw), RecipeCategory.FOOD, CookingBookCategory.FOOD, cooked, 0.35f, 100, QualitySmokingRecipe::new)
                .unlockedBy(getHasName(raw), has(raw))
                .save(output, name + "_from_smoking");
        SimpleCookingRecipeBuilder.generic(Ingredient.of(raw), RecipeCategory.FOOD, CookingBookCategory.FOOD, cooked, 0.35f, 600, QualityCampfireRecipe::new)
                .unlockedBy(getHasName(raw), has(raw))
                .save(output, name + "_from_campfire_cooking");
    }
}
