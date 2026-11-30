package com.mowmaster.projectcookbook.PCDataGeneration;

import com.mowmaster.projectcookbook.Butchery.CarcassData;
import com.mowmaster.projectcookbook.Butchery.CuringRecipe;
import com.mowmaster.projectcookbook.Cooking.ChoppingRecipe;
import com.mowmaster.projectcookbook.Registry.PCButchery;
import net.minecraft.world.entity.EntityTypes;
import com.mowmaster.projectcookbook.Cooking.FryingRecipe;
import com.mowmaster.projectcookbook.Cooking.PotLiquidSource;
import com.mowmaster.projectcookbook.Cooking.PotRecipe;
import com.mowmaster.projectcookbook.Cooking.StoveFuel;
import com.mowmaster.projectcookbook.Food.ServingTemperature;
import com.mowmaster.projectcookbook.Registry.PCCooking;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.Ingredient;
import java.util.List;
import java.util.Optional;
import com.mowmaster.projectcookbook.Items.FirstDraftItemRegistry;
import com.mowmaster.projectcookbook.Nutrition.FoodGroup;
import com.mowmaster.projectcookbook.Nutrition.FoodGroups;
import com.mowmaster.projectcookbook.Plating.DishData;
import com.mowmaster.projectcookbook.Plating.Garnish;
import com.mowmaster.projectcookbook.Plating.PlateTier;
import com.mowmaster.projectcookbook.Quality.QualityTier;
import com.mowmaster.projectcookbook.Registry.PCBlocks;
import com.mowmaster.projectcookbook.Quality.QualityTool;
import com.mowmaster.projectcookbook.Registry.PCDataMaps;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.data.DataMapProvider;

import java.util.concurrent.CompletableFuture;

import static com.mowmaster.projectcookbook.Nutrition.FoodGroup.*;

public class PCDataMapProvider extends DataMapProvider {
    public PCDataMapProvider(PackOutput packOutput, CompletableFuture<HolderLookup.Provider> lookupProvider) {
        super(packOutput, lookupProvider);
    }

    @Override
    protected void gather(HolderLookup.Provider provider) {
        qualityTools();
        foodGroups();
        dishes();
        garnishes();
        servingTemperatures();
        kitchen();
        butchery();
    }

    private void qualityTools() {
        var tools = builder(PCDataMaps.QUALITY_TOOLS);
        // Each use adds one grade (star) over the ingredients, up to the tool's cap. Better tools raise the cap.
        // Primitive tools: no better than Poor 3 stars.
        tools.add(FirstDraftItemRegistry.FIRSTDRAFT_MORTAR_AND_PESTLE, new QualityTool(QualityTier.POOR.lastLevel(), 1), false);
        tools.add(FirstDraftItemRegistry.FIRSTDRAFT_TOOL_YEAST_PRIMITIVE, new QualityTool(QualityTier.POOR.lastLevel(), 1), false);
        // Stone: up to Common 3 stars.
        tools.add(FirstDraftItemRegistry.STONE_MORTAR_AND_PESTLE, new QualityTool(QualityTier.COMMON.lastLevel(), 1), false);
        // Kitchen knife (cutting board): up to Fine 3 stars
        tools.add(PCCooking.KITCHEN_KNIFE, new QualityTool(QualityTier.FINE.lastLevel(), 1), false);
        // Butcher's knife (meat hook): up to Fine 3 stars
        tools.add(PCButchery.BUTCHER_KNIFE, new QualityTool(QualityTier.FINE.lastLevel(), 1), false);
    }

