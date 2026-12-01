package com.mowmaster.projectcookbook.PCDataGeneration;

import com.mowmaster.projectcookbook.Items.FirstDraftItemRegistry;
import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Plating.PlateTier;
import com.mowmaster.projectcookbook.Registry.PCBlocks;
import com.mowmaster.projectcookbook.Registry.PCButchery;
import com.mowmaster.projectcookbook.Registry.PCCooking;
import com.mowmaster.projectcookbook.Registry.PCHusbandry;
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
import net.minecraft.tags.ItemTags;
import net.minecraft.data.recipes.SmithingTransformRecipeBuilder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.TagKey;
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

        plates();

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

    private void plates() {
        Item trencher = PCBlocks.PLATE_ITEMS.get(PlateTier.TRENCHER).get();
        Item wood = PCBlocks.PLATE_ITEMS.get(PlateTier.WOOD).get();
        Item terracotta = PCBlocks.PLATE_ITEMS.get(PlateTier.TERRACOTTA).get();
        Item porcelain = PCBlocks.PLATE_ITEMS.get(PlateTier.PORCELAIN).get();
        Item copper = PCBlocks.PLATE_ITEMS.get(PlateTier.COPPER).get();
        Item iron = PCBlocks.PLATE_ITEMS.get(PlateTier.IRON).get();
        Item gold = PCBlocks.PLATE_ITEMS.get(PlateTier.GOLD).get();
        Item netherite = PCBlocks.PLATE_ITEMS.get(PlateTier.NETHERITE).get();

        // Trenchers: a loaf of bread sliced into two edible plates
        shapeless(RecipeCategory.FOOD, trencher, 2)
                .requires(Items.BREAD)
                .unlockedBy(getHasName(Items.BREAD), has(Items.BREAD))
                .save(output, PCReferences.MODID + ".trencher_from_bread");
        shapeless(RecipeCategory.FOOD, trencher, 2)
                .requires(FirstDraftItemRegistry.FIRSTDRAFT_BREAD_SOURDOUGH.get())
                .unlockedBy(getHasName(FirstDraftItemRegistry.FIRSTDRAFT_BREAD_SOURDOUGH.get()), has(FirstDraftItemRegistry.FIRSTDRAFT_BREAD_SOURDOUGH.get()))
                .save(output, PCReferences.MODID + ".trencher_from_sourdough");

        shapeless(RecipeCategory.MISC, wood, 3)
                .requires(ItemTags.WOODEN_SLABS)
                .requires(ItemTags.WOODEN_SLABS)
                .unlockedBy("has_wooden_slab", has(ItemTags.WOODEN_SLABS))
                .save(output, PCReferences.MODID + ".plate_wood");

        // Fired plates: shape the clay, then smelt it
        shapeless(RecipeCategory.MISC, PCBlocks.UNFIRED_CLAY_PLATE.get(), 1)
                .requires(Items.CLAY_BALL)
                .requires(Items.CLAY_BALL)
                .unlockedBy(getHasName(Items.CLAY_BALL), has(Items.CLAY_BALL))
                .save(output, PCReferences.MODID + ".unfired_clay_plate");
        SimpleCookingRecipeBuilder.smelting(Ingredient.of(PCBlocks.UNFIRED_CLAY_PLATE.get()), RecipeCategory.MISC, CookingBookCategory.MISC, terracotta, 0.1f, 200)
                .unlockedBy(getHasName(PCBlocks.UNFIRED_CLAY_PLATE.get()), has(PCBlocks.UNFIRED_CLAY_PLATE.get()))
                .save(output, PCReferences.MODID + ".plate_terracotta");

        // Porcelain: clay with bone ash and quartz
        shapeless(RecipeCategory.MISC, PCBlocks.UNFIRED_PORCELAIN_PLATE.get(), 1)
                .requires(Items.CLAY_BALL)
                .requires(Items.BONE_MEAL)
                .requires(Items.QUARTZ)
                .unlockedBy(getHasName(Items.QUARTZ), has(Items.QUARTZ))
                .save(output, PCReferences.MODID + ".unfired_porcelain_plate");
        SimpleCookingRecipeBuilder.smelting(Ingredient.of(PCBlocks.UNFIRED_PORCELAIN_PLATE.get()), RecipeCategory.MISC, CookingBookCategory.MISC, porcelain, 0.2f, 200)
                .unlockedBy(getHasName(PCBlocks.UNFIRED_PORCELAIN_PLATE.get()), has(PCBlocks.UNFIRED_PORCELAIN_PLATE.get()))
                .save(output, PCReferences.MODID + ".plate_porcelain");

        metalPlate(copper, Items.COPPER_INGOT);
        metalPlate(iron, Items.IRON_INGOT);
        metalPlate(gold, Items.GOLD_INGOT);
        // Netherite: upgrade a gold plate at the smithing table
        netheriteSmithing(gold, RecipeCategory.MISC, netherite);

        shapeless(RecipeCategory.TOOLS, PCBlocks.SILVERWARE.get(), 1)
                .requires(Items.IRON_NUGGET)
                .requires(Items.IRON_NUGGET)
                .requires(Items.STICK)
                .unlockedBy(getHasName(Items.IRON_NUGGET), has(Items.IRON_NUGGET))
                .save(output, PCReferences.MODID + ".silverware");

        kitchen();
        husbandry();
        butchery();

        shapeless(RecipeCategory.MISC, PCBlocks.SERVING_DISH_ITEM.get(), 1)
                .requires(Items.TERRACOTTA)
                .requires(Items.CLAY_BALL)
                .unlockedBy(getHasName(Items.TERRACOTTA), has(Items.TERRACOTTA))
                .save(output, PCReferences.MODID + ".serving_dish");
    }

    private void kitchen() {
        shapeless(RecipeCategory.MISC, PCCooking.STOVE_ITEM.get(), 1)
                .requires(Items.FURNACE)
                .requires(Items.IRON_INGOT)
                .requires(Items.IRON_INGOT)
                .unlockedBy(getHasName(Items.FURNACE), has(Items.FURNACE))
                .save(output, PCReferences.MODID + ".stove");
        shapeless(RecipeCategory.TOOLS, PCCooking.FRYING_PAN.get(), 1)
                .requires(Items.IRON_INGOT)
                .requires(Items.IRON_INGOT)
                .requires(Items.STICK)
                .unlockedBy(getHasName(Items.IRON_INGOT), has(Items.IRON_INGOT))
                .save(output, PCReferences.MODID + ".frying_pan");
        shapeless(RecipeCategory.TOOLS, PCCooking.COOKING_POT.get(), 1)
                .requires(Items.IRON_INGOT)
                .requires(Items.IRON_INGOT)
                .requires(Items.IRON_INGOT)
                .requires(Items.BOWL)
                .unlockedBy(getHasName(Items.IRON_INGOT), has(Items.IRON_INGOT))
                .save(output, PCReferences.MODID + ".cooking_pot");
        shapeless(RecipeCategory.MISC, PCCooking.CUTTING_BOARD_ITEM.get(), 1)
                .requires(ItemTags.WOODEN_SLABS)
                .requires(Items.STICK)
                .unlockedBy("has_wooden_slab", has(ItemTags.WOODEN_SLABS))
                .save(output, PCReferences.MODID + ".cutting_board");
        shapeless(RecipeCategory.TOOLS, PCCooking.KITCHEN_KNIFE.get(), 1)
                .requires(Items.IRON_INGOT)
                .requires(Items.STICK)
                .unlockedBy(getHasName(Items.IRON_INGOT), has(Items.IRON_INGOT))
                .save(output, PCReferences.MODID + ".kitchen_knife");
    }

    private void husbandry() {
        shapeless(RecipeCategory.MISC, PCHusbandry.ANIMAL_TAG.get(), 4)
                .requires(Items.IRON_NUGGET)
                .requires(Items.PAPER)
                .requires(Items.LEATHER)
                .unlockedBy(getHasName(Items.LEATHER), has(Items.LEATHER))
                .save(output, PCReferences.MODID + ".animal_tag");
        shapeless(RecipeCategory.MISC, PCHusbandry.GUIDE_TO_ANIMAL_HUSBANDRY.get(), 1)
                .requires(Items.BOOK)
                .requires(Items.WHEAT)
                .unlockedBy(getHasName(Items.BOOK), has(Items.BOOK))
                .save(output, PCReferences.MODID + ".guide_to_animal_husbandry");
        shapeless(RecipeCategory.FOOD, PCHusbandry.FATTENING_GRAIN_MIX.get(), 4)
                .requires(Items.WHEAT)
                .requires(Items.WHEAT)
                .requires(Items.BEETROOT)
                .requires(Items.SUGAR)
                .unlockedBy(getHasName(Items.WHEAT), has(Items.WHEAT))
                .save(output, PCReferences.MODID + ".fattening_grain_mix");
        shapeless(RecipeCategory.FOOD, PCHusbandry.HOG_SLOP.get(), 4)
                .requires(Items.POTATO)
                .requires(Items.CARROT)
                .requires(Items.BEETROOT)
                .requires(Items.WHEAT)
                .unlockedBy(getHasName(Items.POTATO), has(Items.POTATO))
                .save(output, PCReferences.MODID + ".hog_slop");
        shapeless(RecipeCategory.FOOD, PCHusbandry.POULTRY_MASH.get(), 4)
                .requires(Items.WHEAT_SEEDS)
                .requires(Items.WHEAT_SEEDS)
                .requires(Items.MELON_SEEDS)
                .requires(Items.BONE_MEAL)
                .unlockedBy(getHasName(Items.WHEAT_SEEDS), has(Items.WHEAT_SEEDS))
                .save(output, PCReferences.MODID + ".poultry_mash");
    }

    private void butcherKnife(Item knife, TagKey<Item> material, Item unlockedBy) {
        shapeless(RecipeCategory.COMBAT, knife, 1)
                .requires(material)
                .requires(material)
                .requires(Items.STICK)
                .unlockedBy(getHasName(unlockedBy), has(material))
                .save(output, PCReferences.MODID + "." + BuiltInRegistries.ITEM.getKey(knife).getPath());
    }

    private void butchery() {
        // Butcher's knives: two of the tier's tool material and a stick; netherite is an upgrade of the iron knife
        butcherKnife(PCButchery.BUTCHER_KNIFE_WOOD.get(), ItemTags.WOODEN_TOOL_MATERIALS, Items.OAK_PLANKS);
        butcherKnife(PCButchery.BUTCHER_KNIFE_STONE.get(), ItemTags.STONE_TOOL_MATERIALS, Items.COBBLESTONE);
        butcherKnife(PCButchery.BUTCHER_KNIFE_COPPER.get(), ItemTags.COPPER_TOOL_MATERIALS, Items.COPPER_INGOT);
        butcherKnife(PCButchery.BUTCHER_KNIFE_IRON.get(), ItemTags.IRON_TOOL_MATERIALS, Items.IRON_INGOT);
        butcherKnife(PCButchery.BUTCHER_KNIFE_GOLD.get(), ItemTags.GOLD_TOOL_MATERIALS, Items.GOLD_INGOT);
        SmithingTransformRecipeBuilder.smithing(Ingredient.of(Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE), Ingredient.of(PCButchery.BUTCHER_KNIFE_IRON.get()),
                        tag(ItemTags.NETHERITE_TOOL_MATERIALS), RecipeCategory.COMBAT, PCButchery.BUTCHER_KNIFE_NETHERITE.get())
                .unlocks(getHasName(Items.NETHERITE_INGOT), has(Items.NETHERITE_INGOT))
                .save(output, PCReferences.MODID + ".butcher_knife_netherite_smithing");
        shapeless(RecipeCategory.MISC, PCButchery.GUIDE_TO_BUTCHERING.get(), 1)
                .requires(Items.BOOK)
                .requires(Items.BONE)
                .unlockedBy(getHasName(Items.BOOK), has(Items.BOOK))
                .save(output, PCReferences.MODID + ".guide_to_butchering");
        shapeless(RecipeCategory.MISC, PCButchery.MEAT_HOOK_ITEM.get(), 1)
                .requires(Items.IRON_INGOT)
                .requires(Items.IRON_CHAIN)
                .unlockedBy(getHasName(Items.IRON_CHAIN), has(Items.IRON_CHAIN))
                .save(output, PCReferences.MODID + ".meat_hook");
        shapeless(RecipeCategory.MISC, PCButchery.CURING_RACK_ITEM.get(), 1)
                .requires(Items.STICK)
                .requires(Items.STICK)
                .requires(Items.STICK)
                .requires(Items.STRING)
                .requires(Items.STRING)
                .unlockedBy(getHasName(Items.STRING), has(Items.STRING))
                .save(output, PCReferences.MODID + ".curing_rack");
        shapeless(RecipeCategory.MISC, PCButchery.BLOOD_BASIN_ITEM.get(), 1)
                .requires(Items.IRON_INGOT)
                .requires(Items.IRON_INGOT)
                .requires(Items.BOWL)
                .unlockedBy(getHasName(Items.IRON_INGOT), has(Items.IRON_INGOT))
                .save(output, PCReferences.MODID + ".blood_basin");
    }

    private void metalPlate(Item plate, Item ingot) {
        shapeless(RecipeCategory.MISC, plate, 1)
                .requires(ingot)
                .requires(ingot)
                .unlockedBy(getHasName(ingot), has(ingot))
                .save(output, PCReferences.MODID + "." + getItemName(plate));
    }
}
