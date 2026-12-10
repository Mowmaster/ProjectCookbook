package com.mowmaster.projectcookbook.PCDataGeneration;

import java.util.Map;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.resources.ResourceKey;
import net.minecraft.core.component.predicates.PotionsPredicate;
import net.minecraft.world.item.crafting.PotionIngredient;
import net.minecraft.world.item.crafting.BrewingRecipe;
import com.mowmaster.projectcookbook.Cooking.CookwareType;
import com.mowmaster.projectcookbook.Cooking.CookwareMaterial;
import com.mowmaster.projectcookbook.Items.FirstDraftItemRegistry;
import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Plating.PlateTier;
import com.mowmaster.projectcookbook.Registry.PCBlocks;
import com.mowmaster.projectcookbook.Registry.PCButchery;
import com.mowmaster.projectcookbook.Registry.PCCooking;
import com.mowmaster.projectcookbook.Registry.PCHusbandry;
import com.mowmaster.projectcookbook.Registry.PCFarming;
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
        farming();
        butchery();

        shapeless(RecipeCategory.MISC, PCBlocks.SERVING_DISH_ITEM.get(), 1)
                .requires(Items.TERRACOTTA)
                .requires(Items.CLAY_BALL)
                .unlockedBy(getHasName(Items.TERRACOTTA), has(Items.TERRACOTTA))
                .save(output, PCReferences.MODID + ".serving_dish");
    }

    private void kitchen() {
        shapeless(RecipeCategory.FOOD, PCCooking.COOKING_OIL.get(), 1)
                .requires(Items.GLASS_BOTTLE)
                .requires(Tags.Items.SEEDS).requires(Tags.Items.SEEDS).requires(Tags.Items.SEEDS)
                .unlockedBy("has_seeds", has(Tags.Items.SEEDS))
                .save(output, PCReferences.MODID + ".cooking_oil");
        stations();
        cookware();
        fuels();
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
        knives();
    }

    /**
     * Knives: the vanilla wooden sword, then each tier ringed with 8 of its material; netherite at a smithing table.
     * Chef's knives: the wooden knife, then the same path.
     */
    private void knives() {
        shapeless(RecipeCategory.TOOLS, com.mowmaster.projectcookbook.Registry.PCForaging.KNIFE_WOOD.get(), 1)
                .requires(Items.WOODEN_SWORD)
                .unlockedBy(getHasName(Items.WOODEN_SWORD), has(Items.WOODEN_SWORD))
                .save(output, PCReferences.MODID + ".knife_wood");
        shapeless(RecipeCategory.TOOLS, PCCooking.CHEF_KNIFE_WOOD.get(), 1)
                .requires(com.mowmaster.projectcookbook.Registry.PCForaging.KNIFE_WOOD.get())
                .unlockedBy(getHasName(com.mowmaster.projectcookbook.Registry.PCForaging.KNIFE_WOOD.get()), has(com.mowmaster.projectcookbook.Registry.PCForaging.KNIFE_WOOD.get()))
                .save(output, PCReferences.MODID + ".knife_chefs_wood");
        tieredPath(com.mowmaster.projectcookbook.Registry.PCForaging.knives().stream().map(knife -> (Item) knife.get()).toList());
        tieredPath(PCCooking.chefKnives().stream().map(knife -> knife.get()).toList());
    }

    /** Wood, stone, copper, iron, gold, netherite: each tier ringed with 8 of its material, netherite a smithing upgrade of gold. */
    private void tieredPath(List<Item> tiers) {
        ringedHoe(tiers.get(1), tiers.get(0), Items.COBBLESTONE);
        ringedHoe(tiers.get(2), tiers.get(1), Items.COPPER_INGOT);
        ringedHoe(tiers.get(3), tiers.get(2), Items.IRON_INGOT);
        ringedHoe(tiers.get(4), tiers.get(3), Items.GOLD_INGOT);
        SmithingTransformRecipeBuilder.smithing(Ingredient.of(Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE), Ingredient.of(tiers.get(4)),
                        tag(ItemTags.NETHERITE_TOOL_MATERIALS), RecipeCategory.TOOLS, tiers.get(5))
                .unlocks(getHasName(Items.NETHERITE_INGOT), has(Items.NETHERITE_INGOT))
                .save(output, PCReferences.MODID + "." + BuiltInRegistries.ITEM.getKey(tiers.get(5)).getPath() + "_smithing");
    }

    /** Stoves, ovens and oven/warmers: each tier builds on the one before. */
    private void stations() {
        shapeless(RecipeCategory.MISC, PCCooking.STOVE_POOR_ITEM.get(), 1)
                .requires(Items.BRICK).requires(Items.BRICK).requires(Items.BRICK).requires(Items.BRICK).requires(Items.BRICK).requires(Items.BRICK)
                .requires(ItemTags.STONE_TOOL_MATERIALS).requires(ItemTags.STONE_TOOL_MATERIALS)
                .requires(Items.IRON_BARS)
                .unlockedBy(getHasName(Items.BRICK), has(Items.BRICK))
                .save(output, PCReferences.MODID + ".stove_poor");
        // The smoker firebox: a brick stove with a flue (an iron ingot) and a door (an iron trapdoor)
        shapeless(RecipeCategory.MISC, com.mowmaster.projectcookbook.Registry.PCSmoking.SMOKER_FIREBOX_ITEM.get(), 1)
                .requires(PCCooking.STOVE_POOR_ITEM.get()).requires(Items.IRON_INGOT).requires(Items.IRON_TRAPDOOR)
                .unlockedBy(getHasName(PCCooking.STOVE_POOR_ITEM.get()), has(PCCooking.STOVE_POOR_ITEM.get()))
                .save(output, PCReferences.MODID + ".smoker_firebox");
        // Pantry: measuring spoons (iron nuggets and a stick) and cups (iron ingots and a nugget), spice jars (glass and a wooden lid)
        tool(com.mowmaster.projectcookbook.Registry.PCPantry.MEASURING_SPOON_SM.get(), Items.IRON_NUGGET, 1, true);
        tool(com.mowmaster.projectcookbook.Registry.PCPantry.MEASURING_SPOON_LG.get(), Items.IRON_NUGGET, 2, true);
        tool(com.mowmaster.projectcookbook.Registry.PCPantry.MEASURING_CUP_SM.get(), Items.IRON_INGOT, 1, false);
        tool(com.mowmaster.projectcookbook.Registry.PCPantry.MEASURING_CUP_MD.get(), Items.IRON_INGOT, 2, false);
        tool(com.mowmaster.projectcookbook.Registry.PCPantry.MEASURING_CUP_LG.get(), Items.IRON_INGOT, 3, false);
        shapeless(RecipeCategory.MISC, com.mowmaster.projectcookbook.Registry.PCPantry.SPICE_JAR_SM.get(), 2)
                .requires(Items.GLASS).requires(ItemTags.WOODEN_BUTTONS)
                .unlockedBy(getHasName(Items.GLASS), has(Items.GLASS))
                .save(output, PCReferences.MODID + ".spice_jar_sm");
        shapeless(RecipeCategory.MISC, com.mowmaster.projectcookbook.Registry.PCPantry.SPICE_JAR_LG.get(), 1)
                .requires(Items.GLASS).requires(Items.GLASS).requires(ItemTags.WOODEN_SLABS)
                .unlockedBy(getHasName(Items.GLASS), has(Items.GLASS))
                .save(output, PCReferences.MODID + ".spice_jar_lg");
        // Spice racks (sticks and slabs), the storage canister (bricks), storage bags (wool and string; the large one
        // a small bag wrapped in wool)
        shaped(RecipeCategory.DECORATIONS, com.mowmaster.projectcookbook.Registry.PCPantry.SPICE_RACK_SM_ITEM.get())
                .pattern("SLS").pattern("SLS").define('S', Items.STICK).define('L', ItemTags.WOODEN_SLABS)
                .unlockedBy(getHasName(com.mowmaster.projectcookbook.Registry.PCPantry.SPICE_JAR_SM.get()), has(com.mowmaster.projectcookbook.Registry.PCPantry.SPICE_JAR_SM.get()))
                .save(output, PCReferences.MODID + ".spice_rack_sm");
        shaped(RecipeCategory.DECORATIONS, com.mowmaster.projectcookbook.Registry.PCPantry.SPICE_RACK_LG_ITEM.get())
                .pattern("S S").pattern("SLS").define('S', Items.STICK).define('L', ItemTags.WOODEN_SLABS)
                .unlockedBy(getHasName(com.mowmaster.projectcookbook.Registry.PCPantry.SPICE_JAR_LG.get()), has(com.mowmaster.projectcookbook.Registry.PCPantry.SPICE_JAR_LG.get()))
                .save(output, PCReferences.MODID + ".spice_rack_lg");
        shaped(RecipeCategory.DECORATIONS, com.mowmaster.projectcookbook.Registry.PCPantry.STORAGE_CANISTER_SM_ITEM.get())
                .pattern("B B").pattern("BBB").define('B', Items.BRICK)
                .unlockedBy(getHasName(Items.BRICK), has(Items.BRICK))
                .save(output, PCReferences.MODID + ".storage_canister_sm");
        shaped(RecipeCategory.DECORATIONS, com.mowmaster.projectcookbook.Registry.PCPantry.STORAGE_BAG_SM_ITEM.get())
                .pattern("S S").pattern("W W").pattern("WWW").define('S', Items.STRING).define('W', ItemTags.WOOL)
                .unlockedBy(getHasName(Items.STRING), has(Items.STRING))
                .save(output, PCReferences.MODID + ".storage_bag_sm");
        shaped(RecipeCategory.DECORATIONS, com.mowmaster.projectcookbook.Registry.PCPantry.STORAGE_BAG_LG_ITEM.get())
                .pattern("WWW").pattern("WBW").pattern("WWW").define('W', ItemTags.WOOL).define('B', com.mowmaster.projectcookbook.Registry.PCPantry.STORAGE_BAG_SM_ITEM.get())
                .unlockedBy(getHasName(com.mowmaster.projectcookbook.Registry.PCPantry.STORAGE_BAG_SM_ITEM.get()), has(com.mowmaster.projectcookbook.Registry.PCPantry.STORAGE_BAG_SM_ITEM.get()))
                .save(output, PCReferences.MODID + ".storage_bag_lg");
        // Kitchen furniture: a cabinet (planks round a chest), a counter (a cabinet's base with a stone top)
        shaped(RecipeCategory.DECORATIONS, com.mowmaster.projectcookbook.Registry.PCPantry.CABINET_ITEM.get())
                .pattern("PPP").pattern("PCP").pattern("PPP").define('P', ItemTags.PLANKS).define('C', Items.CHEST)
                .unlockedBy(getHasName(Items.CHEST), has(Items.CHEST))
                .save(output, PCReferences.MODID + ".cabinet");
        shaped(RecipeCategory.DECORATIONS, com.mowmaster.projectcookbook.Registry.PCPantry.COUNTER_ITEM.get())
                .pattern("SSS").pattern("PCP").pattern("PPP").define('S', Items.SMOOTH_STONE_SLAB).define('P', ItemTags.PLANKS).define('C', Items.CHEST)
                .unlockedBy(getHasName(Items.CHEST), has(Items.CHEST))
                .save(output, PCReferences.MODID + ".counter");
        // The mixing bowl: a bowl and a stick to stir with, on planks
        shaped(RecipeCategory.MISC, PCCooking.MIXING_BOWL_ITEM.get())
                .pattern(" S ").pattern("PBP").define('S', Items.STICK).define('P', ItemTags.PLANKS).define('B', Items.BOWL)
                .unlockedBy(getHasName(Items.BOWL), has(Items.BOWL))
                .save(output, PCReferences.MODID + ".mixing_bowl");
        // The cookbook: a book and a bowl
        shapeless(RecipeCategory.MISC, PCCooking.COOKBOOK.get(), 1)
                .requires(Items.BOOK).requires(Items.BOWL)
                .unlockedBy(getHasName(Items.BOOK), has(Items.BOOK))
                .save(output, PCReferences.MODID + ".cookbook");
        // The quern: a stick handle on two smooth stone millstones, on a cobblestone base
        shaped(RecipeCategory.DECORATIONS, com.mowmaster.projectcookbook.Registry.PCPantry.QUERN_ITEM.get())
                .pattern(" K ").pattern("SSS").pattern("CCC").define('K', Items.STICK).define('S', Items.SMOOTH_STONE_SLAB).define('C', Items.COBBLESTONE)
                .unlockedBy(getHasName(Items.WHEAT), has(Items.WHEAT))
                .save(output, PCReferences.MODID + ".quern");
        // The Preserver's Notebook (preserving and fermenting): a book and a glass bottle
        shapeless(RecipeCategory.TOOLS, com.mowmaster.projectcookbook.Registry.PCPreserving.PRESERVERS_NOTEBOOK.get(), 1)
                .requires(Items.BOOK).requires(Items.GLASS_BOTTLE)
                .unlockedBy(getHasName(Items.BOOK), has(Items.BOOK))
                .save(output, PCReferences.MODID + ".preservers_notebook");
        // The smoker box: an iron pot; smoking chains: an iron chain each; smoking hooks: a chain and an iron nugget hook
        shaped(RecipeCategory.MISC, com.mowmaster.projectcookbook.Registry.PCSmoking.SMOKER_BOX_ITEM.get())
                .pattern("I I").pattern("III")
                .define('I', Items.IRON_INGOT)
                .unlockedBy(getHasName(com.mowmaster.projectcookbook.Registry.PCSmoking.SMOKER_FIREBOX_ITEM.get()), has(com.mowmaster.projectcookbook.Registry.PCSmoking.SMOKER_FIREBOX_ITEM.get()))
                .save(output, PCReferences.MODID + ".smoker_box");
        shapeless(RecipeCategory.MISC, com.mowmaster.projectcookbook.Registry.PCSmoking.SMOKING_CHAIN_ITEM.get(), 1)
                .requires(Items.IRON_CHAIN)
                .unlockedBy(getHasName(Items.IRON_CHAIN), has(Items.IRON_CHAIN))
                .save(output, PCReferences.MODID + ".smoking_chain");
        shapeless(RecipeCategory.MISC, com.mowmaster.projectcookbook.Registry.PCSmoking.SMOKING_HOOK_ITEM.get(), 1)
                .requires(Items.IRON_CHAIN).requires(Items.IRON_NUGGET)
                .unlockedBy(getHasName(Items.IRON_CHAIN), has(Items.IRON_CHAIN))
                .save(output, PCReferences.MODID + ".smoking_hook");
        shapeless(RecipeCategory.MISC, PCCooking.OVEN_POOR_ITEM.get(), 1)
                .requires(Items.BRICK).requires(Items.BRICK).requires(Items.BRICK).requires(Items.BRICK).requires(Items.BRICK).requires(Items.BRICK)
                .requires(ItemTags.STONE_TOOL_MATERIALS).requires(ItemTags.STONE_TOOL_MATERIALS)
                .requires(Items.IRON_INGOT)
                .unlockedBy(getHasName(PCCooking.STOVE_POOR_ITEM.get()), has(PCCooking.STOVE_POOR_ITEM.get()))
                .save(output, PCReferences.MODID + ".oven_poor");
        shapeless(RecipeCategory.MISC, PCCooking.STOVE_COMMON_ITEM.get(), 1)
                .requires(Items.IRON_INGOT).requires(Items.IRON_INGOT).requires(Items.IRON_INGOT).requires(Items.IRON_INGOT).requires(Items.IRON_INGOT).requires(Items.IRON_INGOT)
                .requires(Items.IRON_BARS)
                .requires(Items.FURNACE)
                .unlockedBy(getHasName(Items.FURNACE), has(Items.FURNACE))
                .save(output, PCReferences.MODID + ".stove_common");
        shapeless(RecipeCategory.MISC, PCCooking.OVEN_WARMER_COMMON_ITEM.get(), 1)
                .requires(Items.IRON_INGOT).requires(Items.IRON_INGOT).requires(Items.IRON_INGOT).requires(Items.IRON_INGOT).requires(Items.IRON_INGOT).requires(Items.IRON_INGOT)
                .requires(Items.IRON_BARS)
                .requires(Items.IRON_TRAPDOOR)
                .unlockedBy(getHasName(PCCooking.STOVE_COMMON_ITEM.get()), has(PCCooking.STOVE_COMMON_ITEM.get()))
                .save(output, PCReferences.MODID + ".oven_warmer_common");
        shapeless(RecipeCategory.MISC, PCCooking.STOVE_FINE_ITEM.get(), 1)
                .requires(PCCooking.STOVE_COMMON_ITEM.get())
                .requires(Items.COPPER_INGOT).requires(Items.COPPER_INGOT)
                .requires(Items.GOLD_INGOT).requires(Items.GOLD_INGOT)
                .requires(Items.REDSTONE)
                .unlockedBy(getHasName(PCCooking.STOVE_COMMON_ITEM.get()), has(PCCooking.STOVE_COMMON_ITEM.get()))
                .save(output, PCReferences.MODID + ".stove_fine");
        shapeless(RecipeCategory.MISC, PCCooking.OVEN_WARMER_FINE_ITEM.get(), 1)
                .requires(PCCooking.OVEN_WARMER_COMMON_ITEM.get())
                .requires(Items.COPPER_INGOT).requires(Items.COPPER_INGOT)
                .requires(Items.GOLD_INGOT).requires(Items.GOLD_INGOT)
                .unlockedBy(getHasName(PCCooking.STOVE_FINE_ITEM.get()), has(PCCooking.STOVE_FINE_ITEM.get()))
                .save(output, PCReferences.MODID + ".oven_warmer_fine");
        shapeless(RecipeCategory.MISC, PCCooking.STOVE_EXQUISITE_ITEM.get(), 1)
                .requires(PCCooking.STOVE_FINE_ITEM.get())
                .requires(Items.DIAMOND)
                .requires(Items.LIGHTNING_ROD.weathering().unaffected())
                .requires(Items.GOLD_INGOT).requires(Items.GOLD_INGOT)
                .unlockedBy(getHasName(PCCooking.STOVE_FINE_ITEM.get()), has(PCCooking.STOVE_FINE_ITEM.get()))
                .save(output, PCReferences.MODID + ".stove_exquisite");
        shapeless(RecipeCategory.MISC, PCCooking.OVEN_WARMER_EXQUISITE_ITEM.get(), 1)
                .requires(PCCooking.OVEN_WARMER_FINE_ITEM.get())
                .requires(Items.DIAMOND)
                .requires(Items.GOLD_INGOT).requires(Items.GOLD_INGOT)
                .unlockedBy(getHasName(PCCooking.STOVE_EXQUISITE_ITEM.get()), has(PCCooking.STOVE_EXQUISITE_ITEM.get()))
                .save(output, PCReferences.MODID + ".oven_warmer_exquisite");
    }

    /** Pans: 2 of the material and a stick. Pots: 3 and a bowl. Stock pots: a pot of the same material and 3 more. Netherite: smithing upgrades of iron. */
    private void cookware() {
        Map<CookwareMaterial, TagKey<Item>> materials = Map.of(
                CookwareMaterial.STONE, ItemTags.STONE_TOOL_MATERIALS,
                CookwareMaterial.COPPER, ItemTags.COPPER_TOOL_MATERIALS,
                CookwareMaterial.IRON, ItemTags.IRON_TOOL_MATERIALS,
                CookwareMaterial.GOLD, ItemTags.GOLD_TOOL_MATERIALS);
        for (Map.Entry<CookwareMaterial, TagKey<Item>> entry : materials.entrySet()) {
            CookwareMaterial material = entry.getKey();
            TagKey<Item> tag = entry.getValue();
            Item pan = PCCooking.cookware(CookwareType.PAN, material).get();
            Item pot = PCCooking.cookware(CookwareType.POT, material).get();
            Item stock = PCCooking.cookware(CookwareType.STOCK_POT, material).get();
            shapeless(RecipeCategory.TOOLS, pan, 1)
                    .requires(tag).requires(tag).requires(Items.STICK)
                    .unlockedBy("has_material", has(tag))
                    .save(output, PCReferences.MODID + "." + BuiltInRegistries.ITEM.getKey(pan).getPath());
            shapeless(RecipeCategory.TOOLS, pot, 1)
                    .requires(tag).requires(tag).requires(tag).requires(Items.BOWL)
                    .unlockedBy("has_material", has(tag))
                    .save(output, PCReferences.MODID + "." + BuiltInRegistries.ITEM.getKey(pot).getPath());
            shapeless(RecipeCategory.TOOLS, stock, 1)
                    .requires(pot).requires(tag).requires(tag).requires(tag)
                    .unlockedBy(getHasName(pot), has(pot))
                    .save(output, PCReferences.MODID + "." + BuiltInRegistries.ITEM.getKey(stock).getPath());
        }
        for (CookwareType type : CookwareType.values()) {
            Item iron = PCCooking.cookware(type, CookwareMaterial.IRON).get();
            Item netherite = PCCooking.cookware(type, CookwareMaterial.NETHERITE).get();
            SmithingTransformRecipeBuilder.smithing(Ingredient.of(Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE), Ingredient.of(iron),
                            tag(ItemTags.NETHERITE_TOOL_MATERIALS), RecipeCategory.TOOLS, netherite)
                    .unlocks(getHasName(Items.NETHERITE_INGOT), has(Items.NETHERITE_INGOT))
                    .save(output, PCReferences.MODID + "." + BuiltInRegistries.ITEM.getKey(netherite).getPath() + "_smithing");
        }
    }

    /**
     * Brewing for the fine and exquisite stoves' fuels: syn gas (a block of coal into a water bottle), red water
     * (redstone into a water bottle; replaces vanilla's mundane potion from a drinkable water bottle) and bottled
     * lightning (copper into red water).
     */
    private void fuels() {
        PotionIngredient water = PotionIngredient.of(Items.POTION, PotionsPredicate.ofPotion(Potions.WATER));
        brewing(Identifier.fromNamespaceAndPath(PCReferences.MODID, "brewing/syn_gas"),
                water, PotionIngredient.of(Items.COAL_BLOCK), PCCooking.SYN_GAS.get());
        brewing(Identifier.withDefaultNamespace("brewing/potion_water_redstone"),
                water, PotionIngredient.of(Items.REDSTONE), PCCooking.RED_WATER.get());
        brewing(Identifier.fromNamespaceAndPath(PCReferences.MODID, "brewing/bottled_lightning"),
                PotionIngredient.of(PCCooking.RED_WATER.get()), PotionIngredient.of(Items.COPPER_INGOT), PCCooking.BOTTLED_LIGHTNING.get());
    }

    private void brewing(Identifier id, PotionIngredient input, PotionIngredient reagent, Item result) {
        output.accept(ResourceKey.create(Registries.RECIPE, id), new BrewingRecipe(input, reagent, new ItemStackTemplate(result)), null);
    }

    private void farming() {
        shapeless(RecipeCategory.MISC, PCFarming.GUIDE_TO_FARMING.get(), 1)
                .requires(Items.BOOK)
                .requires(Tags.Items.SEEDS)
                .unlockedBy(getHasName(Items.BOOK), has(Items.BOOK))
                .save(output, PCReferences.MODID + ".guide_to_farming");
        // Cookbook hoes: the vanilla wooden hoe, then each tier ringed with 8 of its material; netherite at a smithing table
        shapeless(RecipeCategory.TOOLS, PCFarming.HOE_WOOD.get(), 1)
                .requires(Items.WOODEN_HOE)
                .unlockedBy(getHasName(Items.WOODEN_HOE), has(Items.WOODEN_HOE))
                .save(output, PCReferences.MODID + ".hoe_wood");
        ringedHoe(PCFarming.HOE_STONE.get(), PCFarming.HOE_WOOD.get(), Items.COBBLESTONE);
        ringedHoe(PCFarming.HOE_COPPER.get(), PCFarming.HOE_STONE.get(), Items.COPPER_INGOT);
        ringedHoe(PCFarming.HOE_IRON.get(), PCFarming.HOE_COPPER.get(), Items.IRON_INGOT);
        ringedHoe(PCFarming.HOE_GOLD.get(), PCFarming.HOE_IRON.get(), Items.GOLD_INGOT);
        SmithingTransformRecipeBuilder.smithing(Ingredient.of(Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE), Ingredient.of(PCFarming.HOE_GOLD.get()),
                        tag(ItemTags.NETHERITE_TOOL_MATERIALS), RecipeCategory.TOOLS, PCFarming.HOE_NETHERITE.get())
                .unlocks(getHasName(Items.NETHERITE_INGOT), has(Items.NETHERITE_INGOT))
                .save(output, PCReferences.MODID + ".hoe_netherite_smithing");
        // Cookbook axes: the vanilla wooden axe, then each tier ringed with 8 of its material; netherite at a smithing table
        shapeless(RecipeCategory.TOOLS, com.mowmaster.projectcookbook.Registry.PCArborist.AXE_WOOD.get(), 1)
                .requires(Items.WOODEN_AXE)
                .unlockedBy(getHasName(Items.WOODEN_AXE), has(Items.WOODEN_AXE))
                .save(output, PCReferences.MODID + ".axe_wood");
        ringedHoe(com.mowmaster.projectcookbook.Registry.PCArborist.AXE_STONE.get(), com.mowmaster.projectcookbook.Registry.PCArborist.AXE_WOOD.get(), Items.COBBLESTONE);
        ringedHoe(com.mowmaster.projectcookbook.Registry.PCArborist.AXE_COPPER.get(), com.mowmaster.projectcookbook.Registry.PCArborist.AXE_STONE.get(), Items.COPPER_INGOT);
        ringedHoe(com.mowmaster.projectcookbook.Registry.PCArborist.AXE_IRON.get(), com.mowmaster.projectcookbook.Registry.PCArborist.AXE_COPPER.get(), Items.IRON_INGOT);
        ringedHoe(com.mowmaster.projectcookbook.Registry.PCArborist.AXE_GOLD.get(), com.mowmaster.projectcookbook.Registry.PCArborist.AXE_IRON.get(), Items.GOLD_INGOT);
        SmithingTransformRecipeBuilder.smithing(Ingredient.of(Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE), Ingredient.of(com.mowmaster.projectcookbook.Registry.PCArborist.AXE_GOLD.get()),
                        tag(ItemTags.NETHERITE_TOOL_MATERIALS), RecipeCategory.TOOLS, com.mowmaster.projectcookbook.Registry.PCArborist.AXE_NETHERITE.get())
                .unlocks(getHasName(Items.NETHERITE_INGOT), has(Items.NETHERITE_INGOT))
                .save(output, PCReferences.MODID + ".axe_netherite_smithing");
        // Our trees: wood from logs, and planks from any of their logs or wood
        for (com.mowmaster.projectcookbook.Registry.PCTrees.Tree tree : com.mowmaster.projectcookbook.Registry.PCTrees.TREES) {
            woodFromLogs(tree.logWood().get(), tree.log().get());
            woodFromLogs(tree.strippedWood().get(), tree.strippedLog().get());
            shapeless(RecipeCategory.BUILDING_BLOCKS, tree.planks().get(), 4)
                    .requires(Ingredient.of(tree.log().get(), tree.strippedLog().get(), tree.logWood().get(), tree.strippedWood().get()))
                    .group("planks")
                    .unlockedBy(getHasName(tree.log().get()), has(tree.log().get()))
                    .save(output, PCReferences.MODID + "." + tree.name() + "_planks");
        }
        // Brewing: fermenting jar (glass and a wooden slab), yeast log (a log and a mushroom), hydrometer, filter cloth
        shapeless(RecipeCategory.MISC, com.mowmaster.projectcookbook.Registry.PCBrewing.FERMENTING_JAR_ITEM.get(), 1)
                .requires(Items.GLASS).requires(Items.GLASS).requires(Items.GLASS).requires(Items.GLASS).requires(ItemTags.WOODEN_SLABS)
                .unlockedBy(getHasName(Items.GLASS), has(Items.GLASS))
                .save(output, PCReferences.MODID + ".fermenting_jar");
        // Bee smokers: a stick nozzle on leather bellows in a wooden box, then each tier ringed with 8 of its material; netherite at a smithing table
        shaped(RecipeCategory.TOOLS, com.mowmaster.projectcookbook.Registry.PCApiarist.SMOKER_WOODEN.get())
                .pattern(" S ").pattern("PLP").pattern("PPP")
                .define('S', Items.STICK).define('L', Items.LEATHER).define('P', ItemTags.PLANKS)
                .unlockedBy(getHasName(Items.LEATHER), has(Items.LEATHER))
                .save(output, PCReferences.MODID + ".smoker_wooden");
        ringedHoe(com.mowmaster.projectcookbook.Registry.PCApiarist.SMOKER_STONE.get(), com.mowmaster.projectcookbook.Registry.PCApiarist.SMOKER_WOODEN.get(), Items.COBBLESTONE);
        ringedHoe(com.mowmaster.projectcookbook.Registry.PCApiarist.SMOKER_COPPER.get(), com.mowmaster.projectcookbook.Registry.PCApiarist.SMOKER_STONE.get(), Items.COPPER_INGOT);
        ringedHoe(com.mowmaster.projectcookbook.Registry.PCApiarist.SMOKER_IRON.get(), com.mowmaster.projectcookbook.Registry.PCApiarist.SMOKER_COPPER.get(), Items.IRON_INGOT);
        ringedHoe(com.mowmaster.projectcookbook.Registry.PCApiarist.SMOKER_GOLD.get(), com.mowmaster.projectcookbook.Registry.PCApiarist.SMOKER_IRON.get(), Items.GOLD_INGOT);
        SmithingTransformRecipeBuilder.smithing(Ingredient.of(Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE), Ingredient.of(com.mowmaster.projectcookbook.Registry.PCApiarist.SMOKER_GOLD.get()),
                        tag(ItemTags.NETHERITE_TOOL_MATERIALS), RecipeCategory.TOOLS, com.mowmaster.projectcookbook.Registry.PCApiarist.SMOKER_NETHERITE.get())
                .unlocks(getHasName(Items.NETHERITE_INGOT), has(Items.NETHERITE_INGOT))
                .save(output, PCReferences.MODID + ".smoker_netherite_smithing");
        shaped(RecipeCategory.MISC, com.mowmaster.projectcookbook.Registry.PCApiarist.APIARY_ITEM.get())
                .pattern("PHP").pattern("H H").pattern("PHP")
                .define('P', ItemTags.PLANKS).define('H', Items.HONEYCOMB)
                .unlockedBy(getHasName(Items.HONEYCOMB), has(Items.HONEYCOMB))
                .save(output, PCReferences.MODID + ".apiary");
        // Dairy: the press (planks, sticks and a piston for the screw), the dairy
        // thermometer; lassi (yogurt and sugar) and ayran (yogurt and salt), each with a glass bottle (wheels are waxed by
        // a special recipe in data/projectcookbook/recipe, as is the churn: a cask and a stick, of the cask's wood)
        shaped(RecipeCategory.MISC, com.mowmaster.projectcookbook.Registry.PCDairy.CHEESE_PRESS_ITEM.get())
                .pattern("SXS").pattern("S S").pattern("PPP")
                .define('S', Items.STICK).define('X', Items.PISTON).define('P', ItemTags.PLANKS)
                .unlockedBy(getHasName(com.mowmaster.projectcookbook.Registry.PCDairy.CURDS.get()), has(com.mowmaster.projectcookbook.Registry.PCDairy.CURDS.get()))
                .save(output, PCReferences.MODID + ".cheese_press");
        shapeless(RecipeCategory.TOOLS, com.mowmaster.projectcookbook.Registry.PCDairy.DAIRY_THERMOMETER.get(), 1)
                .requires(Items.GLASS_PANE).requires(Items.REDSTONE).requires(Items.IRON_NUGGET)
                .unlockedBy(getHasName(Items.MILK_BUCKET), has(Items.MILK_BUCKET))
                .save(output, PCReferences.MODID + ".dairy_thermometer");
        // Blue mould: bread and a brown mushroom (left to mould), or crumbled blue cheese (a wheel is made blue by a special
        // recipe in data/projectcookbook/recipe, or on the set-down wheel)
        shapeless(RecipeCategory.MISC, com.mowmaster.projectcookbook.Registry.PCDairy.BLUE_MOULD.get(), 1)
                .requires(Items.BREAD).requires(Items.BROWN_MUSHROOM)
                .unlockedBy(getHasName(com.mowmaster.projectcookbook.Registry.PCDairy.CURDS.get()), has(com.mowmaster.projectcookbook.Registry.PCDairy.CURDS.get()))
                .save(output, PCReferences.MODID + ".blue_mould");
        shapeless(RecipeCategory.MISC, com.mowmaster.projectcookbook.Registry.PCDairy.BLUE_MOULD.get(), 2)
                .requires(com.mowmaster.projectcookbook.Registry.PCDairy.BLUE_CHEESE_WEDGE.get())
                .unlockedBy(getHasName(com.mowmaster.projectcookbook.Registry.PCDairy.BLUE_CHEESE_WEDGE.get()), has(com.mowmaster.projectcookbook.Registry.PCDairy.BLUE_CHEESE_WEDGE.get()))
                .save(output, PCReferences.MODID + ".blue_mould_from_cheese");
        shapeless(RecipeCategory.FOOD, com.mowmaster.projectcookbook.Registry.PCDairy.LASSI.get(), 1)
                .requires(com.mowmaster.projectcookbook.Registry.PCDairy.YOGURT.get()).requires(Items.SUGAR).requires(Items.GLASS_BOTTLE)
                .unlockedBy(getHasName(com.mowmaster.projectcookbook.Registry.PCDairy.YOGURT.get()), has(com.mowmaster.projectcookbook.Registry.PCDairy.YOGURT.get()))
                .save(output, PCReferences.MODID + ".lassi");
        shapeless(RecipeCategory.FOOD, com.mowmaster.projectcookbook.Registry.PCDairy.AYRAN.get(), 1)
                .requires(com.mowmaster.projectcookbook.Registry.PCDairy.YOGURT.get()).requires(FirstDraftItemRegistry.FIRSTDRAFT_SALT.get()).requires(Items.GLASS_BOTTLE)
                .unlockedBy(getHasName(com.mowmaster.projectcookbook.Registry.PCDairy.YOGURT.get()), has(com.mowmaster.projectcookbook.Registry.PCDairy.YOGURT.get()))
                .save(output, PCReferences.MODID + ".ayran");
        // Aquaculture: fish nets (string), the landing net, fish food (a protein, a vegetable and a grain: item tags
        // projectcookbook:fish_food/*), fish pellets
        shaped(RecipeCategory.MISC, com.mowmaster.projectcookbook.Registry.PCAquaculture.FISH_NET_ITEM.get(), 8)
                .pattern("SSS").pattern("SSS")
                .define('S', Items.STRING)
                .unlockedBy(getHasName(Items.STRING), has(Items.STRING))
                .save(output, PCReferences.MODID + ".fish_net");
        shaped(RecipeCategory.TOOLS, com.mowmaster.projectcookbook.Registry.PCAquaculture.LANDING_NET.get())
                .pattern(" NN").pattern(" NN").pattern("S  ")
                .define('N', com.mowmaster.projectcookbook.Registry.PCAquaculture.FISH_NET_ITEM.get()).define('S', Items.STICK)
                .unlockedBy(getHasName(com.mowmaster.projectcookbook.Registry.PCAquaculture.FISH_NET_ITEM.get()), has(com.mowmaster.projectcookbook.Registry.PCAquaculture.FISH_NET_ITEM.get()))
                .save(output, PCReferences.MODID + ".landing_net");
        shapeless(RecipeCategory.MISC, com.mowmaster.projectcookbook.Registry.PCAquaculture.FISH_FOOD.get(), 8)
                .requires(TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(PCReferences.MODID, "fish_food/protein")))
                .requires(TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(PCReferences.MODID, "fish_food/vegetable")))
                .requires(TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(PCReferences.MODID, "fish_food/grain")))
                .unlockedBy(getHasName(Items.COD), has(Items.COD))
                .save(output, PCReferences.MODID + ".fish_food");
        shapeless(RecipeCategory.MISC, com.mowmaster.projectcookbook.Registry.PCAquaculture.FISH_PELLETS.get(), 4)
                .requires(com.mowmaster.projectcookbook.Registry.PCAquaculture.FISH_FOOD.get(), 4).requires(Items.BONE_MEAL)
                .unlockedBy(getHasName(com.mowmaster.projectcookbook.Registry.PCAquaculture.FISH_FOOD.get()), has(com.mowmaster.projectcookbook.Registry.PCAquaculture.FISH_FOOD.get()))
                .save(output, PCReferences.MODID + ".fish_pellets");
        // Fishing rods: bamboo and string, then each tier ringed with 8 of its material; netherite at a smithing table.
        // Tackle box: planks round an iron ingot and a chest
        shaped(RecipeCategory.TOOLS, com.mowmaster.projectcookbook.Registry.PCAquaculture.rod(com.mowmaster.projectcookbook.Aquaculture.Fishing.RodTier.BAMBOO).get())
                .pattern("  B").pattern(" BS").pattern("B S")
                .define('B', Items.BAMBOO).define('S', Items.STRING)
                .unlockedBy(getHasName(Items.BAMBOO), has(Items.BAMBOO))
                .save(output, PCReferences.MODID + ".bamboo_fishing_rod");
        ringedHoe(com.mowmaster.projectcookbook.Registry.PCAquaculture.rod(com.mowmaster.projectcookbook.Aquaculture.Fishing.RodTier.COPPER).get(), com.mowmaster.projectcookbook.Registry.PCAquaculture.rod(com.mowmaster.projectcookbook.Aquaculture.Fishing.RodTier.BAMBOO).get(), Items.COPPER_INGOT);
        ringedHoe(com.mowmaster.projectcookbook.Registry.PCAquaculture.rod(com.mowmaster.projectcookbook.Aquaculture.Fishing.RodTier.IRON).get(), com.mowmaster.projectcookbook.Registry.PCAquaculture.rod(com.mowmaster.projectcookbook.Aquaculture.Fishing.RodTier.COPPER).get(), Items.IRON_INGOT);
        ringedHoe(com.mowmaster.projectcookbook.Registry.PCAquaculture.rod(com.mowmaster.projectcookbook.Aquaculture.Fishing.RodTier.GOLD).get(), com.mowmaster.projectcookbook.Registry.PCAquaculture.rod(com.mowmaster.projectcookbook.Aquaculture.Fishing.RodTier.IRON).get(), Items.GOLD_INGOT);
        SmithingTransformRecipeBuilder.smithing(Ingredient.of(Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE), Ingredient.of(com.mowmaster.projectcookbook.Registry.PCAquaculture.rod(com.mowmaster.projectcookbook.Aquaculture.Fishing.RodTier.GOLD).get()),
                        tag(ItemTags.NETHERITE_TOOL_MATERIALS), RecipeCategory.TOOLS, com.mowmaster.projectcookbook.Registry.PCAquaculture.rod(com.mowmaster.projectcookbook.Aquaculture.Fishing.RodTier.NETHERITE).get())
                .unlocks(getHasName(Items.NETHERITE_INGOT), has(Items.NETHERITE_INGOT))
                .save(output, PCReferences.MODID + ".netherite_fishing_rod_smithing");
        shaped(RecipeCategory.TOOLS, com.mowmaster.projectcookbook.Registry.PCAquaculture.TACKLE_BOX.get())
                .pattern("PIP").pattern("PCP").pattern("PPP")
                .define('P', ItemTags.PLANKS).define('I', Items.IRON_INGOT).define('C', Items.CHEST)
                .unlockedBy(getHasName(Items.FISHING_ROD), has(Items.FISHING_ROD))
                .save(output, PCReferences.MODID + ".tackle_box");
        // From the sea: kelp salad (kelp dressed with any vinegar, in a bowl), seaweed snacks (dried kelp, salt and oil)
        shapeless(RecipeCategory.FOOD, com.mowmaster.projectcookbook.Registry.PCAquaculture.KELP_SALAD.get(), 1)
                .requires(Items.KELP).requires(Items.KELP).requires(com.mowmaster.projectcookbook.Registry.PCFermenting.VINEGAR.get()).requires(Items.BOWL)
                .unlockedBy(getHasName(Items.KELP), has(Items.KELP))
                .save(output, PCReferences.MODID + ".kelp_salad");
        shapeless(RecipeCategory.FOOD, com.mowmaster.projectcookbook.Registry.PCAquaculture.SEAWEED_SNACKS.get(), 4)
                .requires(Items.DRIED_KELP).requires(Items.DRIED_KELP).requires(Items.DRIED_KELP)
                .requires(FirstDraftItemRegistry.FIRSTDRAFT_SALT.get()).requires(PCCooking.COOKING_OIL.get())
                .unlockedBy(getHasName(Items.DRIED_KELP), has(Items.DRIED_KELP))
                .save(output, PCReferences.MODID + ".seaweed_snacks");
        // Bottles and labels
        shapeless(RecipeCategory.MISC, com.mowmaster.projectcookbook.Registry.PCBrewing.TALL_BOTTLE.get(), 1)
                .requires(Items.GLASS_BOTTLE).requires(Items.GLASS)
                .unlockedBy(getHasName(Items.GLASS_BOTTLE), has(Items.GLASS_BOTTLE))
                .save(output, PCReferences.MODID + ".tall_bottle");
        shapeless(RecipeCategory.MISC, com.mowmaster.projectcookbook.Registry.PCBrewing.FLASK.get(), 1)
                .requires(Items.GLASS_BOTTLE).requires(Items.GLASS_PANE)
                .unlockedBy(getHasName(Items.GLASS_BOTTLE), has(Items.GLASS_BOTTLE))
                .save(output, PCReferences.MODID + ".flask");
        shapeless(RecipeCategory.MISC, com.mowmaster.projectcookbook.Registry.PCBrewing.JUG.get(), 1)
                .requires(Items.GLASS_BOTTLE).requires(Items.GLASS).requires(Items.GLASS)
                .unlockedBy(getHasName(Items.GLASS_BOTTLE), has(Items.GLASS_BOTTLE))
                .save(output, PCReferences.MODID + ".jug");
        // Glasses, from glass panes: two each
        glassRecipe(com.mowmaster.projectcookbook.Registry.PCBrewing.GLASS_ROCKS.get(), "P P", "PPP");
        glassRecipe(com.mowmaster.projectcookbook.Registry.PCBrewing.GLASS_HIGHBALL.get(), "P P", "P P", "PPP");
        glassRecipe(com.mowmaster.projectcookbook.Registry.PCBrewing.GLASS_WINE_WHITE.get(), "P P", " P ", " P ");
        glassRecipe(com.mowmaster.projectcookbook.Registry.PCBrewing.GLASS_WINE_RED.get(), "P P", "P P", " P ");
        shapeless(RecipeCategory.MISC, com.mowmaster.projectcookbook.Registry.PCBrewing.BOTTLE_LABEL.get(), 4)
                .requires(Items.PAPER).requires(Items.SLIME_BALL)
                .unlockedBy(getHasName(Items.PAPER), has(Items.PAPER))
                .save(output, PCReferences.MODID + ".bottle_label");
        shapeless(RecipeCategory.MISC, com.mowmaster.projectcookbook.Registry.PCBrewing.BOTTLE_LABEL.get(), 4)
                .requires(Items.PAPER).requires(Items.HONEY_BOTTLE)
                .unlockedBy(getHasName(Items.PAPER), has(Items.PAPER))
                .save(output, PCReferences.MODID + ".bottle_label_from_honey");
        shaped(RecipeCategory.MISC, com.mowmaster.projectcookbook.Registry.PCBrewing.ALCOHOL_STILL_ITEM.get(), 1)
                .pattern(" C ").pattern("CBC").pattern("III")
                .define('C', Items.COPPER_INGOT).define('B', Items.BUCKET).define('I', Items.IRON_INGOT)
                .unlockedBy(getHasName(Items.COPPER_INGOT), has(Items.COPPER_INGOT))
                .save(output, PCReferences.MODID + ".alcohol_still");
        shaped(RecipeCategory.MISC, com.mowmaster.projectcookbook.Registry.PCBrewing.CLAY_JAR_ITEM.get(), 1)
                .pattern(" C ").pattern("C C").pattern("CCC")
                .define('C', Items.CLAY_BALL)
                .unlockedBy(getHasName(Items.CLAY_BALL), has(Items.CLAY_BALL))
                .save(output, PCReferences.MODID + ".clay_jar");
        shapeless(RecipeCategory.MISC, com.mowmaster.projectcookbook.Registry.PCBrewing.YEAST_LOG.get(), 1)
                .requires(ItemTags.LOGS).requires(Ingredient.of(Items.BROWN_MUSHROOM, Items.RED_MUSHROOM))
                .unlockedBy("has_mushroom", has(Items.BROWN_MUSHROOM))
                .save(output, PCReferences.MODID + ".yeast_log");
        shapeless(RecipeCategory.TOOLS, com.mowmaster.projectcookbook.Registry.PCBrewing.HYDROMETER.get(), 1)
                .requires(Items.GLASS_BOTTLE).requires(Items.IRON_NUGGET).requires(Items.PAPER)
                .unlockedBy(getHasName(Items.GLASS_BOTTLE), has(Items.GLASS_BOTTLE))
                .save(output, PCReferences.MODID + ".hydrometer");
        shapeless(RecipeCategory.MISC, com.mowmaster.projectcookbook.Registry.PCBrewing.FILTER_CLOTH.get(), 2)
                .requires(Items.STRING).requires(Items.STRING).requires(Items.STRING)
                .unlockedBy(getHasName(Items.STRING), has(Items.STRING))
                .save(output, PCReferences.MODID + ".filter_cloth");
        // Crushing tub (planks and a slab) and fruit press (planks, sticks and a piston for the screw)
        shapeless(RecipeCategory.MISC, com.mowmaster.projectcookbook.Registry.PCBrewing.CRUSHING_TUB_ITEM.get(), 1)
                .requires(ItemTags.PLANKS).requires(ItemTags.PLANKS).requires(ItemTags.PLANKS).requires(ItemTags.PLANKS).requires(ItemTags.WOODEN_SLABS)
                .unlockedBy("has_planks", has(ItemTags.PLANKS))
                .save(output, PCReferences.MODID + ".crushing_tub");
        shapeless(RecipeCategory.MISC, com.mowmaster.projectcookbook.Registry.PCBrewing.FRUIT_PRESS_ITEM.get(), 1)
                .requires(ItemTags.PLANKS).requires(ItemTags.PLANKS).requires(ItemTags.PLANKS).requires(Items.STICK).requires(Items.STICK).requires(Items.PISTON)
                .unlockedBy(getHasName(Items.PISTON), has(Items.PISTON))
                .save(output, PCReferences.MODID + ".fruit_press");
        // Chopping block: two logs and a flint (staves, lids and casks are special recipes in data/projectcookbook/recipe)
        shapeless(RecipeCategory.MISC, com.mowmaster.projectcookbook.Registry.PCArborist.CHOPPING_BLOCK_ITEM.get(), 1)
                .requires(ItemTags.LOGS).requires(ItemTags.LOGS).requires(Items.FLINT)
                .unlockedBy("has_log", has(ItemTags.LOGS))
                .save(output, PCReferences.MODID + ".chopping_block");
        // Seeds from crops: any crop makes a seed of itself (no traits)
        seedFrom(PCFarming.CARROT_SEEDS.get(), Items.CARROT);
        seedFrom(PCFarming.POTATO_SEEDS.get(), Items.POTATO);
        seedFrom(PCFarming.SWEET_BERRY_SEEDS.get(), Items.SWEET_BERRIES);
        seedFrom(PCFarming.GLOW_BERRY_SEEDS.get(), Items.GLOW_BERRIES);
        seedFrom(com.mowmaster.projectcookbook.Registry.PCBrewing.HOPS_RHIZOME.get(), com.mowmaster.projectcookbook.Registry.PCBrewing.HOP_CONES.get());
        seedFrom(com.mowmaster.projectcookbook.Registry.PCBrewing.RED_GRAPE_CUTTING.get(), com.mowmaster.projectcookbook.Registry.PCBrewing.RED_GRAPES.get());
        seedFrom(com.mowmaster.projectcookbook.Registry.PCBrewing.WHITE_GRAPE_CUTTING.get(), com.mowmaster.projectcookbook.Registry.PCBrewing.WHITE_GRAPES.get());
        seedFrom(Items.WHEAT_SEEDS, Items.WHEAT);
        // Herbs: a bunch of fresh leaves gives the herb's seeds
        for (var crop : com.mowmaster.projectcookbook.Registry.PCCrops.Crop.values()) seedFrom(com.mowmaster.projectcookbook.Registry.PCCrops.SEEDS.get(crop).get(), com.mowmaster.projectcookbook.Registry.PCCrops.PRODUCE.get(crop).get());
        for (var herb : com.mowmaster.projectcookbook.Registry.PCHerbs.Herb.values()) seedFrom(com.mowmaster.projectcookbook.Registry.PCHerbs.SEEDS.get(herb).get(), com.mowmaster.projectcookbook.Registry.PCHerbs.FRESH.get(herb).get());
        seedFrom(Items.BEETROOT_SEEDS, Items.BEETROOT);
        // Crop sticks: 4 sticks around a Cookbook hoe; breeder sticks: 8. The hoe is given back (KeepHoeShapedRecipe)
        RecipeOutput keepHoe = KeepHoeRecipeOutput.wrap(output);
        Ingredient anyHoe = Ingredient.of(PCFarming.hoes().stream().map(hoe -> hoe.get()));
        shaped(RecipeCategory.MISC, PCFarming.CROP_STICKS_ITEM.get(), 4)
                .define('S', Items.STICK)
                .define('H', anyHoe)
                .pattern(" S ")
                .pattern("SHS")
                .pattern(" S ")
                .unlockedBy(getHasName(PCFarming.HOE_WOOD.get()), has(PCFarming.HOE_WOOD.get()))
                .save(keepHoe, PCReferences.MODID + ".crop_sticks");
        shaped(RecipeCategory.MISC, PCFarming.CROP_BREEDER_STICKS_ITEM.get(), 1)
                .define('S', Items.STICK)
                .define('H', anyHoe)
                .pattern("SSS")
                .pattern("SHS")
                .pattern("SSS")
                .unlockedBy(getHasName(PCFarming.HOE_WOOD.get()), has(PCFarming.HOE_WOOD.get()))
                .save(keepHoe, PCReferences.MODID + ".crop_breeder_sticks");
        // Watering cans: planks around a bucket, then each tier ringed with 8 of its material; netherite at a smithing table
        shaped(RecipeCategory.TOOLS, PCFarming.WATERING_CAN_WOOD.get())
                .define('P', ItemTags.PLANKS)
                .define('B', Items.BUCKET)
                .pattern("P  ")
                .pattern("PBP")
                .pattern("PPP")
                .unlockedBy(getHasName(Items.BUCKET), has(Items.BUCKET))
                .save(output, PCReferences.MODID + ".watering_can_wood");
        ringedHoe(PCFarming.WATERING_CAN_STONE.get(), PCFarming.WATERING_CAN_WOOD.get(), Items.COBBLESTONE);
        ringedHoe(PCFarming.WATERING_CAN_COPPER.get(), PCFarming.WATERING_CAN_STONE.get(), Items.COPPER_INGOT);
        ringedHoe(PCFarming.WATERING_CAN_IRON.get(), PCFarming.WATERING_CAN_COPPER.get(), Items.IRON_INGOT);
        ringedHoe(PCFarming.WATERING_CAN_GOLD.get(), PCFarming.WATERING_CAN_IRON.get(), Items.GOLD_INGOT);
        SmithingTransformRecipeBuilder.smithing(Ingredient.of(Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE), Ingredient.of(PCFarming.WATERING_CAN_GOLD.get()),
                        tag(ItemTags.NETHERITE_TOOL_MATERIALS), RecipeCategory.TOOLS, PCFarming.WATERING_CAN_NETHERITE.get())
                .unlocks(getHasName(Items.NETHERITE_INGOT), has(Items.NETHERITE_INGOT))
                .save(output, PCReferences.MODID + ".watering_can_netherite_smithing");
        // Compost bag: string and leather; fertilizer block: any compost and dirt
        shaped(RecipeCategory.TOOLS, PCFarming.COMPOST_BAG.get())
                .define('S', Items.STRING)
                .define('L', Items.LEATHER)
                .define('C', PCFarming.COMPOST.get())
                .pattern("LSL")
                .pattern("LCL")
                .pattern("LLL")
                .unlockedBy(getHasName(PCFarming.COMPOST.get()), has(PCFarming.COMPOST.get()))
                .save(output, PCReferences.MODID + ".compost_bag");
        shapeless(RecipeCategory.BUILDING_BLOCKS, PCFarming.FERTILIZER_BLOCK_ITEM.get(), 1)
                .requires(Items.DIRT)
                .requires(PCFarming.COMPOST.get())
                .unlockedBy(getHasName(PCFarming.COMPOST.get()), has(PCFarming.COMPOST.get()))
                .save(output, PCReferences.MODID + ".fertilizer_block");
        // Compost bin: a composter and two sticks
        shapeless(RecipeCategory.MISC, PCFarming.COMPOST_BIN_ITEM.get(), 1)
                .requires(Items.COMPOSTER)
                .requires(Items.STICK)
                .requires(Items.STICK)
                .unlockedBy(getHasName(Items.COMPOSTER), has(Items.COMPOSTER))
                .save(output, PCReferences.MODID + ".composter_block");
    }

    private void seedFrom(Item seed, Item crop) {
        shapeless(RecipeCategory.MISC, seed, 1)
                .requires(crop)
                .unlockedBy(getHasName(crop), has(crop))
                .save(output, PCReferences.MODID + "." + BuiltInRegistries.ITEM.getKey(seed).getPath() + "_from_" + BuiltInRegistries.ITEM.getKey(crop).getPath());
    }

    private void glassRecipe(Item glass, String... rows) {
        var recipe = shaped(RecipeCategory.MISC, glass, 2).define('P', Items.GLASS_PANE);
        for (String row : rows) recipe = recipe.pattern(row);
        recipe.unlockedBy(getHasName(Items.GLASS_PANE), has(Items.GLASS_PANE))
                .save(output, PCReferences.MODID + "." + BuiltInRegistries.ITEM.getKey(glass).getPath());
    }

    /** A measuring tool: some iron, and a handle (a stick for a spoon, an iron nugget for a cup). */
    private void tool(Item tool, Item metal, int count, boolean spoon) {
        var recipe = shapeless(RecipeCategory.TOOLS, tool, 1);
        for (int i = 0; i < count; i++) recipe.requires(metal);
        // A spoon's handle; a cup's handle (a nugget, so the iron alone doesn't clash with vanilla recipes)
        recipe.requires(spoon ? Items.STICK : Items.IRON_NUGGET);
        recipe.unlockedBy(getHasName(metal), has(metal)).save(output, PCReferences.MODID + "." + BuiltInRegistries.ITEM.getKey(tool).getPath());
    }

    private void ringedHoe(Item hoe, Item previous, Item material) {
        shaped(RecipeCategory.TOOLS, hoe)
                .define('M', material)
                .define('H', previous)
                .pattern("MMM")
                .pattern("MHM")
                .pattern("MMM")
                .unlockedBy(getHasName(previous), has(previous))
                .save(output, PCReferences.MODID + "." + BuiltInRegistries.ITEM.getKey(hoe).getPath());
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