    private void foodGroups() {
        var groups = builder(PCDataMaps.FOOD_GROUPS);

        // Project Cookbook
        groups.add(FirstDraftItemRegistry.FIRSTDRAFT_FLOUR_WHEAT_WHOLE, FoodGroups.of(GRAIN), false);
        groups.add(FirstDraftItemRegistry.FIRSTDRAFT_YEAST_PRIMITIVE, FoodGroups.of(GRAIN), false);
        groups.add(FirstDraftItemRegistry.FIRSTDRAFT_DOUGH_SOURDOUGH_PRIMITIVE, FoodGroups.of(GRAIN), false);
        groups.add(FirstDraftItemRegistry.FIRSTDRAFT_BREAD_SOURDOUGH, FoodGroups.of(GRAIN), false);
        groups.add(PCBlocks.PLATE_ITEMS.get(PlateTier.TRENCHER), FoodGroups.of(GRAIN), false);
        groups.add(PCCooking.FRIED_EGG, FoodGroups.of(PROTEIN), false);
        for (var meat : List.of(PCButchery.RAW_BACON, PCButchery.COOKED_BACON, PCButchery.JERKY, PCButchery.SALT_PORK, PCButchery.DRIED_FISH)) {
            groups.add(meat, FoodGroups.of(PROTEIN), false);
        }

        // Conventional tags, so other mods' foods get groups too
        groups.add(Tags.Items.FOODS_BREAD, FoodGroups.of(GRAIN), false);
        groups.add(Tags.Items.FOODS_DOUGH, FoodGroups.of(GRAIN), false);
        groups.add(Tags.Items.FOODS_RAW_MEAT, FoodGroups.of(PROTEIN), false);
        groups.add(Tags.Items.FOODS_COOKED_MEAT, FoodGroups.of(PROTEIN), false);
        groups.add(Tags.Items.FOODS_RAW_FISH, FoodGroups.of(PROTEIN), false);
        groups.add(Tags.Items.FOODS_COOKED_FISH, FoodGroups.of(PROTEIN), false);
        groups.add(Tags.Items.FOODS_VEGETABLE, FoodGroups.of(VEGETABLE), false);
        groups.add(Tags.Items.FOODS_FRUIT, FoodGroups.of(FRUIT), false);
        groups.add(Tags.Items.FOODS_BERRY, FoodGroups.of(FRUIT), false);
        groups.add(Tags.Items.FOODS_CANDY, FoodGroups.of(SUGAR), false);
        groups.add(Tags.Items.FOODS_COOKIE, FoodGroups.of(GRAIN, 0.5F, SUGAR, 0.5F), false);

        // Vanilla ingredients and mixed dishes the tags don't cover
        add(groups, Items.WHEAT, FoodGroups.of(GRAIN));
        add(groups, Items.SUGAR, FoodGroups.of(SUGAR));
        add(groups, Items.HONEY_BOTTLE, FoodGroups.of(SUGAR));
        add(groups, Items.EGG, FoodGroups.of(PROTEIN));
        add(groups, Items.MILK_BUCKET, FoodGroups.of(DAIRY));
        add(groups, Items.CAKE, FoodGroups.of(GRAIN, 0.4F, DAIRY, 0.3F, SUGAR, 0.3F));
        add(groups, Items.PUMPKIN_PIE, FoodGroups.of(VEGETABLE, 0.5F, GRAIN, 0.25F, SUGAR, 0.25F));
        add(groups, Items.MUSHROOM_STEW, FoodGroups.of(VEGETABLE));
        add(groups, Items.BEETROOT_SOUP, FoodGroups.of(VEGETABLE));
        add(groups, Items.RABBIT_STEW, FoodGroups.of(PROTEIN, 0.5F, VEGETABLE, 0.5F));
    }

    // Whole dishes served in portions from a serving dish
    private void dishes() {
        var dishes = builder(PCDataMaps.DISHES);
        // Cake has no food values of its own: a slice is 2 hunger and 0.4 saturation, like eating the cake block.
        dishes.add(Items.CAKE.builtInRegistryHolder(), DishData.of(7, 2, 0.4F), false);
        dishes.add(Items.PUMPKIN_PIE.builtInRegistryHolder(), DishData.of(2), false);
        dishes.add(Items.RABBIT_STEW.builtInRegistryHolder(), DishData.of(2), false);
        dishes.add(Items.MUSHROOM_STEW.builtInRegistryHolder(), DishData.of(2), false);
        dishes.add(Items.BEETROOT_SOUP.builtInRegistryHolder(), DishData.of(2), false);
        dishes.add(FirstDraftItemRegistry.FIRSTDRAFT_BREAD_SOURDOUGH, DishData.of(3), false);
    }

    private void garnishes() {
        var garnishes = builder(PCDataMaps.GARNISHES);
        garnishes.add(Items.SWEET_BERRIES.builtInRegistryHolder(), new Garnish(1), false);
        garnishes.add(Items.GLOW_BERRIES.builtInRegistryHolder(), new Garnish(2), false);
        for (Item flower : new Item[] {Items.DANDELION, Items.POPPY, Items.CORNFLOWER, Items.AZURE_BLUET, Items.OXEYE_DAISY}) {
            garnishes.add(flower.builtInRegistryHolder(), new Garnish(1), false);
        }
    }

    // Best warm, fresh from cooking, or chilled on ice; seconds they stay that way
    private void servingTemperatures() {
        var temps = builder(PCDataMaps.SERVING_TEMPERATURES);
        for (Item cooked : new Item[] {Items.COOKED_BEEF, Items.COOKED_PORKCHOP, Items.COOKED_CHICKEN, Items.COOKED_MUTTON,
                Items.COOKED_RABBIT, Items.COOKED_COD, Items.COOKED_SALMON}) {
            temps.add(cooked.builtInRegistryHolder(), ServingTemperature.hot(180), false);
        }
        temps.add(Items.BAKED_POTATO.builtInRegistryHolder(), ServingTemperature.hot(120), false);
        temps.add(PCCooking.FRIED_EGG, ServingTemperature.hot(120), false);
        temps.add(PCButchery.COOKED_BACON, ServingTemperature.hot(120), false);
        temps.add(Items.MUSHROOM_STEW.builtInRegistryHolder(), ServingTemperature.hot(180), false);
        temps.add(Items.BEETROOT_SOUP.builtInRegistryHolder(), ServingTemperature.hot(180), false);
        temps.add(Items.RABBIT_STEW.builtInRegistryHolder(), ServingTemperature.hot(180), false);
        temps.add(FirstDraftItemRegistry.FIRSTDRAFT_BREAD_SOURDOUGH, ServingTemperature.hot(120), false);

        temps.add(Items.MELON_SLICE.builtInRegistryHolder(), ServingTemperature.cold(240), false);
        temps.add(Items.SWEET_BERRIES.builtInRegistryHolder(), ServingTemperature.cold(180), false);
        temps.add(Items.GLOW_BERRIES.builtInRegistryHolder(), ServingTemperature.cold(180), false);
        temps.add(Items.APPLE.builtInRegistryHolder(), ServingTemperature.cold(180), false);
        temps.add(Items.COOKIE.builtInRegistryHolder(), ServingTemperature.cold(180), false);
        temps.add(Items.PUMPKIN_PIE.builtInRegistryHolder(), ServingTemperature.cold(240), false);
        temps.add(Items.CAKE.builtInRegistryHolder(), ServingTemperature.cold(300), false);
    }

    private void kitchen() {
        // Frying pan: raw item -> cooked, and seconds to cook
        var frying = builder(PCDataMaps.FRYING);
        // Thick red meat takes longest, poultry less, fish is quick
        fry(frying, Items.BEEF, Items.COOKED_BEEF, 35);
        fry(frying, Items.PORKCHOP, Items.COOKED_PORKCHOP, 30);
        fry(frying, Items.MUTTON, Items.COOKED_MUTTON, 30);
        fry(frying, Items.CHICKEN, Items.COOKED_CHICKEN, 25);
        fry(frying, Items.RABBIT, Items.COOKED_RABBIT, 25);
        fry(frying, Items.POTATO, Items.BAKED_POTATO, 25);
        fry(frying, Items.SALMON, Items.COOKED_SALMON, 15);
        fry(frying, Items.COD, Items.COOKED_COD, 12);
        fry(frying, Items.EGG, PCCooking.FRIED_EGG.get(), 10);
        fry(frying, PCButchery.RAW_BACON.get(), PCButchery.COOKED_BACON.get(), 15);

        // Cutting board: item -> pieces, and chops
        var chopping = builder(PCDataMaps.CHOPPING);
        Item trencher = PCBlocks.PLATE_ITEMS.get(PlateTier.TRENCHER).get();
        chopping.add(Items.BREAD.builtInRegistryHolder(), new ChoppingRecipe(new ItemStackTemplate(trencher, 2), 4), false);
        chopping.add(FirstDraftItemRegistry.FIRSTDRAFT_BREAD_SOURDOUGH, new ChoppingRecipe(new ItemStackTemplate(trencher, 2), 4), false);
        chopping.add(Items.MELON.builtInRegistryHolder(), new ChoppingRecipe(new ItemStackTemplate(Items.MELON_SLICE, 9), 3), false);

        // Cooking pot: more servings than crafting the same dish by hand
        var pot = builder(PCDataMaps.POT_RECIPES);
        pot.add(Items.MUSHROOM_STEW.builtInRegistryHolder(), new PotRecipe(List.of(Ingredient.of(Items.BROWN_MUSHROOM), Ingredient.of(Items.RED_MUSHROOM),
                Ingredient.of(Items.BROWN_MUSHROOM), Ingredient.of(Items.RED_MUSHROOM)), 30, 3), false);
        pot.add(Items.BEETROOT_SOUP.builtInRegistryHolder(), new PotRecipe(List.of(Ingredient.of(Items.BEETROOT), Ingredient.of(Items.BEETROOT), Ingredient.of(Items.BEETROOT),
                Ingredient.of(Items.BEETROOT), Ingredient.of(Items.BEETROOT), Ingredient.of(Items.BEETROOT)), 30, 3), false);
        pot.add(Items.RABBIT_STEW.builtInRegistryHolder(), new PotRecipe(List.of(Ingredient.of(Items.COOKED_RABBIT), Ingredient.of(Items.CARROT),
                Ingredient.of(Items.BAKED_POTATO), Ingredient.of(Items.BROWN_MUSHROOM, Items.RED_MUSHROOM)), 40, 2), false);

        // Pot liquids (water bottles are handled in code)
        var liquids = builder(PCDataMaps.POT_LIQUIDS);
        liquids.add(Items.WATER_BUCKET.builtInRegistryHolder(), new PotLiquidSource(PotRecipe.WATER, PotRecipe.MAX_LIQUID, Optional.of(new ItemStackTemplate(Items.BUCKET))), false);

        // Stove fuel, in seconds
        var fuels = builder(PCDataMaps.STOVE_FUELS);
        fuels.add(Items.COAL.builtInRegistryHolder(), new StoveFuel(80), false);
        fuels.add(Items.CHARCOAL.builtInRegistryHolder(), new StoveFuel(80), false);
        fuels.add(Items.COAL_BLOCK.builtInRegistryHolder(), new StoveFuel(800), false);
        fuels.add(Items.BLAZE_ROD.builtInRegistryHolder(), new StoveFuel(120), false);
        fuels.add(Items.DRIED_KELP_BLOCK.builtInRegistryHolder(), new StoveFuel(200), false);
        fuels.add(Items.STICK.builtInRegistryHolder(), new StoveFuel(5), false);
        fuels.add(ItemTags.LOGS_THAT_BURN, new StoveFuel(15), false);
        fuels.add(ItemTags.PLANKS, new StoveFuel(15), false);
        fuels.add(PCCooking.BURNT_FOOD, new StoveFuel(10), false);
    }

    private void butchery() {
        // Carcasses: skins, cuts (more than a plain kill), the drops they replace, bleed seconds, skin strokes, butcher strokes
        var carcasses = builder(PCDataMaps.CARCASSES);
        CarcassData cow = new CarcassData(List.of(new ItemStackTemplate(Items.LEATHER, 2)),
                List.of(new ItemStackTemplate(Items.BEEF, 5), new ItemStackTemplate(Items.BONE, 1)),
                List.of(Items.COOKED_BEEF.builtInRegistryHolder()), 60, 4, 5);
        carcasses.add(EntityTypes.COW.builtInRegistryHolder(), cow, false);
        carcasses.add(EntityTypes.MOOSHROOM.builtInRegistryHolder(), cow, false);
        carcasses.add(EntityTypes.PIG.builtInRegistryHolder(), new CarcassData(List.of(),
                List.of(new ItemStackTemplate(Items.PORKCHOP, 4), new ItemStackTemplate(PCButchery.RAW_BACON.get(), 2), new ItemStackTemplate(Items.BONE, 1)),
                List.of(Items.COOKED_PORKCHOP.builtInRegistryHolder()), 60, 2, 5), false);
        carcasses.add(EntityTypes.SHEEP.builtInRegistryHolder(), new CarcassData(List.of(new ItemStackTemplate(Items.LEATHER, 1)),
                List.of(new ItemStackTemplate(Items.MUTTON, 3), new ItemStackTemplate(Items.BONE, 1)),
                List.of(Items.COOKED_MUTTON.builtInRegistryHolder()), 45, 3, 4), false);
        carcasses.add(EntityTypes.CHICKEN.builtInRegistryHolder(), new CarcassData(List.of(new ItemStackTemplate(Items.FEATHER, 3)),
                List.of(new ItemStackTemplate(Items.CHICKEN, 2)),
                List.of(Items.COOKED_CHICKEN.builtInRegistryHolder()), 30, 2, 2), false);
        carcasses.add(EntityTypes.RABBIT.builtInRegistryHolder(), new CarcassData(List.of(new ItemStackTemplate(Items.RABBIT_HIDE, 1)),
                List.of(new ItemStackTemplate(Items.RABBIT, 2)),
                List.of(Items.COOKED_RABBIT.builtInRegistryHolder()), 30, 2, 2), false);

        // Curing rack: raw -> cured, seconds
        var curing = builder(PCDataMaps.CURING);
        curing.add(Items.BEEF.builtInRegistryHolder(), new CuringRecipe(new ItemStackTemplate(PCButchery.JERKY.get()), 240), false);
        curing.add(Items.MUTTON.builtInRegistryHolder(), new CuringRecipe(new ItemStackTemplate(PCButchery.JERKY.get()), 240), false);
        curing.add(Items.PORKCHOP.builtInRegistryHolder(), new CuringRecipe(new ItemStackTemplate(PCButchery.SALT_PORK.get()), 300), false);
        curing.add(Items.COD.builtInRegistryHolder(), new CuringRecipe(new ItemStackTemplate(PCButchery.DRIED_FISH.get()), 180), false);
        curing.add(Items.SALMON.builtInRegistryHolder(), new CuringRecipe(new ItemStackTemplate(PCButchery.DRIED_FISH.get()), 180), false);
    }

    private static void fry(Builder<FryingRecipe, Item> builder, Item raw, Item cooked, int seconds) {
        builder.add(raw.builtInRegistryHolder(), new FryingRecipe(new ItemStackTemplate(cooked), seconds), false);
    }

    private static void add(Builder<FoodGroups, Item> builder, Item item, FoodGroups groups) {
        builder.add(item.builtInRegistryHolder(), groups, false);
    }
}
