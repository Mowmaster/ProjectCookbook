package com.mowmaster.projectcookbook.PCDataGeneration;

import com.mowmaster.projectcookbook.Butchery.CarcassData;
import com.mowmaster.projectcookbook.Butchery.CuringRecipe;
import com.mowmaster.projectcookbook.Butchery.CutRegion;
import com.mowmaster.projectcookbook.Farming.CropNeeds;
import com.mowmaster.projectcookbook.Farming.CompostElement;
import com.mowmaster.projectcookbook.Farming.Compostable;
import com.mowmaster.projectcookbook.Husbandry.FatteningFeed;
import com.mowmaster.projectcookbook.Registry.PCFarming;
import net.minecraft.world.level.block.Blocks;
import com.mowmaster.projectcookbook.Husbandry.LivestockData;
import com.mowmaster.projectcookbook.Registry.PCHusbandry;
import com.mowmaster.projectcookbook.PCReferences;
import net.minecraft.resources.Identifier;
import com.mowmaster.projectcookbook.Cooking.ChoppingRecipe;
import com.mowmaster.projectcookbook.Registry.PCButchery;
import net.minecraft.world.entity.EntityTypes;
import com.mowmaster.projectcookbook.Cooking.FryingRecipe;
import com.mowmaster.projectcookbook.Cooking.PotLiquidSource;
import com.mowmaster.projectcookbook.Cooking.StoveFuel;
import com.mowmaster.projectcookbook.Food.EffectProfile;
import com.mowmaster.projectcookbook.Food.FoodEffect;
import com.mowmaster.projectcookbook.Food.ServingTemperature;
import com.mowmaster.projectcookbook.Registry.PCMobEffects;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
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
        foodEffects();
        effectProfiles();
        dishes();
        dishLooks();
        garnishes();
        servingTemperatures();
        kitchen();
        butchery();
        husbandry();
        farming();
        brewing();
    }

    private void brewing() {
        // Brew bases: honey makes mead (4 bottles in a bucket of water: about 23% sugar)
        var sugars = builder(PCDataMaps.BREW_SUGARS);
        sugars.add(Items.HONEY_BOTTLE.builtInRegistryHolder(), new com.mowmaster.projectcookbook.Brewing.BrewSugar(com.mowmaster.projectcookbook.Brewing.BrewKind.MEAD, 100, 80), false);
        // Cider: apples crush into crushed apples; each presses into 125 mB of juice at about 11% sugar (6% cider)
        var crushing = builder(PCDataMaps.CRUSHING);
        crushing.add(Items.APPLE.builtInRegistryHolder(), new com.mowmaster.projectcookbook.Brewing.BrewCrush(new ItemStackTemplate(com.mowmaster.projectcookbook.Registry.PCBrewing.CRUSHED_APPLES.get())), false);
        var pressing = builder(PCDataMaps.PRESSING);
        pressing.add(com.mowmaster.projectcookbook.Registry.PCBrewing.CRUSHED_APPLES, new com.mowmaster.projectcookbook.Brewing.BrewSugar(com.mowmaster.projectcookbook.Brewing.BrewKind.CIDER, 125, 14), false);
        // Beer: wheat and malt crush into grain for the wort pot
        crushing.add(Items.WHEAT.builtInRegistryHolder(), new com.mowmaster.projectcookbook.Brewing.BrewCrush(new ItemStackTemplate(com.mowmaster.projectcookbook.Registry.PCBrewing.CRUSHED_GRAIN.get())), false);
        crushing.add(com.mowmaster.projectcookbook.Registry.PCBrewing.MALT, new com.mowmaster.projectcookbook.Brewing.BrewCrush(new ItemStackTemplate(com.mowmaster.projectcookbook.Registry.PCBrewing.CRUSHED_MALT.get())), false);
        // Wine: grapes and berries crush into must. Red grapes and berries go into the jar as they are (fermenting on their
        // skins: about 24% sugar for red, a little less for berries); white grapes are pressed first
        crushing.add(com.mowmaster.projectcookbook.Registry.PCBrewing.RED_GRAPES, new com.mowmaster.projectcookbook.Brewing.BrewCrush(new ItemStackTemplate(com.mowmaster.projectcookbook.Registry.PCBrewing.CRUSHED_RED_GRAPES.get())), false);
        crushing.add(com.mowmaster.projectcookbook.Registry.PCBrewing.WHITE_GRAPES, new com.mowmaster.projectcookbook.Brewing.BrewCrush(new ItemStackTemplate(com.mowmaster.projectcookbook.Registry.PCBrewing.CRUSHED_WHITE_GRAPES.get())), false);
        crushing.add(Items.SWEET_BERRIES.builtInRegistryHolder(), new com.mowmaster.projectcookbook.Brewing.BrewCrush(new ItemStackTemplate(com.mowmaster.projectcookbook.Registry.PCBrewing.CRUSHED_SWEET_BERRIES.get())), false);
        crushing.add(Items.GLOW_BERRIES.builtInRegistryHolder(), new com.mowmaster.projectcookbook.Brewing.BrewCrush(new ItemStackTemplate(com.mowmaster.projectcookbook.Registry.PCBrewing.CRUSHED_GLOW_BERRIES.get())), false);
        sugars.add(com.mowmaster.projectcookbook.Registry.PCBrewing.CRUSHED_RED_GRAPES, new com.mowmaster.projectcookbook.Brewing.BrewSugar(com.mowmaster.projectcookbook.Brewing.BrewKind.RED_WINE, 125, 30), false);
        sugars.add(com.mowmaster.projectcookbook.Registry.PCBrewing.CRUSHED_SWEET_BERRIES, new com.mowmaster.projectcookbook.Brewing.BrewSugar(com.mowmaster.projectcookbook.Brewing.BrewKind.FRUIT_WINE, 125, 22, Optional.of(Identifier.withDefaultNamespace("sweet_berries"))), false);
        sugars.add(com.mowmaster.projectcookbook.Registry.PCBrewing.CRUSHED_GLOW_BERRIES, new com.mowmaster.projectcookbook.Brewing.BrewSugar(com.mowmaster.projectcookbook.Brewing.BrewKind.FRUIT_WINE, 125, 24, Optional.of(Identifier.withDefaultNamespace("glow_berries"))), false);
        pressing.add(com.mowmaster.projectcookbook.Registry.PCBrewing.CRUSHED_WHITE_GRAPES, new com.mowmaster.projectcookbook.Brewing.BrewSugar(com.mowmaster.projectcookbook.Brewing.BrewKind.WHITE_WINE, 100, 23), false);
        // Spices boiled with a beer's wort: a flavour note, and an effect
        var spices = builder(PCDataMaps.BREW_SPICES);
        spices.add(Items.COCOA_BEANS.builtInRegistryHolder(), new com.mowmaster.projectcookbook.Brewing.BrewSpice("chocolate", Optional.of(MobEffects.SPEED)), false);
        spices.add(Items.SUGAR.builtInRegistryHolder(), new com.mowmaster.projectcookbook.Brewing.BrewSpice("caramel", Optional.empty()), false);
        spices.add(Items.PUMPKIN_SEEDS.builtInRegistryHolder(), new com.mowmaster.projectcookbook.Brewing.BrewSpice("nutty", Optional.empty()), false);
        spices.add(Items.HONEYCOMB.builtInRegistryHolder(), new com.mowmaster.projectcookbook.Brewing.BrewSpice("honey", Optional.of(MobEffects.REGENERATION)), false);
        spices.add(Items.GLOW_LICHEN.builtInRegistryHolder(), new com.mowmaster.projectcookbook.Brewing.BrewSpice("earthy", Optional.of(MobEffects.NIGHT_VISION)), false);
        // Fruit to flavour a brew after primary fermentation: volume, sugar, colour, and its effect (the fruit's own food
        // effect, Food/FoodEffects, so a fruit drink builds on what the fruit gave)
        var fruits = builder(PCDataMaps.BREW_FRUITS);
        fruits.add(com.mowmaster.projectcookbook.Registry.PCBrewing.RED_GRAPES, new com.mowmaster.projectcookbook.Brewing.BrewFruit(30, 5, 0x6A1A3A, Optional.of(MobEffects.JUMP_BOOST)), false);
        fruits.add(com.mowmaster.projectcookbook.Registry.PCBrewing.WHITE_GRAPES, new com.mowmaster.projectcookbook.Brewing.BrewFruit(30, 5, 0xD8D070, Optional.of(MobEffects.SLOW_FALLING)), false);
        fruits.add(Items.SWEET_BERRIES.builtInRegistryHolder(), new com.mowmaster.projectcookbook.Brewing.BrewFruit(25, 3, 0xA0223A, Optional.of(com.mowmaster.projectcookbook.Food.FoodEffects.registered(PCMobEffects.SURE_FOOTING))), false);
        fruits.add(Items.GLOW_BERRIES.builtInRegistryHolder(), new com.mowmaster.projectcookbook.Brewing.BrewFruit(25, 4, 0xF0A030, Optional.of(com.mowmaster.projectcookbook.Food.FoodEffects.registered(PCMobEffects.FEATHERFOOT))), false);
        fruits.add(Items.APPLE.builtInRegistryHolder(), new com.mowmaster.projectcookbook.Brewing.BrewFruit(50, 6, 0xD8C060, Optional.of(MobEffects.SPEED)), false);
        fruits.add(Items.MELON_SLICE.builtInRegistryHolder(), new com.mowmaster.projectcookbook.Brewing.BrewFruit(40, 3, 0xE85A5A, Optional.of(MobEffects.DOLPHINS_GRACE)), false);
        fruits.add(Items.CHORUS_FRUIT.builtInRegistryHolder(), new com.mowmaster.projectcookbook.Brewing.BrewFruit(30, 3, 0x9A6AB0, Optional.of(com.mowmaster.projectcookbook.Food.FoodEffects.registered(PCMobEffects.STEP_ASSIST))), false);
        fruits.add(Items.GOLDEN_APPLE.builtInRegistryHolder(), new com.mowmaster.projectcookbook.Brewing.BrewFruit(50, 10, 0xF2D24A, Optional.of(MobEffects.FIRE_RESISTANCE)), false);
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
        // Butcher's knives (meat hook): each tier raises the cap; gold and netherite also add two grades per cut
        tools.add(PCButchery.BUTCHER_KNIFE_WOOD, new QualityTool(QualityTier.POOR.lastLevel(), 1), false);           // Poor 3 stars
        tools.add(PCButchery.BUTCHER_KNIFE_STONE, new QualityTool(QualityTier.COMMON.firstLevel() + 1, 1), false);   // Common 2 stars
        tools.add(PCButchery.BUTCHER_KNIFE_COPPER, new QualityTool(QualityTier.COMMON.lastLevel(), 1), false);       // Common 3 stars
        tools.add(PCButchery.BUTCHER_KNIFE_IRON, new QualityTool(QualityTier.FINE.lastLevel(), 1), false);           // Fine 3 stars
        tools.add(PCButchery.BUTCHER_KNIFE_GOLD, new QualityTool(QualityTier.EXQUISITE.firstLevel() + 1, 2), false); // Exquisite 2 stars
        tools.add(PCButchery.BUTCHER_KNIFE_NETHERITE, new QualityTool(QualityTier.MASTERWORK.lastLevel(), 2), false); // Masterwork 3 stars
        // Knives (foraging): the same steps, for what they cut
        tools.add(com.mowmaster.projectcookbook.Registry.PCForaging.KNIFE_WOOD, new QualityTool(QualityTier.POOR.lastLevel(), 1), false);
        tools.add(com.mowmaster.projectcookbook.Registry.PCForaging.KNIFE_STONE, new QualityTool(QualityTier.COMMON.firstLevel() + 1, 1), false);
        tools.add(com.mowmaster.projectcookbook.Registry.PCForaging.KNIFE_COPPER, new QualityTool(QualityTier.COMMON.lastLevel(), 1), false);
        tools.add(com.mowmaster.projectcookbook.Registry.PCForaging.KNIFE_IRON, new QualityTool(QualityTier.FINE.lastLevel(), 1), false);
        tools.add(com.mowmaster.projectcookbook.Registry.PCForaging.KNIFE_GOLD, new QualityTool(QualityTier.EXQUISITE.firstLevel() + 1, 2), false);
        tools.add(com.mowmaster.projectcookbook.Registry.PCForaging.KNIFE_NETHERITE, new QualityTool(QualityTier.MASTERWORK.lastLevel(), 2), false);
        // Chef's knives (cutting board): the same steps as the butcher's knives
        tools.add(PCCooking.CHEF_KNIFE_WOOD, new QualityTool(QualityTier.POOR.lastLevel(), 1), false);           // Poor 3 stars
        tools.add(PCCooking.CHEF_KNIFE_STONE, new QualityTool(QualityTier.COMMON.firstLevel() + 1, 1), false);   // Common 2 stars
        tools.add(PCCooking.CHEF_KNIFE_COPPER, new QualityTool(QualityTier.COMMON.lastLevel(), 1), false);       // Common 3 stars
        tools.add(PCCooking.CHEF_KNIFE_IRON, new QualityTool(QualityTier.FINE.lastLevel(), 1), false);           // Fine 3 stars
        tools.add(PCCooking.CHEF_KNIFE_GOLD, new QualityTool(QualityTier.EXQUISITE.firstLevel() + 1, 2), false); // Exquisite 2 stars
        tools.add(PCCooking.CHEF_KNIFE_NETHERITE, new QualityTool(QualityTier.MASTERWORK.lastLevel(), 2), false); // Masterwork 3 stars
    }

    private void foodGroups() {
        var groups = builder(PCDataMaps.FOOD_GROUPS);

        // Project Cookbook
        groups.add(FirstDraftItemRegistry.FIRSTDRAFT_FLOUR_WHEAT_WHOLE, FoodGroups.of(GRAIN), false);
        // Foraging: wild greens, flowers, sea greens, mushroom caps, shoots and pads are vegetables; nuts are protein
        for (var item : com.mowmaster.projectcookbook.Registry.PCForaging.wildFoods()) {
            boolean nut = com.mowmaster.projectcookbook.Registry.PCForaging.nuts().contains(item);
            groups.add(item, nut ? FoodGroups.of(PROTEIN) : FoodGroups.of(VEGETABLE), false);
        }
        // Preserving: fruit, and the sugar in jams, butters and candied fruit
        for (var item : com.mowmaster.projectcookbook.Registry.PCPreserving.foods()) {
            boolean sweet = !item.getId().getPath().startsWith("dried_");
            groups.add(item, sweet ? FoodGroups.of(FRUIT, 0.6F, SUGAR, 0.4F) : FoodGroups.of(FRUIT), false);
        }
        groups.add(FirstDraftItemRegistry.FIRSTDRAFT_YEAST_PRIMITIVE, FoodGroups.of(GRAIN), false);
        groups.add(FirstDraftItemRegistry.FIRSTDRAFT_DOUGH_SOURDOUGH_PRIMITIVE, FoodGroups.of(GRAIN), false);
        groups.add(FirstDraftItemRegistry.FIRSTDRAFT_BREAD_SOURDOUGH, FoodGroups.of(GRAIN), false);
        groups.add(PCBlocks.PLATE_ITEMS.get(PlateTier.TRENCHER), FoodGroups.of(GRAIN), false);
        groups.add(PCCooking.FRIED_EGG, FoodGroups.of(PROTEIN), false);
        groups.add(PCCooking.APPLE_SLICE, FoodGroups.of(FRUIT), false);
        for (var crop : List.of(com.mowmaster.projectcookbook.Registry.PCCrops.Crop.GARLIC, com.mowmaster.projectcookbook.Registry.PCCrops.Crop.ONION, com.mowmaster.projectcookbook.Registry.PCCrops.Crop.CELERY, com.mowmaster.projectcookbook.Registry.PCCrops.Crop.TOMATO,
                com.mowmaster.projectcookbook.Registry.PCCrops.Crop.CHILI_PEPPER, com.mowmaster.projectcookbook.Registry.PCCrops.Crop.CAYENNE_PEPPER)) {
            groups.add(com.mowmaster.projectcookbook.Registry.PCCrops.PRODUCE.get(crop), FoodGroups.of(VEGETABLE), false);
        }
        for (var cut : com.mowmaster.projectcookbook.Registry.PCCrops.cutProduce()) groups.add(cut, FoodGroups.of(VEGETABLE), false);
        groups.add(com.mowmaster.projectcookbook.Registry.PCCrops.PRODUCE.get(com.mowmaster.projectcookbook.Registry.PCCrops.Crop.RICE), FoodGroups.of(GRAIN), false);
        // Aquaculture: fish cuts, soups, turtle meat
        for (var cut : com.mowmaster.projectcookbook.Registry.PCAquaculture.cuts()) groups.add(cut, FoodGroups.of(PROTEIN), false);
        groups.add(com.mowmaster.projectcookbook.Registry.PCAquaculture.TURTLE_MEAT, FoodGroups.of(PROTEIN), false);
        for (var meat : com.mowmaster.projectcookbook.Registry.PCAquaculture.creatureMeats().entrySet()) {
            groups.add(meat.getKey(), FoodGroups.of(PROTEIN), false);
            groups.add(meat.getValue(), FoodGroups.of(PROTEIN), false);
        }
        groups.add(com.mowmaster.projectcookbook.Registry.PCAquaculture.COOKED_TURTLE_MEAT, FoodGroups.of(PROTEIN), false);
        groups.add(com.mowmaster.projectcookbook.Registry.PCAquaculture.FISH_HEAD_SOUP, FoodGroups.of(PROTEIN, 0.7F, VEGETABLE, 0.3F), false);
        groups.add(com.mowmaster.projectcookbook.Registry.PCAquaculture.TURTLE_SOUP, FoodGroups.of(PROTEIN, 0.7F, VEGETABLE, 0.3F), false);
        groups.add(com.mowmaster.projectcookbook.Registry.PCAquaculture.KELP_SALAD, FoodGroups.of(VEGETABLE), false);
        groups.add(com.mowmaster.projectcookbook.Registry.PCAquaculture.SHARK_FIN_SOUP, FoodGroups.of(PROTEIN, 0.7F, VEGETABLE, 0.3F), false);
        groups.add(com.mowmaster.projectcookbook.Registry.PCAquaculture.SEAWEED_SNACKS, FoodGroups.of(VEGETABLE), false);
        groups.add(com.mowmaster.projectcookbook.Registry.PCAquaculture.PICKLED_SEA_PICKLES, FoodGroups.of(VEGETABLE), false);
        for (var meat : List.of(PCButchery.RAW_BACON, PCButchery.COOKED_BACON, PCButchery.JERKY, PCButchery.SALT_PORK, PCButchery.DRIED_FISH,
                PCButchery.BRISKET, PCButchery.COOKED_BRISKET, PCButchery.RIBEYE, PCButchery.COOKED_RIBEYE, PCButchery.SIRLOIN, PCButchery.COOKED_SIRLOIN,
                PCButchery.PORK_LOIN, PCButchery.COOKED_PORK_LOIN, PCButchery.RAW_HAM, PCButchery.COOKED_HAM, PCButchery.LAMB_RACK, PCButchery.COOKED_LAMB_RACK,
                PCButchery.LEG_OF_LAMB, PCButchery.ROAST_LEG_OF_LAMB, PCButchery.CHICKEN_BREAST, PCButchery.COOKED_CHICKEN_BREAST, PCButchery.DRUMSTICK, PCButchery.COOKED_DRUMSTICK,
                PCButchery.LAMB_SHOULDER, PCButchery.ROAST_LAMB_SHOULDER, PCButchery.MUTTON_CHOP, PCButchery.COOKED_MUTTON_CHOP, PCButchery.LEG_OF_MUTTON, PCButchery.ROAST_LEG_OF_MUTTON, PCButchery.VEAL_CHOP, PCButchery.COOKED_VEAL_CHOP, PCButchery.VEAL_CUTLET, PCButchery.COOKED_VEAL_CUTLET, PCButchery.VEAL_SHANK, PCButchery.BRAISED_VEAL_SHANK)) {
            groups.add(meat, FoodGroups.of(PROTEIN), false);
        }
        for (var meat : PCButchery.italianMeats()) groups.add(meat, FoodGroups.of(PROTEIN), false);
        groups.add(com.mowmaster.projectcookbook.Registry.PCItalian.TOMATO_SAUCE, FoodGroups.of(VEGETABLE), false);
        groups.add(com.mowmaster.projectcookbook.Registry.PCItalian.NEAPOLITAN_PIZZA, FoodGroups.of(GRAIN, 0.5F, DAIRY, 0.3F, VEGETABLE, 0.2F), false);
        groups.add(com.mowmaster.projectcookbook.Registry.PCItalian.LASAGNA, FoodGroups.of(GRAIN, 0.35F, PROTEIN, 0.35F, DAIRY, 0.3F), false);
        groups.add(com.mowmaster.projectcookbook.Registry.PCItalian.BISTECCA, FoodGroups.of(PROTEIN), false);
        groups.add(com.mowmaster.projectcookbook.Registry.PCItalian.SPAGHETTI_CARBONARA, FoodGroups.of(GRAIN, 0.5F, PROTEIN, 0.3F, DAIRY, 0.2F), false);
        groups.add(com.mowmaster.projectcookbook.Registry.PCItalian.RISOTTO, FoodGroups.of(GRAIN, 0.7F, DAIRY, 0.3F), false);
        groups.add(com.mowmaster.projectcookbook.Registry.PCItalian.RAGU_BOLOGNESE, FoodGroups.of(GRAIN, 0.4F, PROTEIN, 0.4F, VEGETABLE, 0.2F), false);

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
        // Dairy
        for (var dairy : List.of(com.mowmaster.projectcookbook.Registry.PCDairy.CREAM, com.mowmaster.projectcookbook.Registry.PCDairy.YOGURT,
                com.mowmaster.projectcookbook.Registry.PCDairy.SOUR_CREAM, com.mowmaster.projectcookbook.Registry.PCDairy.CREME_FRAICHE,
                com.mowmaster.projectcookbook.Registry.PCDairy.KEFIR, com.mowmaster.projectcookbook.Registry.PCDairy.FILMJOLK,
                com.mowmaster.projectcookbook.Registry.PCDairy.AMASI, com.mowmaster.projectcookbook.Registry.PCDairy.KUMIS,
                com.mowmaster.projectcookbook.Registry.PCDairy.SKYR, com.mowmaster.projectcookbook.Registry.PCDairy.LABNEH,
                com.mowmaster.projectcookbook.Registry.PCDairy.QUARK, com.mowmaster.projectcookbook.Registry.PCDairy.COTTAGE_CHEESE,
                com.mowmaster.projectcookbook.Registry.PCDairy.CURDS, com.mowmaster.projectcookbook.Registry.PCDairy.BUTTER,
                com.mowmaster.projectcookbook.Registry.PCDairy.CULTURED_BUTTER, com.mowmaster.projectcookbook.Registry.PCDairy.BUTTERMILK,
                com.mowmaster.projectcookbook.Registry.PCDairy.AYRAN, com.mowmaster.projectcookbook.Registry.PCDairy.CHEESE_WEDGE,
                com.mowmaster.projectcookbook.Registry.PCDairy.BLUE_CHEESE_WEDGE, com.mowmaster.projectcookbook.Registry.PCDairy.ROMANO_WEDGE, com.mowmaster.projectcookbook.Registry.PCDairy.MOZZARELLA, com.mowmaster.projectcookbook.Registry.PCDairy.RICOTTA)) {
            groups.add(dairy, FoodGroups.of(DAIRY), false);
        }
        groups.add(com.mowmaster.projectcookbook.Registry.PCDairy.CHEESE_WHEEL, FoodGroups.of(DAIRY), false);
        // Fermented fish
        groups.add(com.mowmaster.projectcookbook.Registry.PCFermenting.RAKFISK, FoodGroups.of(PROTEIN), false);
        groups.add(com.mowmaster.projectcookbook.Registry.PCFermenting.SURSTROMMING, FoodGroups.of(PROTEIN), false);
        // Fermented grain
        groups.add(com.mowmaster.projectcookbook.Registry.PCFermenting.KVASS, FoodGroups.of(GRAIN, 0.7F, SUGAR, 0.3F), false);
        groups.add(com.mowmaster.projectcookbook.Registry.PCFermenting.BOZA, FoodGroups.of(GRAIN, 0.7F, SUGAR, 0.3F), false);
        groups.add(com.mowmaster.projectcookbook.Registry.PCFermenting.TARHANA_SOUP, FoodGroups.of(GRAIN, 0.6F, DAIRY, 0.4F), false);
        // Pickles
        for (var vegetable : List.of(com.mowmaster.projectcookbook.Registry.PCFermenting.PICKLED_BEETROOT, com.mowmaster.projectcookbook.Registry.PCFermenting.PICKLED_CARROTS,
                com.mowmaster.projectcookbook.Registry.PCFermenting.FERMENTED_CARROTS, com.mowmaster.projectcookbook.Registry.PCFermenting.PICKLED_MUSHROOMS,
                com.mowmaster.projectcookbook.Registry.PCFermenting.FERMENTED_KELP)) {
            groups.add(vegetable, FoodGroups.of(VEGETABLE), false);
        }
        groups.add(com.mowmaster.projectcookbook.Registry.PCFermenting.PICKLED_MELON_RIND, FoodGroups.of(FRUIT), false);
        groups.add(com.mowmaster.projectcookbook.Registry.PCFermenting.PICKLED_EGG, FoodGroups.of(PROTEIN), false);
        groups.add(com.mowmaster.projectcookbook.Registry.PCDairy.LASSI, FoodGroups.of(DAIRY, 0.7F, SUGAR, 0.3F), false);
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
        dishes.add(com.mowmaster.projectcookbook.Registry.PCItalian.NEAPOLITAN_PIZZA, DishData.of(4), false);
        dishes.add(com.mowmaster.projectcookbook.Registry.PCItalian.LASAGNA, DishData.of(4), false);
        dishes.add(Items.MUSHROOM_STEW.builtInRegistryHolder(), DishData.of(2), false);
        dishes.add(Items.BEETROOT_SOUP.builtInRegistryHolder(), DishData.of(2), false);
        dishes.add(FirstDraftItemRegistry.FIRSTDRAFT_BREAD_SOURDOUGH, DishData.of(3), false);
    }

    // What a finished pot of each dish looks like (Cooking/LiquidLook): its colour, and how see-through it is
    private void dishLooks() {
        var looks = builder(PCDataMaps.DISH_LOOKS);
        // Preserves: jams and butters thick, jelly and syrups clearer
        look(looks, com.mowmaster.projectcookbook.Registry.PCPreserving.SWEET_BERRY_JAM, 0xA0223A, 255);
        look(looks, com.mowmaster.projectcookbook.Registry.PCPreserving.GLOW_BERRY_JAM, 0xF0A030, 255);
        look(looks, com.mowmaster.projectcookbook.Registry.PCPreserving.APPLE_JELLY, 0xE8C060, 0xD0);
        look(looks, com.mowmaster.projectcookbook.Registry.PCPreserving.MELON_JAM, 0xE85A5A, 255);
        look(looks, com.mowmaster.projectcookbook.Registry.PCPreserving.APPLE_BUTTER, 0x8A4A1E, 255);
        look(looks, com.mowmaster.projectcookbook.Registry.PCPreserving.PUMPKIN_BUTTER, 0xC8701E, 255);
        look(looks, com.mowmaster.projectcookbook.Registry.PCPreserving.SYRUP_APPLE, 0xD8A040, 0xC0);
        look(looks, com.mowmaster.projectcookbook.Registry.PCPreserving.SYRUP_MELON_RIND, 0xB8D070, 0xC0);
        look(looks, com.mowmaster.projectcookbook.Registry.PCPreserving.SYRUP_CHORUS_FRUIT, 0x9A6AB0, 0xC0);
        // Soups and stews
        look(looks, Items.MUSHROOM_STEW.builtInRegistryHolder(), 0x8A6448, 255);
        look(looks, Items.BEETROOT_SOUP.builtInRegistryHolder(), 0x9A1E2A, 255);
        look(looks, Items.RABBIT_STEW.builtInRegistryHolder(), 0xA0683A, 255);
        look(looks, com.mowmaster.projectcookbook.Registry.PCAquaculture.FISH_HEAD_SOUP, 0xC8B898, 0xE0);
        look(looks, com.mowmaster.projectcookbook.Registry.PCAquaculture.SHARK_FIN_SOUP, 0xD8C890, 0xD0);
        look(looks, com.mowmaster.projectcookbook.Registry.PCAquaculture.TURTLE_SOUP, 0x6A7A3A, 0xE0);
        look(looks, com.mowmaster.projectcookbook.Registry.PCFermenting.TARHANA_SOUP, 0xD88A4A, 255);
        // Italian
        look(looks, com.mowmaster.projectcookbook.Registry.PCItalian.BROTH_BUCKET, 0xC9A35A, 0xD0);
        look(looks, com.mowmaster.projectcookbook.Registry.PCItalian.TOMATO_SAUCE, 0xB8281E, 255);
        look(looks, com.mowmaster.projectcookbook.Registry.PCItalian.SPAGHETTI_CARBONARA, 0xF0D890, 255);
        look(looks, com.mowmaster.projectcookbook.Registry.PCItalian.RISOTTO, 0xEADFB8, 255);
        look(looks, com.mowmaster.projectcookbook.Registry.PCItalian.RAGU_BOLOGNESE, 0x8A2A1A, 255);
        // Cheese curds in their whey
        look(looks, com.mowmaster.projectcookbook.Registry.PCDairy.MOZZARELLA, 0xF4F2EA, 255);
        look(looks, com.mowmaster.projectcookbook.Registry.PCDairy.RICOTTA, 0xF2EEE0, 255);
        // Wort, and food goo
        look(looks, com.mowmaster.projectcookbook.Registry.PCBrewing.WORT_BUCKET, 0x9A6A2A, 0xE0);
        look(looks, PCCooking.FOOD_GOO, 0x7A8A3A, 255);
    }

    private static void look(Builder<com.mowmaster.projectcookbook.Cooking.LiquidLook, Item> builder, Holder<Item> dish, int color, int alpha) {
        builder.add(dish, com.mowmaster.projectcookbook.Cooking.LiquidLook.of(color, alpha), false);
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
        for (var kind : com.mowmaster.projectcookbook.Aquaculture.FishKind.values()) {
            for (var cut : com.mowmaster.projectcookbook.Aquaculture.FishCut.values()) {
                if (cut.cooks()) temps.add(com.mowmaster.projectcookbook.Registry.PCAquaculture.cooked(kind, cut), ServingTemperature.hot(120), false);
            }
        }
        temps.add(com.mowmaster.projectcookbook.Registry.PCAquaculture.COOKED_TURTLE_MEAT, ServingTemperature.hot(150), false);
        for (var meat : com.mowmaster.projectcookbook.Registry.PCAquaculture.creatureMeats().values()) temps.add(meat, ServingTemperature.hot(120), false);
        temps.add(com.mowmaster.projectcookbook.Registry.PCAquaculture.FISH_HEAD_SOUP, ServingTemperature.hot(180), false);
        temps.add(com.mowmaster.projectcookbook.Registry.PCAquaculture.TURTLE_SOUP, ServingTemperature.hot(180), false);
        temps.add(com.mowmaster.projectcookbook.Registry.PCAquaculture.SHARK_FIN_SOUP, ServingTemperature.hot(180), false);
        temps.add(PCButchery.COOKED_BACON, ServingTemperature.hot(120), false);
        for (var cooked : List.of(PCButchery.COOKED_BRISKET, PCButchery.COOKED_RIBEYE, PCButchery.COOKED_SIRLOIN, PCButchery.COOKED_PORK_LOIN, PCButchery.COOKED_HAM,
                PCButchery.COOKED_LAMB_RACK, PCButchery.ROAST_LEG_OF_LAMB, PCButchery.COOKED_CHICKEN_BREAST, PCButchery.COOKED_DRUMSTICK,
                PCButchery.ROAST_LAMB_SHOULDER, PCButchery.COOKED_MUTTON_CHOP, PCButchery.ROAST_LEG_OF_MUTTON, PCButchery.COOKED_VEAL_CHOP, PCButchery.COOKED_VEAL_CUTLET, PCButchery.BRAISED_VEAL_SHANK)) {
            temps.add(cooked, ServingTemperature.hot(150), false);
        }
        temps.add(PCButchery.COOKED_T_BONE, ServingTemperature.hot(150), false);
        for (var dish : com.mowmaster.projectcookbook.Registry.PCItalian.dishes()) temps.add(dish, ServingTemperature.hot(180), false);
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
        // Smoking: every meat and fish that fries also smokes (fry() adds it), into the same cooked result, over 1 to 3
        // days by how thick it is (its frying time / 15 seconds a day). Cheese wheels take 1 day of cold smoke (longer
        // the older the wheel: SmokedFood).
        smoking = builder(PCDataMaps.SMOKING);
        smoking.add(com.mowmaster.projectcookbook.Registry.PCDairy.CHEESE_WHEEL, com.mowmaster.projectcookbook.Smoking.SmokingRecipe.cheese(1.0F), false);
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
        fry(frying, Items.TURTLE_EGG, PCCooking.FRIED_EGG.get(), 12);
        for (var kind : com.mowmaster.projectcookbook.Aquaculture.FishKind.values()) {
            for (var cut : com.mowmaster.projectcookbook.Aquaculture.FishCut.values()) {
                if (cut.cooks()) fry(frying, com.mowmaster.projectcookbook.Registry.PCAquaculture.cut(kind, cut).get(), com.mowmaster.projectcookbook.Registry.PCAquaculture.cooked(kind, cut).get(), cut == com.mowmaster.projectcookbook.Aquaculture.FishCut.TAIL ? 15 : 20);
            }
        }
        fry(frying, com.mowmaster.projectcookbook.Registry.PCAquaculture.TURTLE_MEAT.get(), com.mowmaster.projectcookbook.Registry.PCAquaculture.COOKED_TURTLE_MEAT.get(), 35);
        for (var meat : com.mowmaster.projectcookbook.Registry.PCAquaculture.creatureMeats().entrySet()) fry(frying, meat.getKey().get(), meat.getValue().get(), 20);
        fry(frying, PCButchery.RAW_BACON.get(), PCButchery.COOKED_BACON.get(), 15);
        fry(frying, PCButchery.BRISKET.get(), PCButchery.COOKED_BRISKET.get(), 40);
        fry(frying, PCButchery.RIBEYE.get(), PCButchery.COOKED_RIBEYE.get(), 35);
        fry(frying, PCButchery.T_BONE.get(), PCButchery.COOKED_T_BONE.get(), 40);
        frying.add(com.mowmaster.projectcookbook.Registry.PCItalian.SEASONED_T_BONE, new FryingRecipe(new ItemStackTemplate(com.mowmaster.projectcookbook.Registry.PCItalian.BISTECCA.get()), 40), false);
        fry(frying, PCButchery.SIRLOIN.get(), PCButchery.COOKED_SIRLOIN.get(), 32);
        fry(frying, PCButchery.PORK_LOIN.get(), PCButchery.COOKED_PORK_LOIN.get(), 30);
        fry(frying, PCButchery.RAW_HAM.get(), PCButchery.COOKED_HAM.get(), 40);
        fry(frying, PCButchery.LAMB_RACK.get(), PCButchery.COOKED_LAMB_RACK.get(), 30);
        fry(frying, PCButchery.LEG_OF_LAMB.get(), PCButchery.ROAST_LEG_OF_LAMB.get(), 40);
        fry(frying, PCButchery.LAMB_SHOULDER.get(), PCButchery.ROAST_LAMB_SHOULDER.get(), 35);
        fry(frying, PCButchery.MUTTON_CHOP.get(), PCButchery.COOKED_MUTTON_CHOP.get(), 30);
        fry(frying, PCButchery.LEG_OF_MUTTON.get(), PCButchery.ROAST_LEG_OF_MUTTON.get(), 40);
        fry(frying, PCButchery.VEAL_CHOP.get(), PCButchery.COOKED_VEAL_CHOP.get(), 30);
        fry(frying, PCButchery.VEAL_CUTLET.get(), PCButchery.COOKED_VEAL_CUTLET.get(), 25);
        fry(frying, PCButchery.VEAL_SHANK.get(), PCButchery.BRAISED_VEAL_SHANK.get(), 45);
        fry(frying, PCButchery.CHICKEN_BREAST.get(), PCButchery.COOKED_CHICKEN_BREAST.get(), 22);
        fry(frying, PCButchery.DRUMSTICK.get(), PCButchery.COOKED_DRUMSTICK.get(), 20);

        // Steaks and chops cook by degrees (rare, medium, well done) and are best at one: vanilla meat well done, the
        // butcher's prime cuts medium. Poultry, fish and slow cuts (brisket, ham, roasts) just cook until done.
        var preference = builder(PCDataMaps.COOK_PREFERENCE);
        var wellDone = new com.mowmaster.projectcookbook.Cooking.CookPreference(com.mowmaster.projectcookbook.Cooking.CookPreference.Degree.WELL_DONE);
        var medium = new com.mowmaster.projectcookbook.Cooking.CookPreference(com.mowmaster.projectcookbook.Cooking.CookPreference.Degree.MEDIUM);
        for (Item item : List.of(Items.BEEF, Items.PORKCHOP, Items.MUTTON, PCButchery.PORK_LOIN.get(), PCButchery.MUTTON_CHOP.get(), PCButchery.VEAL_CUTLET.get())) {
            preference.add(item.builtInRegistryHolder(), wellDone, false);
        }
        for (Item item : List.of(PCButchery.RIBEYE.get(), PCButchery.SIRLOIN.get(), PCButchery.LAMB_RACK.get(), PCButchery.VEAL_CHOP.get(), PCButchery.T_BONE.get(), com.mowmaster.projectcookbook.Registry.PCItalian.SEASONED_T_BONE.get())) {
            preference.add(item.builtInRegistryHolder(), medium, false);
        }

        // The cookbook: meat and fish fried in the skillet (the first recipes; more stations follow)
        var cookbook = builder(PCDataMaps.COOKBOOK);
        java.util.Map<Item, Item> skilletMeat = new java.util.LinkedHashMap<>();
        skilletMeat.put(Items.COOKED_BEEF, Items.BEEF);
        skilletMeat.put(Items.COOKED_PORKCHOP, Items.PORKCHOP);
        skilletMeat.put(Items.COOKED_MUTTON, Items.MUTTON);
        skilletMeat.put(Items.COOKED_CHICKEN, Items.CHICKEN);
        skilletMeat.put(Items.COOKED_RABBIT, Items.RABBIT);
        skilletMeat.put(PCButchery.COOKED_BACON.get(), PCButchery.RAW_BACON.get());
        skilletMeat.put(PCButchery.COOKED_RIBEYE.get(), PCButchery.RIBEYE.get());
        skilletMeat.put(PCButchery.COOKED_T_BONE.get(), PCButchery.T_BONE.get());
        skilletMeat.put(PCButchery.COOKED_SIRLOIN.get(), PCButchery.SIRLOIN.get());
        skilletMeat.put(PCButchery.COOKED_PORK_LOIN.get(), PCButchery.PORK_LOIN.get());
        skilletMeat.put(PCButchery.COOKED_LAMB_RACK.get(), PCButchery.LAMB_RACK.get());
        skilletMeat.put(PCButchery.COOKED_MUTTON_CHOP.get(), PCButchery.MUTTON_CHOP.get());
        skilletMeat.put(PCButchery.COOKED_VEAL_CHOP.get(), PCButchery.VEAL_CHOP.get());
        skilletMeat.put(PCButchery.COOKED_VEAL_CUTLET.get(), PCButchery.VEAL_CUTLET.get());
        skilletMeat.put(PCButchery.COOKED_CHICKEN_BREAST.get(), PCButchery.CHICKEN_BREAST.get());
        skilletMeat.put(PCButchery.COOKED_DRUMSTICK.get(), PCButchery.DRUMSTICK.get());
        for (var entry : skilletMeat.entrySet()) {
            cookbook.add(entry.getKey().builtInRegistryHolder(), new com.mowmaster.projectcookbook.Cookbook.CookbookRecipe(com.mowmaster.projectcookbook.Cookbook.CookbookCategory.MEAT,
                    com.mowmaster.projectcookbook.Cookbook.CookbookRecipe.Station.SKILLET, List.of(com.mowmaster.projectcookbook.Cookbook.CookbookRecipe.Step.of(entry.getValue(), 1)), 1), false);
        }
        for (Item[] fish : new Item[][]{{Items.COOKED_COD, Items.COD}, {Items.COOKED_SALMON, Items.SALMON}}) {
            cookbook.add(fish[0].builtInRegistryHolder(), new com.mowmaster.projectcookbook.Cookbook.CookbookRecipe(com.mowmaster.projectcookbook.Cookbook.CookbookCategory.FISH,
                    com.mowmaster.projectcookbook.Cookbook.CookbookRecipe.Station.SKILLET, List.of(com.mowmaster.projectcookbook.Cookbook.CookbookRecipe.Step.of(fish[1], 1)), 1), false);
        }

        // Foraging: mushroom caps fry (not smoked: added directly, not through fry())
        frying.add(com.mowmaster.projectcookbook.Registry.PCForaging.BROWN_MUSHROOM_CAP, new FryingRecipe(new ItemStackTemplate(com.mowmaster.projectcookbook.Registry.PCForaging.COOKED_BROWN_MUSHROOM_CAP.get()), 10), false);
        frying.add(com.mowmaster.projectcookbook.Registry.PCForaging.RED_MUSHROOM_CAP, new FryingRecipe(new ItemStackTemplate(com.mowmaster.projectcookbook.Registry.PCForaging.COOKED_RED_MUSHROOM_CAP.get()), 12), false);
        frying.add(com.mowmaster.projectcookbook.Registry.PCForaging.CRIMSON_CAP, new FryingRecipe(new ItemStackTemplate(com.mowmaster.projectcookbook.Registry.PCForaging.COOKED_CRIMSON_CAP.get()), 12), false);
        frying.add(com.mowmaster.projectcookbook.Registry.PCForaging.WARPED_CAP, new FryingRecipe(new ItemStackTemplate(com.mowmaster.projectcookbook.Registry.PCForaging.COOKED_WARPED_CAP.get()), 12), false);
        // Nuts roast and shoots and pads cook in a pan
        frying.add(com.mowmaster.projectcookbook.Registry.PCForaging.ACORNS, new FryingRecipe(new ItemStackTemplate(com.mowmaster.projectcookbook.Registry.PCForaging.ROASTED_ACORNS.get()), 8), false);
        frying.add(com.mowmaster.projectcookbook.Registry.PCForaging.PINE_NUTS, new FryingRecipe(new ItemStackTemplate(com.mowmaster.projectcookbook.Registry.PCForaging.ROASTED_PINE_NUTS.get()), 8), false);
        frying.add(com.mowmaster.projectcookbook.Registry.PCForaging.BEECHNUTS, new FryingRecipe(new ItemStackTemplate(com.mowmaster.projectcookbook.Registry.PCForaging.ROASTED_BEECHNUTS.get()), 8), false);
        frying.add(com.mowmaster.projectcookbook.Registry.PCForaging.BAMBOO_SHOOT, new FryingRecipe(new ItemStackTemplate(com.mowmaster.projectcookbook.Registry.PCForaging.COOKED_BAMBOO_SHOOT.get()), 15), false);
        frying.add(com.mowmaster.projectcookbook.Registry.PCForaging.NOPAL, new FryingRecipe(new ItemStackTemplate(com.mowmaster.projectcookbook.Registry.PCForaging.GRILLED_NOPAL.get()), 12), false);
        // Pantry: ingredients kept in kitchen containers (colour, label letter, kind). Salt is the first spice.
        var pantry = builder(PCDataMaps.PANTRY);
        pantry.add(FirstDraftItemRegistry.FIRSTDRAFT_SALT, new com.mowmaster.projectcookbook.Pantry.PantryIngredient(0xF4F3EE, "s",
                com.mowmaster.projectcookbook.Pantry.PantryIngredient.Kind.SPICE), false);
        // Bulk: flour and sugar, for canisters and bags
        pantry.add(FirstDraftItemRegistry.FIRSTDRAFT_FLOUR_WHEAT_WHOLE, new com.mowmaster.projectcookbook.Pantry.PantryIngredient(0xE8DCC0, "f",
                com.mowmaster.projectcookbook.Pantry.PantryIngredient.Kind.BULK), false);
        pantry.add(Items.SUGAR.builtInRegistryHolder(), new com.mowmaster.projectcookbook.Pantry.PantryIngredient(0xFAFAF4, "su",
                com.mowmaster.projectcookbook.Pantry.PantryIngredient.Kind.BULK), false);
        // Ground in a quern: herbs and cocoa
        pantry.add(com.mowmaster.projectcookbook.Registry.PCPantry.GROUND_HERBS, new com.mowmaster.projectcookbook.Pantry.PantryIngredient(0x6F7F3A, "h",
                com.mowmaster.projectcookbook.Pantry.PantryIngredient.Kind.SPICE), false);
        pantry.add(com.mowmaster.projectcookbook.Registry.PCPantry.COCOA_POWDER, new com.mowmaster.projectcookbook.Pantry.PantryIngredient(0x6B4429, "c",
                com.mowmaster.projectcookbook.Pantry.PantryIngredient.Kind.SPICE), false);
        // Italian seasoning: a spice blend
        pantry.add(PCCooking.ITALIAN_SEASONING, new com.mowmaster.projectcookbook.Pantry.PantryIngredient(0x6E7A3E, "is", com.mowmaster.projectcookbook.Pantry.PantryIngredient.Kind.SPICE), false);
        // Field crops in the pantry: rice (bulk), saffron, black pepper and the ground peppers (spices)
        pantry.add(com.mowmaster.projectcookbook.Registry.PCCrops.PRODUCE.get(com.mowmaster.projectcookbook.Registry.PCCrops.Crop.RICE), new com.mowmaster.projectcookbook.Pantry.PantryIngredient(0xF2EFE6, "ri", com.mowmaster.projectcookbook.Pantry.PantryIngredient.Kind.BULK), false);
        pantry.add(com.mowmaster.projectcookbook.Registry.PCCrops.PRODUCE.get(com.mowmaster.projectcookbook.Registry.PCCrops.Crop.SAFFRON), new com.mowmaster.projectcookbook.Pantry.PantryIngredient(0xD9541E, "sf", com.mowmaster.projectcookbook.Pantry.PantryIngredient.Kind.SPICE), false);
        pantry.add(com.mowmaster.projectcookbook.Registry.PCCrops.GROUND_BLACK_PEPPER, new com.mowmaster.projectcookbook.Pantry.PantryIngredient(0x3A332C, "bp", com.mowmaster.projectcookbook.Pantry.PantryIngredient.Kind.SPICE), false);
        pantry.add(com.mowmaster.projectcookbook.Registry.PCCrops.CRUSHED_RED_PEPPER, new com.mowmaster.projectcookbook.Pantry.PantryIngredient(0xB5301E, "rp", com.mowmaster.projectcookbook.Pantry.PantryIngredient.Kind.SPICE), false);
        pantry.add(com.mowmaster.projectcookbook.Registry.PCCrops.CAYENNE_POWDER, new com.mowmaster.projectcookbook.Pantry.PantryIngredient(0xC9461F, "cy", com.mowmaster.projectcookbook.Pantry.PantryIngredient.Kind.SPICE), false);
        // Herbs: crushed, a spice (their colour and label letter)
        for (var herb : com.mowmaster.projectcookbook.Registry.PCHerbs.Herb.values()) {
            pantry.add(com.mowmaster.projectcookbook.Registry.PCHerbs.CRUSHED.get(herb), new com.mowmaster.projectcookbook.Pantry.PantryIngredient(herb.color(), herb.label(),
                    com.mowmaster.projectcookbook.Pantry.PantryIngredient.Kind.SPICE), false);
        }
        // The quern: what it grinds, and how many units one gives at each quality (grain 1/4/8/16/32, herbs and spices 1/2/4/6/8)
        var milling = builder(PCDataMaps.MILLING);
        milling.add(Items.WHEAT.builtInRegistryHolder(), new com.mowmaster.projectcookbook.Milling.MillingRecipe(
                new ItemStackTemplate(FirstDraftItemRegistry.FIRSTDRAFT_FLOUR_WHEAT_WHOLE.get()), com.mowmaster.projectcookbook.Milling.MillingRecipe.GRAIN), false);
        milling.add(Items.SUGAR_CANE.builtInRegistryHolder(), new com.mowmaster.projectcookbook.Milling.MillingRecipe(
                new ItemStackTemplate(Items.SUGAR), com.mowmaster.projectcookbook.Milling.MillingRecipe.SPICE), false);
        milling.add(com.mowmaster.projectcookbook.Registry.PCPantry.DRIED_HERBS, new com.mowmaster.projectcookbook.Milling.MillingRecipe(
                new ItemStackTemplate(com.mowmaster.projectcookbook.Registry.PCPantry.GROUND_HERBS.get()), com.mowmaster.projectcookbook.Milling.MillingRecipe.SPICE), false);
        for (var herb : com.mowmaster.projectcookbook.Registry.PCHerbs.Herb.values()) {
            milling.add(com.mowmaster.projectcookbook.Registry.PCHerbs.DRIED.get(herb), new com.mowmaster.projectcookbook.Milling.MillingRecipe(
                    new ItemStackTemplate(com.mowmaster.projectcookbook.Registry.PCHerbs.CRUSHED.get(herb).get()), com.mowmaster.projectcookbook.Milling.MillingRecipe.SPICE), false);
        }
        milling.add(com.mowmaster.projectcookbook.Registry.PCCrops.DRIED_CHILI_PEPPER, new com.mowmaster.projectcookbook.Milling.MillingRecipe(new ItemStackTemplate(com.mowmaster.projectcookbook.Registry.PCCrops.CRUSHED_RED_PEPPER.get()), com.mowmaster.projectcookbook.Milling.MillingRecipe.SPICE), false);
        milling.add(com.mowmaster.projectcookbook.Registry.PCCrops.DRIED_CAYENNE_PEPPER, new com.mowmaster.projectcookbook.Milling.MillingRecipe(new ItemStackTemplate(com.mowmaster.projectcookbook.Registry.PCCrops.CAYENNE_POWDER.get()), com.mowmaster.projectcookbook.Milling.MillingRecipe.SPICE), false);
        milling.add(com.mowmaster.projectcookbook.Registry.PCCrops.PRODUCE.get(com.mowmaster.projectcookbook.Registry.PCCrops.Crop.BLACK_PEPPER), new com.mowmaster.projectcookbook.Milling.MillingRecipe(new ItemStackTemplate(com.mowmaster.projectcookbook.Registry.PCCrops.GROUND_BLACK_PEPPER.get()), com.mowmaster.projectcookbook.Milling.MillingRecipe.SPICE), false);
        milling.add(Items.COCOA_BEANS.builtInRegistryHolder(), new com.mowmaster.projectcookbook.Milling.MillingRecipe(
                new ItemStackTemplate(com.mowmaster.projectcookbook.Registry.PCPantry.COCOA_POWDER.get()), com.mowmaster.projectcookbook.Milling.MillingRecipe.SPICE), false);
        // Wild plants a knife cuts food from: block -> food, how many, days to regrow
        var wild = builder(PCDataMaps.FORAGE);
        forage(wild, Blocks.SHORT_GRASS, com.mowmaster.projectcookbook.Registry.PCForaging.WILD_GREENS.get(), 1, 2, 0.5F);
        forage(wild, Blocks.TALL_GRASS, com.mowmaster.projectcookbook.Registry.PCForaging.WILD_GREENS.get(), 1, 3, 0.5F);
        forage(wild, Blocks.FERN, com.mowmaster.projectcookbook.Registry.PCForaging.FIDDLEHEADS.get(), 1, 2, 1.0F);
        forage(wild, Blocks.LARGE_FERN, com.mowmaster.projectcookbook.Registry.PCForaging.FIDDLEHEADS.get(), 1, 3, 1.0F);
        forage(wild, Blocks.DANDELION, com.mowmaster.projectcookbook.Registry.PCForaging.DANDELION_GREENS.get(), 1, 2, 1.0F);
        for (var flower : List.of(Blocks.POPPY, Blocks.CORNFLOWER, Blocks.OXEYE_DAISY,
                Blocks.AZURE_BLUET, Blocks.BLUE_ORCHID, Blocks.RED_TULIP,
                Blocks.ORANGE_TULIP, Blocks.WHITE_TULIP, Blocks.PINK_TULIP)) {
            forage(wild, flower, com.mowmaster.projectcookbook.Registry.PCForaging.EDIBLE_FLOWERS.get(), 1, 1, 1.0F);
        }
        for (var sea : List.of(Blocks.SEAGRASS, Blocks.TALL_SEAGRASS,
                Blocks.KELP, Blocks.KELP_PLANT)) {
            forage(wild, sea, com.mowmaster.projectcookbook.Registry.PCForaging.SEA_GREENS.get(), 1, 2, 0.75F);
        }
        forage(wild, Blocks.BROWN_MUSHROOM, com.mowmaster.projectcookbook.Registry.PCForaging.BROWN_MUSHROOM_CAP.get(), 1, 2, 1.5F);
        forage(wild, Blocks.RED_MUSHROOM, com.mowmaster.projectcookbook.Registry.PCForaging.RED_MUSHROOM_CAP.get(), 1, 2, 1.5F);
        forage(wild, Blocks.CRIMSON_FUNGUS, com.mowmaster.projectcookbook.Registry.PCForaging.CRIMSON_CAP.get(), 1, 2, 1.5F);
        forage(wild, Blocks.WARPED_FUNGUS, com.mowmaster.projectcookbook.Registry.PCForaging.WARPED_CAP.get(), 1, 2, 1.5F);
        // Nuts from natural (not placed) leaves: oak and dark oak acorns, spruce pine nuts, birch beechnuts
        forage(wild, Blocks.OAK_LEAVES, com.mowmaster.projectcookbook.Registry.PCForaging.ACORNS.get(), 1, 2, 2.0F);
        forage(wild, Blocks.DARK_OAK_LEAVES, com.mowmaster.projectcookbook.Registry.PCForaging.ACORNS.get(), 1, 2, 2.0F);
        forage(wild, Blocks.SPRUCE_LEAVES, com.mowmaster.projectcookbook.Registry.PCForaging.PINE_NUTS.get(), 1, 2, 2.0F);
        forage(wild, Blocks.BIRCH_LEAVES, com.mowmaster.projectcookbook.Registry.PCForaging.BEECHNUTS.get(), 1, 2, 2.0F);
        // Shoots and pads
        forage(wild, Blocks.BAMBOO, com.mowmaster.projectcookbook.Registry.PCForaging.BAMBOO_SHOOT.get(), 1, 1, 1.0F);
        forage(wild, Blocks.CACTUS, com.mowmaster.projectcookbook.Registry.PCForaging.NOPAL.get(), 1, 2, 2.0F);
        forage(wild, Blocks.SUGAR_CANE, com.mowmaster.projectcookbook.Registry.PCForaging.SUGAR_CANE_ROOT.get(), 1, 1, 1.5F);
        forage(wild, Blocks.LILY_PAD, com.mowmaster.projectcookbook.Registry.PCForaging.LILY_PAD_STEM.get(), 1, 1, 1.0F);

        // Cutting board: item -> pieces, and chops
        var chopping = builder(PCDataMaps.CHOPPING);
        Item trencher = PCBlocks.PLATE_ITEMS.get(PlateTier.TRENCHER).get();
        chopping.add(Items.BREAD.builtInRegistryHolder(), new ChoppingRecipe(new ItemStackTemplate(trencher, 2), 4), false);
        chopping.add(FirstDraftItemRegistry.FIRSTDRAFT_BREAD_SOURDOUGH, new ChoppingRecipe(new ItemStackTemplate(trencher, 2), 4), false);
        // An apple cuts into 4 slices in 2 chops (a stack can go on the board: one is cut at a time)
        chopping.add(Items.APPLE.builtInRegistryHolder(), new ChoppingRecipe(new ItemStackTemplate(PCCooking.APPLE_SLICE.get(), 4), 2), false);
        // Produce cut the plain way: tomatoes and onions into slices (2 cuts, 4), garlic minced (3, 6), celery chopped (3, 6),
        // carrots diced (3, 6); diced tomatoes and onions come from a cookbook recipe set on the board
        chopping.add(com.mowmaster.projectcookbook.Registry.PCCrops.PRODUCE.get(com.mowmaster.projectcookbook.Registry.PCCrops.Crop.TOMATO), new ChoppingRecipe(new ItemStackTemplate(com.mowmaster.projectcookbook.Registry.PCCrops.TOMATO_SLICES.get(), 4), 2), false);
        chopping.add(com.mowmaster.projectcookbook.Registry.PCCrops.PRODUCE.get(com.mowmaster.projectcookbook.Registry.PCCrops.Crop.ONION), new ChoppingRecipe(new ItemStackTemplate(com.mowmaster.projectcookbook.Registry.PCCrops.SLICED_ONION.get(), 4), 2), false);
        chopping.add(com.mowmaster.projectcookbook.Registry.PCCrops.PRODUCE.get(com.mowmaster.projectcookbook.Registry.PCCrops.Crop.GARLIC), new ChoppingRecipe(new ItemStackTemplate(com.mowmaster.projectcookbook.Registry.PCCrops.MINCED_GARLIC.get(), 6), 3), false);
        chopping.add(com.mowmaster.projectcookbook.Registry.PCCrops.PRODUCE.get(com.mowmaster.projectcookbook.Registry.PCCrops.Crop.CELERY), new ChoppingRecipe(new ItemStackTemplate(com.mowmaster.projectcookbook.Registry.PCCrops.CHOPPED_CELERY.get(), 6), 3), false);
        chopping.add(Items.CARROT.builtInRegistryHolder(), new ChoppingRecipe(new ItemStackTemplate(com.mowmaster.projectcookbook.Registry.PCCrops.DICED_CARROT.get(), 6), 3), false);
        // Beef cut fine into ground beef (12 cuts); pork belly sliced into bacon
        chopping.add(Items.BEEF.builtInRegistryHolder(), new ChoppingRecipe(new ItemStackTemplate(PCButchery.GROUND_BEEF.get(), 2), 12), false);
        chopping.add(PCButchery.PORK_BELLY, new ChoppingRecipe(new ItemStackTemplate(PCButchery.RAW_BACON.get(), 3), 3), false);
        chopping.add(Items.MELON.builtInRegistryHolder(), new ChoppingRecipe(new ItemStackTemplate(Items.MELON_SLICE, 9), 3), false);
        chopping.add(com.mowmaster.projectcookbook.Registry.PCDairy.CHEESE_WHEEL, new ChoppingRecipe(new ItemStackTemplate(com.mowmaster.projectcookbook.Registry.PCDairy.CHEESE_WEDGE.get(), com.mowmaster.projectcookbook.Dairy.CheeseWheelItem.WEDGES), 4), false);

        // Cooking pot recipes, in the cookbook: ingredients (key unless optional), servings, seconds, and the liquid (units:
        // a bucket 16, a bottle 4). More liquid makes more, weaker servings; more of an ingredient, stronger ones.
        var potBook = builder(PCDataMaps.COOKBOOK);
        var water = new com.mowmaster.projectcookbook.Cookbook.CookbookRecipe.Liquid(PotLiquidSource.WATER, PotLiquidSource.BOTTLE);
        // Preserving: jams and jellies (fruit and 2 sugar, 3 jars), fruit butters (cooked down long and slow), and fruit
        // simmered in syrup for candying (taken by hand). Jars are served into glass bottles (their use remainder).
        potBook.add(com.mowmaster.projectcookbook.Registry.PCPreserving.SWEET_BERRY_JAM, pot(PRESERVES, 3, 40, water, step(Items.SWEET_BERRIES, 4), step(Items.SUGAR, 2)), false);
        potBook.add(com.mowmaster.projectcookbook.Registry.PCPreserving.GLOW_BERRY_JAM, pot(PRESERVES, 3, 40, water, step(Items.GLOW_BERRIES, 4), step(Items.SUGAR, 2)), false);
        potBook.add(com.mowmaster.projectcookbook.Registry.PCPreserving.APPLE_JELLY, pot(PRESERVES, 3, 50, water, step(PCCooking.APPLE_SLICE.get(), 12), step(Items.SUGAR, 2)), false);
        potBook.add(com.mowmaster.projectcookbook.Registry.PCPreserving.MELON_JAM, pot(PRESERVES, 3, 40, water, step(Items.MELON_SLICE, 4), step(Items.SUGAR, 2)), false);
        potBook.add(com.mowmaster.projectcookbook.Registry.PCPreserving.APPLE_BUTTER, pot(PRESERVES, 3, 120, water, step(PCCooking.APPLE_SLICE.get(), 16), step(Items.SUGAR, 2)), false);
        potBook.add(com.mowmaster.projectcookbook.Registry.PCPreserving.PUMPKIN_BUTTER, pot(PRESERVES, 3, 120, water, step(Items.PUMPKIN, 1), step(PCCooking.APPLE_SLICE.get(), 4), step(Items.SUGAR, 2)), false);
        potBook.add(com.mowmaster.projectcookbook.Registry.PCPreserving.SYRUP_APPLE, pot(PRESERVES, 4, 30, water, step(PCCooking.APPLE_SLICE.get(), 8), step(Items.SUGAR, 2)), false);
        potBook.add(com.mowmaster.projectcookbook.Registry.PCPreserving.SYRUP_MELON_RIND, pot(PRESERVES, 4, 30, water, step(Items.MELON_SLICE, 3), step(Items.SUGAR, 2)), false);
        potBook.add(com.mowmaster.projectcookbook.Registry.PCPreserving.SYRUP_CHORUS_FRUIT, pot(PRESERVES, 4, 30, water, step(Items.CHORUS_FRUIT, 2), step(Items.SUGAR, 2)), false);
        potBook.add(Items.MUSHROOM_STEW.builtInRegistryHolder(), pot(SOUPS, 3, 30, water, step(Items.BROWN_MUSHROOM, 2), step(Items.RED_MUSHROOM, 2)), false);
        potBook.add(Items.BEETROOT_SOUP.builtInRegistryHolder(), pot(SOUPS, 3, 30, water, step(Items.BEETROOT, 6)), false);
        potBook.add(Items.RABBIT_STEW.builtInRegistryHolder(), pot(SOUPS, 2, 40, water, step(Items.COOKED_RABBIT, 1), step(Items.CARROT, 1), step(Items.BAKED_POTATO, 1),
                new com.mowmaster.projectcookbook.Cookbook.CookbookRecipe.Step(Ingredient.of(Items.BROWN_MUSHROOM, Items.RED_MUSHROOM), 1, true)), false);

        // Bait for our fishing rods: how much sooner fish bite (ticks), and luck
        var bait = builder(PCDataMaps.BAIT);
        bait.add(Items.ROTTEN_FLESH.builtInRegistryHolder(), new com.mowmaster.projectcookbook.Aquaculture.Fishing.Bait(20, 0), false);
        bait.add(Items.SPIDER_EYE.builtInRegistryHolder(), new com.mowmaster.projectcookbook.Aquaculture.Fishing.Bait(20, 1), false);
        bait.add(Items.SLIME_BALL.builtInRegistryHolder(), new com.mowmaster.projectcookbook.Aquaculture.Fishing.Bait(30, 0), false);
        bait.add(Items.FERMENTED_SPIDER_EYE.builtInRegistryHolder(), new com.mowmaster.projectcookbook.Aquaculture.Fishing.Bait(30, 1), false);
        bait.add(com.mowmaster.projectcookbook.Registry.PCAquaculture.FISH_FOOD, new com.mowmaster.projectcookbook.Aquaculture.Fishing.Bait(40, 0), false);
        for (var kind : com.mowmaster.projectcookbook.Aquaculture.FishKind.values()) {
            bait.add(com.mowmaster.projectcookbook.Registry.PCAquaculture.cut(kind, com.mowmaster.projectcookbook.Aquaculture.FishCut.TAIL), new com.mowmaster.projectcookbook.Aquaculture.Fishing.Bait(30, 1), false);
            bait.add(com.mowmaster.projectcookbook.Registry.PCAquaculture.cut(kind, com.mowmaster.projectcookbook.Aquaculture.FishCut.HEAD), new com.mowmaster.projectcookbook.Aquaculture.Fishing.Bait(20, 1), false);
        }
        bait.add(com.mowmaster.projectcookbook.Registry.PCAquaculture.SQUID_TENTACLES, new com.mowmaster.projectcookbook.Aquaculture.Fishing.Bait(40, 1), false);
        bait.add(com.mowmaster.projectcookbook.Registry.PCAquaculture.GLOW_SQUID_TENTACLES, new com.mowmaster.projectcookbook.Aquaculture.Fishing.Bait(40, 2), false);

        // Pickling in a jar: in vinegar (pickled) and/or in brine (fermented)
        var pickling = builder(PCDataMaps.PICKLING);
        pickling.add(Items.BEETROOT.builtInRegistryHolder(), com.mowmaster.projectcookbook.Fermenting.Pickling.pickled(com.mowmaster.projectcookbook.Registry.PCFermenting.PICKLED_BEETROOT), false);
        pickling.add(Items.CARROT.builtInRegistryHolder(), com.mowmaster.projectcookbook.Fermenting.Pickling.both(com.mowmaster.projectcookbook.Registry.PCFermenting.PICKLED_CARROTS, com.mowmaster.projectcookbook.Registry.PCFermenting.FERMENTED_CARROTS), false);
        pickling.add(Items.EGG.builtInRegistryHolder(), com.mowmaster.projectcookbook.Fermenting.Pickling.pickled(com.mowmaster.projectcookbook.Registry.PCFermenting.PICKLED_EGG), false);
        pickling.add(Items.TURTLE_EGG.builtInRegistryHolder(), com.mowmaster.projectcookbook.Fermenting.Pickling.pickled(com.mowmaster.projectcookbook.Registry.PCFermenting.PICKLED_EGG), false);
        pickling.add(Items.BROWN_MUSHROOM.builtInRegistryHolder(), com.mowmaster.projectcookbook.Fermenting.Pickling.pickled(com.mowmaster.projectcookbook.Registry.PCFermenting.PICKLED_MUSHROOMS), false);
        pickling.add(Items.RED_MUSHROOM.builtInRegistryHolder(), com.mowmaster.projectcookbook.Fermenting.Pickling.pickled(com.mowmaster.projectcookbook.Registry.PCFermenting.PICKLED_MUSHROOMS), false);
        pickling.add(Items.MELON_SLICE.builtInRegistryHolder(), com.mowmaster.projectcookbook.Fermenting.Pickling.pickled(com.mowmaster.projectcookbook.Registry.PCFermenting.PICKLED_MELON_RIND), false);
        pickling.add(Items.KELP.builtInRegistryHolder(), com.mowmaster.projectcookbook.Fermenting.Pickling.fermented(com.mowmaster.projectcookbook.Registry.PCFermenting.FERMENTED_KELP), false);
        pickling.add(Items.SEA_PICKLE.builtInRegistryHolder(), com.mowmaster.projectcookbook.Fermenting.Pickling.pickled(com.mowmaster.projectcookbook.Registry.PCAquaculture.PICKLED_SEA_PICKLES), false);

        // Fish head soup (any fish's heads, with kelp) and turtle soup (with seagrass)
        List<net.minecraft.world.level.ItemLike> heads = new java.util.ArrayList<>();
        for (var kind : com.mowmaster.projectcookbook.Aquaculture.FishKind.values()) heads.add(com.mowmaster.projectcookbook.Registry.PCAquaculture.cut(kind, com.mowmaster.projectcookbook.Aquaculture.FishCut.HEAD).get());
        potBook.add(com.mowmaster.projectcookbook.Registry.PCAquaculture.FISH_HEAD_SOUP, pot(SOUPS, 3, 40, water,
                new com.mowmaster.projectcookbook.Cookbook.CookbookRecipe.Step(Ingredient.of(heads.toArray(net.minecraft.world.level.ItemLike[]::new)), 2, true),
                new com.mowmaster.projectcookbook.Cookbook.CookbookRecipe.Step(Ingredient.of(Items.KELP, Items.DRIED_KELP), 1, true)), false);
        potBook.add(com.mowmaster.projectcookbook.Registry.PCAquaculture.SHARK_FIN_SOUP, pot(SOUPS, 3, 50, water, step(com.mowmaster.projectcookbook.Registry.PCAquaculture.SHARK_FIN.get(), 2),
                new com.mowmaster.projectcookbook.Cookbook.CookbookRecipe.Step(Ingredient.of(Items.BROWN_MUSHROOM, Items.RED_MUSHROOM), 1, true)), false);
        potBook.add(com.mowmaster.projectcookbook.Registry.PCAquaculture.TURTLE_SOUP, pot(SOUPS, 3, 45, water, step(com.mowmaster.projectcookbook.Registry.PCAquaculture.TURTLE_MEAT.get(), 2), step(Items.SEAGRASS, 1)), false);

        // Tarhana soup: dried tarhana simmered in water
        potBook.add(com.mowmaster.projectcookbook.Registry.PCFermenting.TARHANA_SOUP, pot(SOUPS, 3, 30, water, step(com.mowmaster.projectcookbook.Registry.PCFermenting.TARHANA.get(), 2)), false);

        // Prepared on the cutting board: apple slices (an apple cuts into 4), for jellies, butters and syrups
        potBook.add(PCCooking.APPLE_SLICE, com.mowmaster.projectcookbook.Cookbook.CookbookRecipe.prepared(com.mowmaster.projectcookbook.Cookbook.CookbookCategory.SIDES,
                com.mowmaster.projectcookbook.Cookbook.CookbookRecipe.Station.CUTTING_BOARD, List.of(step(Items.APPLE, 1)), 4, 2, null, null), false);

        // Mixed in the bowl: dough (flour, salt and a bottle of water), noodle dough (flour and eggs), and Italian seasoning
        // (five crushed herbs, a part each; taught by the Italian cookbook)
        var bottleOfWater = new com.mowmaster.projectcookbook.Cookbook.CookbookRecipe.Liquid(PotLiquidSource.WATER, PotLiquidSource.BOTTLE);
        potBook.add(PCCooking.DOUGH, com.mowmaster.projectcookbook.Cookbook.CookbookRecipe.prepared(com.mowmaster.projectcookbook.Cookbook.CookbookCategory.BAKING,
                com.mowmaster.projectcookbook.Cookbook.CookbookRecipe.Station.MIXING_BOWL, List.of(step(FirstDraftItemRegistry.FIRSTDRAFT_FLOUR_WHEAT_WHOLE.get(), 4), step(FirstDraftItemRegistry.FIRSTDRAFT_SALT.get(), 1)),
                2, 6, null, bottleOfWater), false);
        potBook.add(PCCooking.NOODLE_DOUGH, com.mowmaster.projectcookbook.Cookbook.CookbookRecipe.prepared(com.mowmaster.projectcookbook.Cookbook.CookbookCategory.PASTA,
                com.mowmaster.projectcookbook.Cookbook.CookbookRecipe.Station.MIXING_BOWL, List.of(step(FirstDraftItemRegistry.FIRSTDRAFT_FLOUR_WHEAT_WHOLE.get(), 3), step(Items.EGG, 2)),
                2, 6, null, null), false);
        List<com.mowmaster.projectcookbook.Cookbook.CookbookRecipe.Step> seasoning = new java.util.ArrayList<>();
        for (var herb : List.of(com.mowmaster.projectcookbook.Registry.PCHerbs.Herb.BASIL, com.mowmaster.projectcookbook.Registry.PCHerbs.Herb.OREGANO,
                com.mowmaster.projectcookbook.Registry.PCHerbs.Herb.ROSEMARY, com.mowmaster.projectcookbook.Registry.PCHerbs.Herb.THYME, com.mowmaster.projectcookbook.Registry.PCHerbs.Herb.MARJORAM)) {
            seasoning.add(step(com.mowmaster.projectcookbook.Registry.PCHerbs.CRUSHED.get(herb).get(), 1));
        }
        potBook.add(PCCooking.ITALIAN_SEASONING, com.mowmaster.projectcookbook.Cookbook.CookbookRecipe.prepared(com.mowmaster.projectcookbook.Cookbook.CookbookCategory.SIDES,
                com.mowmaster.projectcookbook.Cookbook.CookbookRecipe.Station.MIXING_BOWL, seasoning, 5, 4, "italian", null), false);
        // Pasta cut from noodle dough on the cutting board, by the cut: spaghetti (8 cuts), tagliatelle (4), lasagna sheets (2)
        for (var pasta : List.of(java.util.Map.entry(PCCooking.SPAGHETTI, 8), java.util.Map.entry(PCCooking.TAGLIATELLE, 4), java.util.Map.entry(PCCooking.LASAGNA_SHEETS, 2))) {
            potBook.add(pasta.getKey(), com.mowmaster.projectcookbook.Cookbook.CookbookRecipe.prepared(com.mowmaster.projectcookbook.Cookbook.CookbookCategory.PASTA,
                    com.mowmaster.projectcookbook.Cookbook.CookbookRecipe.Station.CUTTING_BOARD, List.of(step(PCCooking.NOODLE_DOUGH.get(), 1)), 2, pasta.getValue(), "italian", null), false);
        }

        // Italian cheeses in the pot (taught by the Italian cookbook): mozzarella, curds stretched in a bucket of hot water
        // with salt; ricotta, a bucket of milk curdled with vinegar
        var milk = new com.mowmaster.projectcookbook.Cookbook.CookbookRecipe.Liquid(MILK, PotLiquidSource.BUCKET);
        potBook.add(com.mowmaster.projectcookbook.Registry.PCDairy.MOZZARELLA, new com.mowmaster.projectcookbook.Cookbook.CookbookRecipe(com.mowmaster.projectcookbook.Cookbook.CookbookCategory.SIDES,
                com.mowmaster.projectcookbook.Cookbook.CookbookRecipe.Station.POT, List.of(step(com.mowmaster.projectcookbook.Registry.PCDairy.CURDS.get(), 4), step(FirstDraftItemRegistry.FIRSTDRAFT_SALT.get(), 1)), 4,
                Optional.of("italian"), 30, Optional.of(new com.mowmaster.projectcookbook.Cookbook.CookbookRecipe.Liquid(PotLiquidSource.WATER, PotLiquidSource.BUCKET)), 3), false);
        potBook.add(com.mowmaster.projectcookbook.Registry.PCDairy.RICOTTA, new com.mowmaster.projectcookbook.Cookbook.CookbookRecipe(com.mowmaster.projectcookbook.Cookbook.CookbookCategory.SIDES,
                com.mowmaster.projectcookbook.Cookbook.CookbookRecipe.Station.POT, List.of(step(com.mowmaster.projectcookbook.Registry.PCFermenting.VINEGAR.get(), 1), step(FirstDraftItemRegistry.FIRSTDRAFT_SALT.get(), 1)), 4,
                Optional.of("italian"), 40, Optional.of(milk), 3), false);

        // Cured pork (taught by the Italian cookbook): cheek and belly seasoned with salt and black pepper in a mixing bowl;
        // guanciale is the cheek air-cured on a hook out of the smoke, pancetta the belly cured in cold smoke on a hook
        for (var seasoned : List.of(java.util.Map.entry(PCButchery.SEASONED_PORK_CHEEK, PCButchery.PORK_CHEEK), java.util.Map.entry(PCButchery.SEASONED_PORK_BELLY, PCButchery.PORK_BELLY))) {
            potBook.add(seasoned.getKey(), com.mowmaster.projectcookbook.Cookbook.CookbookRecipe.prepared(com.mowmaster.projectcookbook.Cookbook.CookbookCategory.MEAT,
                    com.mowmaster.projectcookbook.Cookbook.CookbookRecipe.Station.MIXING_BOWL, List.of(step(seasoned.getValue().get(), 1), step(FirstDraftItemRegistry.FIRSTDRAFT_SALT.get(), 2),
                            step(com.mowmaster.projectcookbook.Registry.PCCrops.GROUND_BLACK_PEPPER.get(), 1)), 1, 3, "italian", null), false);
        }
        potBook.add(PCButchery.GUANCIALE, com.mowmaster.projectcookbook.Cookbook.CookbookRecipe.prepared(com.mowmaster.projectcookbook.Cookbook.CookbookCategory.MEAT,
                com.mowmaster.projectcookbook.Cookbook.CookbookRecipe.Station.HOOK, List.of(step(PCButchery.SEASONED_PORK_CHEEK.get(), 1)), 1, 1, "italian", null), false);
        potBook.add(PCButchery.PANCETTA, com.mowmaster.projectcookbook.Cookbook.CookbookRecipe.prepared(com.mowmaster.projectcookbook.Cookbook.CookbookCategory.MEAT,
                com.mowmaster.projectcookbook.Cookbook.CookbookRecipe.Station.SMOKER, List.of(step(PCButchery.SEASONED_PORK_BELLY.get(), 1)), 1, 1, "italian", null), false);

        // Seasoned pork cheek cures in the air on a hook (a day) into guanciale; seasoned belly in smoke (cold is best, a day)
        builder(PCDataMaps.HANG_CURING).add(PCButchery.SEASONED_PORK_CHEEK, new com.mowmaster.projectcookbook.Smoking.HangCuring(new ItemStackTemplate(PCButchery.GUANCIALE.get()), 1.0F), false);
        smoking.add(PCButchery.SEASONED_PORK_BELLY, com.mowmaster.projectcookbook.Smoking.SmokingRecipe.meat(PCButchery.PANCETTA.get(), 1.0F), false);

        // Italian dishes and their bases. Broth (a bucket of water simmered with meat and vegetables; served into a bucket,
        // and poured into pots as a liquid) and tomato sauce (served into bottles) every cook knows; the rest the Italian
        // cookbook teaches.
        var bucketOfWater = new com.mowmaster.projectcookbook.Cookbook.CookbookRecipe.Liquid(PotLiquidSource.WATER, PotLiquidSource.BUCKET);
        var bottleWater = new com.mowmaster.projectcookbook.Cookbook.CookbookRecipe.Liquid(PotLiquidSource.WATER, PotLiquidSource.BOTTLE);
        var broth = new com.mowmaster.projectcookbook.Cookbook.CookbookRecipe.Liquid(BROTH, PotLiquidSource.BUCKET);
        Item onion = com.mowmaster.projectcookbook.Registry.PCCrops.PRODUCE.get(com.mowmaster.projectcookbook.Registry.PCCrops.Crop.ONION).get();
        Item celery = com.mowmaster.projectcookbook.Registry.PCCrops.PRODUCE.get(com.mowmaster.projectcookbook.Registry.PCCrops.Crop.CELERY).get();
        Item garlic = com.mowmaster.projectcookbook.Registry.PCCrops.PRODUCE.get(com.mowmaster.projectcookbook.Registry.PCCrops.Crop.GARLIC).get();
        Item tomato = com.mowmaster.projectcookbook.Registry.PCCrops.PRODUCE.get(com.mowmaster.projectcookbook.Registry.PCCrops.Crop.TOMATO).get();
        Item rice = com.mowmaster.projectcookbook.Registry.PCCrops.PRODUCE.get(com.mowmaster.projectcookbook.Registry.PCCrops.Crop.RICE).get();
        Item saffron = com.mowmaster.projectcookbook.Registry.PCCrops.PRODUCE.get(com.mowmaster.projectcookbook.Registry.PCCrops.Crop.SAFFRON).get();
        Item basil = com.mowmaster.projectcookbook.Registry.PCHerbs.FRESH.get(com.mowmaster.projectcookbook.Registry.PCHerbs.Herb.BASIL).get();
        Item pepper = com.mowmaster.projectcookbook.Registry.PCCrops.GROUND_BLACK_PEPPER.get();
        var anyCheese = new com.mowmaster.projectcookbook.Cookbook.CookbookRecipe.Step(Ingredient.of(com.mowmaster.projectcookbook.Registry.PCDairy.MOZZARELLA.get(), com.mowmaster.projectcookbook.Registry.PCDairy.ROMANO_WEDGE.get(),
                com.mowmaster.projectcookbook.Registry.PCDairy.CHEESE_WEDGE.get()), 1, true);
        potBook.add(com.mowmaster.projectcookbook.Registry.PCItalian.BROTH_BUCKET, new com.mowmaster.projectcookbook.Cookbook.CookbookRecipe(com.mowmaster.projectcookbook.Cookbook.CookbookCategory.SOUPS, com.mowmaster.projectcookbook.Cookbook.CookbookRecipe.Station.POT,
                List.of(new com.mowmaster.projectcookbook.Cookbook.CookbookRecipe.Step(Ingredient.of(Items.CHICKEN, Items.BEEF, PCButchery.CHICKEN_BREAST.get(), PCButchery.DRUMSTICK.get()), 1, true),
                        step(com.mowmaster.projectcookbook.Registry.PCCrops.DICED_CARROT.get(), 2), step(com.mowmaster.projectcookbook.Registry.PCCrops.CHOPPED_CELERY.get(), 2), step(com.mowmaster.projectcookbook.Registry.PCCrops.DICED_ONION.get(), 2),
                        com.mowmaster.projectcookbook.Cookbook.CookbookRecipe.Step.optional(com.mowmaster.projectcookbook.Registry.PCHerbs.FRESH.get(com.mowmaster.projectcookbook.Registry.PCHerbs.Herb.THYME).get(), 1),
                        com.mowmaster.projectcookbook.Cookbook.CookbookRecipe.Step.optional(com.mowmaster.projectcookbook.Registry.PCHerbs.FRESH.get(com.mowmaster.projectcookbook.Registry.PCHerbs.Herb.PARSLEY).get(), 1)),
                1, Optional.empty(), 90, Optional.of(bucketOfWater), 3), false);
        potBook.add(com.mowmaster.projectcookbook.Registry.PCItalian.TOMATO_SAUCE, new com.mowmaster.projectcookbook.Cookbook.CookbookRecipe(com.mowmaster.projectcookbook.Cookbook.CookbookCategory.SIDES, com.mowmaster.projectcookbook.Cookbook.CookbookRecipe.Station.POT,
                List.of(step(com.mowmaster.projectcookbook.Registry.PCCrops.DICED_TOMATOES.get(), 16), step(com.mowmaster.projectcookbook.Registry.PCCrops.MINCED_GARLIC.get(), 2), step(com.mowmaster.projectcookbook.Registry.PCCrops.DICED_ONION.get(), 4), step(FirstDraftItemRegistry.FIRSTDRAFT_SALT.get(), 1), com.mowmaster.projectcookbook.Cookbook.CookbookRecipe.Step.optional(basil, 1)),
                4, Optional.empty(), 60, Optional.of(bottleWater), 3), false);
        // Pizza and lasagna: put together raw in a mixing bowl, then baked
        potBook.add(com.mowmaster.projectcookbook.Registry.PCItalian.RAW_PIZZA, com.mowmaster.projectcookbook.Cookbook.CookbookRecipe.prepared(com.mowmaster.projectcookbook.Cookbook.CookbookCategory.BAKING, com.mowmaster.projectcookbook.Cookbook.CookbookRecipe.Station.MIXING_BOWL,
                List.of(step(PCCooking.DOUGH.get(), 1), step(com.mowmaster.projectcookbook.Registry.PCItalian.TOMATO_SAUCE.get(), 1), step(com.mowmaster.projectcookbook.Registry.PCDairy.MOZZARELLA.get(), 1), step(basil, 1)), 1, 3, "italian", null), false);
        potBook.add(com.mowmaster.projectcookbook.Registry.PCItalian.NEAPOLITAN_PIZZA, com.mowmaster.projectcookbook.Cookbook.CookbookRecipe.prepared(com.mowmaster.projectcookbook.Cookbook.CookbookCategory.BAKING, com.mowmaster.projectcookbook.Cookbook.CookbookRecipe.Station.OVEN,
                List.of(step(com.mowmaster.projectcookbook.Registry.PCItalian.RAW_PIZZA.get(), 1)), 1, 3, "italian", null), false);
        potBook.add(com.mowmaster.projectcookbook.Registry.PCItalian.RAW_LASAGNA, com.mowmaster.projectcookbook.Cookbook.CookbookRecipe.prepared(com.mowmaster.projectcookbook.Cookbook.CookbookCategory.PASTA, com.mowmaster.projectcookbook.Cookbook.CookbookRecipe.Station.MIXING_BOWL,
                List.of(step(PCCooking.LASAGNA_SHEETS.get(), 3), step(PCButchery.GROUND_BEEF.get(), 2), step(com.mowmaster.projectcookbook.Registry.PCDairy.RICOTTA.get(), 1), anyCheese,
                        step(com.mowmaster.projectcookbook.Registry.PCItalian.TOMATO_SAUCE.get(), 1)), 1, 4, "italian", null), false);
        potBook.add(com.mowmaster.projectcookbook.Registry.PCItalian.LASAGNA, com.mowmaster.projectcookbook.Cookbook.CookbookRecipe.prepared(com.mowmaster.projectcookbook.Cookbook.CookbookCategory.PASTA, com.mowmaster.projectcookbook.Cookbook.CookbookRecipe.Station.OVEN,
                List.of(step(com.mowmaster.projectcookbook.Registry.PCItalian.RAW_LASAGNA.get(), 1)), 1, 3, "italian", null), false);
        // From the pot, served in bowls
        potBook.add(com.mowmaster.projectcookbook.Registry.PCItalian.SPAGHETTI_CARBONARA, new com.mowmaster.projectcookbook.Cookbook.CookbookRecipe(com.mowmaster.projectcookbook.Cookbook.CookbookCategory.PASTA, com.mowmaster.projectcookbook.Cookbook.CookbookRecipe.Station.POT,
                List.of(step(PCCooking.SPAGHETTI.get(), 2), step(PCButchery.GUANCIALE.get(), 1), step(Items.EGG, 1), step(com.mowmaster.projectcookbook.Registry.PCDairy.ROMANO_WEDGE.get(), 1), step(pepper, 1)),
                2, Optional.of("italian"), 40, Optional.of(bucketOfWater), 3), false);
        potBook.add(com.mowmaster.projectcookbook.Registry.PCItalian.RISOTTO, new com.mowmaster.projectcookbook.Cookbook.CookbookRecipe(com.mowmaster.projectcookbook.Cookbook.CookbookCategory.SIDES, com.mowmaster.projectcookbook.Cookbook.CookbookRecipe.Station.POT,
                List.of(step(rice, 4), step(com.mowmaster.projectcookbook.Registry.PCCrops.DICED_ONION.get(), 2), com.mowmaster.projectcookbook.Cookbook.CookbookRecipe.Step.optional(com.mowmaster.projectcookbook.Registry.PCDairy.ROMANO_WEDGE.get(), 1),
                        com.mowmaster.projectcookbook.Cookbook.CookbookRecipe.Step.optional(Items.BROWN_MUSHROOM, 1), com.mowmaster.projectcookbook.Cookbook.CookbookRecipe.Step.optional(saffron, 1)),
                2, Optional.of("italian"), 60, Optional.of(broth), 3), false);
        potBook.add(com.mowmaster.projectcookbook.Registry.PCItalian.RAGU_BOLOGNESE, new com.mowmaster.projectcookbook.Cookbook.CookbookRecipe(com.mowmaster.projectcookbook.Cookbook.CookbookCategory.PASTA, com.mowmaster.projectcookbook.Cookbook.CookbookRecipe.Station.POT,
                List.of(step(PCCooking.TAGLIATELLE.get(), 2), step(PCButchery.GROUND_BEEF.get(), 2), step(com.mowmaster.projectcookbook.Registry.PCItalian.TOMATO_SAUCE.get(), 1), step(com.mowmaster.projectcookbook.Registry.PCCrops.DICED_ONION.get(), 2), step(com.mowmaster.projectcookbook.Registry.PCCrops.CHOPPED_CELERY.get(), 2), step(com.mowmaster.projectcookbook.Registry.PCCrops.DICED_CARROT.get(), 2)),
                2, Optional.of("italian"), 120, Optional.of(bottleWater), 3), false);
        // Bistecca alla Fiorentina: a T-bone rubbed with Italian seasoning (mixing bowl), fried, best medium rare (medium here)
        potBook.add(com.mowmaster.projectcookbook.Registry.PCItalian.SEASONED_T_BONE, com.mowmaster.projectcookbook.Cookbook.CookbookRecipe.prepared(com.mowmaster.projectcookbook.Cookbook.CookbookCategory.MEAT, com.mowmaster.projectcookbook.Cookbook.CookbookRecipe.Station.MIXING_BOWL,
                List.of(step(PCButchery.T_BONE.get(), 1), step(PCCooking.ITALIAN_SEASONING.get(), 1), com.mowmaster.projectcookbook.Cookbook.CookbookRecipe.Step.optional(FirstDraftItemRegistry.FIRSTDRAFT_SALT.get(), 1)), 1, 2, "italian", null), false);
        potBook.add(com.mowmaster.projectcookbook.Registry.PCItalian.BISTECCA, com.mowmaster.projectcookbook.Cookbook.CookbookRecipe.prepared(com.mowmaster.projectcookbook.Cookbook.CookbookCategory.MEAT, com.mowmaster.projectcookbook.Cookbook.CookbookRecipe.Station.SKILLET,
                List.of(step(com.mowmaster.projectcookbook.Registry.PCItalian.SEASONED_T_BONE.get(), 1)), 1, 3, "italian", null), false);

        // Cut produce on the cutting board: the plain cut by itself (chopping), the diced one from a cookbook recipe set on
        // the board; every cook knows them
        for (var cut : List.of(
                java.util.Map.entry(com.mowmaster.projectcookbook.Registry.PCCrops.TOMATO_SLICES, new Object[]{tomato, 4, 2}), java.util.Map.entry(com.mowmaster.projectcookbook.Registry.PCCrops.DICED_TOMATOES, new Object[]{tomato, 8, 4}),
                java.util.Map.entry(com.mowmaster.projectcookbook.Registry.PCCrops.SLICED_ONION, new Object[]{onion, 4, 2}), java.util.Map.entry(com.mowmaster.projectcookbook.Registry.PCCrops.DICED_ONION, new Object[]{onion, 8, 4}),
                java.util.Map.entry(com.mowmaster.projectcookbook.Registry.PCCrops.MINCED_GARLIC, new Object[]{garlic, 6, 3}), java.util.Map.entry(com.mowmaster.projectcookbook.Registry.PCCrops.CHOPPED_CELERY, new Object[]{celery, 6, 3}),
                java.util.Map.entry(com.mowmaster.projectcookbook.Registry.PCCrops.DICED_CARROT, new Object[]{Items.CARROT, 6, 3}))) {
            Object[] made = cut.getValue();
            potBook.add(cut.getKey(), com.mowmaster.projectcookbook.Cookbook.CookbookRecipe.prepared(com.mowmaster.projectcookbook.Cookbook.CookbookCategory.SIDES, com.mowmaster.projectcookbook.Cookbook.CookbookRecipe.Station.CUTTING_BOARD,
                    List.of(step((Item) made[0], 1)), (Integer) made[1], (Integer) made[2], null, null), false);
        }

        // Wort for beer: 4 crushed malt or grain in a bucket of water, a bucket each (more water and grain: more buckets)
        potBook.add(com.mowmaster.projectcookbook.Registry.PCBrewing.WORT_BUCKET, pot(BREWS, 1, 60,
                new com.mowmaster.projectcookbook.Cookbook.CookbookRecipe.Liquid(PotLiquidSource.WATER, PotLiquidSource.BUCKET),
                new com.mowmaster.projectcookbook.Cookbook.CookbookRecipe.Step(Ingredient.of(com.mowmaster.projectcookbook.Registry.PCBrewing.CRUSHED_MALT.get(), com.mowmaster.projectcookbook.Registry.PCBrewing.CRUSHED_GRAIN.get()), 4, true)), false);

        // Pot liquids, in units (water bottles are handled in code)
        var liquids = builder(PCDataMaps.POT_LIQUIDS);
        liquids.add(Items.WATER_BUCKET.builtInRegistryHolder(), new PotLiquidSource(PotLiquidSource.WATER, PotLiquidSource.BUCKET, Optional.of(new ItemStackTemplate(Items.BUCKET)), Optional.of(com.mowmaster.projectcookbook.Cooking.LiquidLook.WATER)), false);
        liquids.add(com.mowmaster.projectcookbook.Registry.PCItalian.BROTH_BUCKET, new PotLiquidSource(BROTH, PotLiquidSource.BUCKET, Optional.of(new ItemStackTemplate(Items.BUCKET)), Optional.of(com.mowmaster.projectcookbook.Cooking.LiquidLook.of(0xC9A35A, 0xD0))), false);
        liquids.add(Items.MILK_BUCKET.builtInRegistryHolder(), new PotLiquidSource(MILK, PotLiquidSource.BUCKET, Optional.of(new ItemStackTemplate(Items.BUCKET)), Optional.of(com.mowmaster.projectcookbook.Cooking.LiquidLook.of(0xF5F5EE))), false);

        // Ingredient units: small things several of which go in a slot (64 units), so recipes asking for several fit
        var units = builder(PCDataMaps.INGREDIENT_UNITS);
        java.util.Map<Item, Integer> small = new java.util.LinkedHashMap<>();
        small.put(PCCooking.APPLE_SLICE.get(), 4);
        for (Item berry : List.of(Items.SWEET_BERRIES, Items.GLOW_BERRIES, Items.MELON_SLICE, Items.BROWN_MUSHROOM, Items.RED_MUSHROOM, Items.BEETROOT,
                Items.KELP, Items.DRIED_KELP, Items.SEAGRASS, com.mowmaster.projectcookbook.Registry.PCBrewing.CRUSHED_MALT.get(), com.mowmaster.projectcookbook.Registry.PCBrewing.CRUSHED_GRAIN.get(),
                com.mowmaster.projectcookbook.Registry.PCFermenting.TARHANA.get())) {
            small.put(berry, 8);
        }
        for (Item piece : List.of(Items.CHORUS_FRUIT, com.mowmaster.projectcookbook.Registry.PCAquaculture.SHARK_FIN.get(), com.mowmaster.projectcookbook.Registry.PCAquaculture.TURTLE_MEAT.get())) {
            small.put(piece, 16);
        }
        for (var kind : com.mowmaster.projectcookbook.Aquaculture.FishKind.values()) {
            small.put(com.mowmaster.projectcookbook.Registry.PCAquaculture.cut(kind, com.mowmaster.projectcookbook.Aquaculture.FishCut.HEAD).get(), 16);
        }
        small.put(com.mowmaster.projectcookbook.Registry.PCCrops.PRODUCE.get(com.mowmaster.projectcookbook.Registry.PCCrops.Crop.TOMATO).get(), 16);
        small.put(Items.EGG, 16);
        // Cut produce: slices 8 to a slot, diced and chopped 16, minced garlic 32; grain by the ear (milled into flour, a
        // unit each)
        small.put(com.mowmaster.projectcookbook.Registry.PCCrops.TOMATO_SLICES.get(), 8);
        small.put(com.mowmaster.projectcookbook.Registry.PCCrops.SLICED_ONION.get(), 8);
        small.put(com.mowmaster.projectcookbook.Registry.PCCrops.DICED_TOMATOES.get(), 4);
        small.put(com.mowmaster.projectcookbook.Registry.PCCrops.DICED_ONION.get(), 4);
        small.put(com.mowmaster.projectcookbook.Registry.PCCrops.CHOPPED_CELERY.get(), 4);
        small.put(com.mowmaster.projectcookbook.Registry.PCCrops.DICED_CARROT.get(), 4);
        small.put(com.mowmaster.projectcookbook.Registry.PCCrops.MINCED_GARLIC.get(), 2);
        small.put(Items.WHEAT, 8);
        small.put(PCButchery.GROUND_BEEF.get(), 16);
        small.put(com.mowmaster.projectcookbook.Registry.PCItalian.TOMATO_SAUCE.get(), 16);
        small.put(com.mowmaster.projectcookbook.Registry.PCDairy.CURDS.get(), 16);
        small.put(PCCooking.SPAGHETTI.get(), 16);
        small.put(PCCooking.TAGLIATELLE.get(), 16);
        small.put(PCCooking.LASAGNA_SHEETS.get(), 16);
        small.put(com.mowmaster.projectcookbook.Registry.PCCrops.PRODUCE.get(com.mowmaster.projectcookbook.Registry.PCCrops.Crop.ONION).get(), 16);
        small.put(com.mowmaster.projectcookbook.Registry.PCCrops.PRODUCE.get(com.mowmaster.projectcookbook.Registry.PCCrops.Crop.CELERY).get(), 16);
        small.put(com.mowmaster.projectcookbook.Registry.PCCrops.PRODUCE.get(com.mowmaster.projectcookbook.Registry.PCCrops.Crop.GARLIC).get(), 8);
        small.put(com.mowmaster.projectcookbook.Registry.PCCrops.PRODUCE.get(com.mowmaster.projectcookbook.Registry.PCCrops.Crop.CHILI_PEPPER).get(), 8);
        small.put(com.mowmaster.projectcookbook.Registry.PCCrops.PRODUCE.get(com.mowmaster.projectcookbook.Registry.PCCrops.Crop.CAYENNE_PEPPER).get(), 8);
        small.put(com.mowmaster.projectcookbook.Registry.PCCrops.PRODUCE.get(com.mowmaster.projectcookbook.Registry.PCCrops.Crop.BLACK_PEPPER).get(), 2);
        small.put(com.mowmaster.projectcookbook.Registry.PCCrops.DRIED_CHILI_PEPPER.get(), 4);
        small.put(com.mowmaster.projectcookbook.Registry.PCCrops.DRIED_CAYENNE_PEPPER.get(), 4);
        for (var herb : com.mowmaster.projectcookbook.Registry.PCHerbs.Herb.values()) {
            small.put(com.mowmaster.projectcookbook.Registry.PCHerbs.FRESH.get(herb).get(), 8);
            small.put(com.mowmaster.projectcookbook.Registry.PCHerbs.DRIED.get(herb).get(), 4);
        }
        for (var entry : small.entrySet()) units.add(entry.getKey().builtInRegistryHolder(), new com.mowmaster.projectcookbook.Cookbook.IngredientUnits(entry.getValue()), false);

        // Cook time: dried fruit and herbs take longer to soften; jarred (pickled, preserved) things are soft already
        var cookTime = builder(PCDataMaps.COOK_TIME);
        for (Item dried : List.of(com.mowmaster.projectcookbook.Registry.PCPreserving.DRIED_APPLE.get(), com.mowmaster.projectcookbook.Registry.PCPreserving.DRIED_SWEET_BERRIES.get(),
                com.mowmaster.projectcookbook.Registry.PCPreserving.DRIED_GLOW_BERRIES.get(), com.mowmaster.projectcookbook.Registry.PCPreserving.DRIED_MELON.get(),
                com.mowmaster.projectcookbook.Registry.PCPantry.DRIED_HERBS.get(), Items.DRIED_KELP, com.mowmaster.projectcookbook.Registry.PCFermenting.TARHANA.get())) {
            cookTime.add(dried.builtInRegistryHolder(), new com.mowmaster.projectcookbook.Cooking.CookTime(1.5F), false);
        }
        for (Item jarred : List.of(com.mowmaster.projectcookbook.Registry.PCFermenting.PICKLED_BEETROOT.get(), com.mowmaster.projectcookbook.Registry.PCFermenting.PICKLED_CARROTS.get(),
                com.mowmaster.projectcookbook.Registry.PCFermenting.FERMENTED_CARROTS.get(), com.mowmaster.projectcookbook.Registry.PCFermenting.PICKLED_MUSHROOMS.get(),
                com.mowmaster.projectcookbook.Registry.PCPreserving.SWEET_BERRY_JAM.get(), com.mowmaster.projectcookbook.Registry.PCPreserving.APPLE_BUTTER.get())) {
            cookTime.add(jarred.builtInRegistryHolder(), new com.mowmaster.projectcookbook.Cooking.CookTime(0.75F), false);
        }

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
        // Bottled fuels for the fine (syn gas) and exquisite (bottled lightning) stoves: a bottle burns as long as coal
        fuels.add(PCCooking.SYN_GAS, new StoveFuel(80), false);
        fuels.add(PCCooking.BOTTLED_LIGHTNING, new StoveFuel(80), false);

        // Oven: raw item -> baked, and seconds at Medium heat
        var baking = builder(PCDataMaps.BAKING);
        bake(baking, FirstDraftItemRegistry.FIRSTDRAFT_DOUGH_SOURDOUGH_PRIMITIVE.get(), FirstDraftItemRegistry.FIRSTDRAFT_BREAD_SOURDOUGH.get(), 60);
        bake(baking, Items.POTATO, Items.BAKED_POTATO, 40);
        bake(baking, com.mowmaster.projectcookbook.Registry.PCItalian.RAW_PIZZA.get(), com.mowmaster.projectcookbook.Registry.PCItalian.NEAPOLITAN_PIZZA.get(), 40);
        bake(baking, com.mowmaster.projectcookbook.Registry.PCItalian.RAW_LASAGNA.get(), com.mowmaster.projectcookbook.Registry.PCItalian.LASAGNA.get(), 60);
        bake(baking, Items.CHORUS_FRUIT, Items.POPPED_CHORUS_FRUIT, 30);
        bake(baking, Items.BEEF, Items.COOKED_BEEF, 50);
        bake(baking, Items.PORKCHOP, Items.COOKED_PORKCHOP, 45);
        bake(baking, Items.MUTTON, Items.COOKED_MUTTON, 45);
        bake(baking, Items.CHICKEN, Items.COOKED_CHICKEN, 40);
        bake(baking, Items.RABBIT, Items.COOKED_RABBIT, 40);
        bake(baking, Items.COD, Items.COOKED_COD, 20);
        bake(baking, Items.SALMON, Items.COOKED_SALMON, 22);
        bake(baking, PCButchery.BRISKET.get(), PCButchery.COOKED_BRISKET.get(), 60);
        bake(baking, PCButchery.RAW_HAM.get(), PCButchery.COOKED_HAM.get(), 60);
        bake(baking, PCButchery.PORK_LOIN.get(), PCButchery.COOKED_PORK_LOIN.get(), 50);
        bake(baking, PCButchery.LAMB_RACK.get(), PCButchery.COOKED_LAMB_RACK.get(), 45);
        bake(baking, PCButchery.LEG_OF_LAMB.get(), PCButchery.ROAST_LEG_OF_LAMB.get(), 60);
        bake(baking, PCButchery.LAMB_SHOULDER.get(), PCButchery.ROAST_LAMB_SHOULDER.get(), 55);
        bake(baking, PCButchery.MUTTON_CHOP.get(), PCButchery.COOKED_MUTTON_CHOP.get(), 45);
        bake(baking, PCButchery.LEG_OF_MUTTON.get(), PCButchery.ROAST_LEG_OF_MUTTON.get(), 60);
        bake(baking, PCButchery.VEAL_CHOP.get(), PCButchery.COOKED_VEAL_CHOP.get(), 45);
        bake(baking, PCButchery.VEAL_CUTLET.get(), PCButchery.COOKED_VEAL_CUTLET.get(), 40);
        bake(baking, PCButchery.VEAL_SHANK.get(), PCButchery.BRAISED_VEAL_SHANK.get(), 70);
        for (var kind : com.mowmaster.projectcookbook.Aquaculture.FishKind.values()) {
            for (var cut : com.mowmaster.projectcookbook.Aquaculture.FishCut.values()) {
                if (cut.cooks()) bake(baking, com.mowmaster.projectcookbook.Registry.PCAquaculture.cut(kind, cut).get(), com.mowmaster.projectcookbook.Registry.PCAquaculture.cooked(kind, cut).get(), cut == com.mowmaster.projectcookbook.Aquaculture.FishCut.TAIL ? 20 : 30);
            }
        }
        bake(baking, com.mowmaster.projectcookbook.Registry.PCAquaculture.TURTLE_MEAT.get(), com.mowmaster.projectcookbook.Registry.PCAquaculture.COOKED_TURTLE_MEAT.get(), 50);
        for (var meat : com.mowmaster.projectcookbook.Registry.PCAquaculture.creatureMeats().entrySet()) bake(baking, meat.getKey().get(), meat.getValue().get(), 30);
        bake(baking, PCButchery.CHICKEN_BREAST.get(), PCButchery.COOKED_CHICKEN_BREAST.get(), 35);
        bake(baking, PCButchery.DRUMSTICK.get(), PCButchery.COOKED_DRUMSTICK.get(), 35);
    }

    private void butchery() {
        // Carcasses. Regions run from the head end (0, bottom when hanging) to the hind end (1, top); each can be cut
        // max_cuts times, but a carcass gives only total_cuts in all, so players choose.
        var carcasses = builder(PCDataMaps.CARCASSES);
        CarcassData cow = new CarcassData(List.of(new ItemStackTemplate(Items.LEATHER, 2)), List.of(
                new CutRegion("chuck", 0.0F, 0.2F, new ItemStackTemplate(Items.BEEF, 2), 2),
                new CutRegion("brisket", 0.2F, 0.4F, new ItemStackTemplate(PCButchery.BRISKET.get()), 1),
                new CutRegion("ribeye", 0.4F, 0.6F, new ItemStackTemplate(PCButchery.RIBEYE.get()), 2),
                new CutRegion("sirloin", 0.6F, 0.75F, new ItemStackTemplate(PCButchery.SIRLOIN.get()), 2),
                new CutRegion("short_loin", 0.75F, 0.85F, new ItemStackTemplate(PCButchery.T_BONE.get()), 1),
                new CutRegion("round", 0.85F, 1.0F, new ItemStackTemplate(Items.BEEF, 2), 2)),
                6, List.of(new ItemStackTemplate(Items.BONE, 2)), List.of(Items.COOKED_BEEF.builtInRegistryHolder()), 60, 4, 3, 1.4F);
        carcasses.add(EntityTypes.COW.builtInRegistryHolder(), cow, false);
        carcasses.add(EntityTypes.MOOSHROOM.builtInRegistryHolder(), cow, false);
        carcasses.add(EntityTypes.PIG.builtInRegistryHolder(), new CarcassData(List.of(), List.of(
                new CutRegion("cheek", 0.0F, 0.1F, new ItemStackTemplate(PCButchery.PORK_CHEEK.get()), 2),
                new CutRegion("shoulder", 0.1F, 0.3F, new ItemStackTemplate(Items.PORKCHOP, 2), 2),
                new CutRegion("belly", 0.3F, 0.55F, new ItemStackTemplate(PCButchery.PORK_BELLY.get()), 2),
                new CutRegion("loin", 0.55F, 0.75F, new ItemStackTemplate(PCButchery.PORK_LOIN.get()), 2),
                new CutRegion("ham", 0.75F, 1.0F, new ItemStackTemplate(PCButchery.RAW_HAM.get()), 1)),
                5, List.of(new ItemStackTemplate(Items.BONE, 1)), List.of(Items.COOKED_PORKCHOP.builtInRegistryHolder()), 60, 2, 3, 1.0F), false);
        carcasses.add(EntityTypes.SHEEP.builtInRegistryHolder(), new CarcassData(List.of(new ItemStackTemplate(Items.LEATHER, 1)), List.of(
                new CutRegion("shoulder", 0.0F, 0.35F, new ItemStackTemplate(Items.MUTTON, 1), 2),
                new CutRegion("chops", 0.35F, 0.65F, new ItemStackTemplate(PCButchery.MUTTON_CHOP.get(), 2), 1),
                new CutRegion("leg", 0.65F, 1.0F, new ItemStackTemplate(PCButchery.LEG_OF_MUTTON.get()), 2)),
                4, List.of(new ItemStackTemplate(Items.BONE, 1)), List.of(Items.COOKED_MUTTON.builtInRegistryHolder()), 45, 3, 2, 1.2F), false);
        carcasses.add(EntityTypes.CHICKEN.builtInRegistryHolder(), new CarcassData(List.of(new ItemStackTemplate(Items.FEATHER, 3)), List.of(
                new CutRegion("breast", 0.0F, 0.5F, new ItemStackTemplate(PCButchery.CHICKEN_BREAST.get()), 1),
                new CutRegion("drumstick", 0.5F, 1.0F, new ItemStackTemplate(PCButchery.DRUMSTICK.get()), 2)),
                3, List.of(), List.of(Items.COOKED_CHICKEN.builtInRegistryHolder()), 30, 2, 1, 0.7F), false);
        carcasses.add(EntityTypes.RABBIT.builtInRegistryHolder(), new CarcassData(List.of(new ItemStackTemplate(Items.RABBIT_HIDE, 1)), List.of(
                new CutRegion("saddle", 0.0F, 0.5F, new ItemStackTemplate(Items.RABBIT, 1), 1),
                new CutRegion("legs", 0.5F, 1.0F, new ItemStackTemplate(Items.RABBIT, 1), 1)),
                2, List.of(), List.of(Items.COOKED_RABBIT.builtInRegistryHolder()), 30, 2, 1, 0.5F), false);

        // Young animals (projectcookbook:baby_carcasses): half the cuts, smaller and quicker to bleed and skin, and rennet
        // from the stomach (grown animals don't give it). Calves give veal, lambs lamb.
        // Sharks: sharkskin (leather), head and body meat, and fins (dorsal, side and tail)
        carcasses.add(com.mowmaster.projectcookbook.Registry.PCEntities.SHARK.get().builtInRegistryHolder(), new CarcassData(List.of(new ItemStackTemplate(Items.LEATHER, 1)), List.of(
                new CutRegion("head", 0.0F, 0.2F, new ItemStackTemplate(com.mowmaster.projectcookbook.Registry.PCAquaculture.SHARK_MEAT.get()), 1),
                new CutRegion("fins", 0.2F, 0.5F, new ItemStackTemplate(com.mowmaster.projectcookbook.Registry.PCAquaculture.SHARK_FIN.get()), 3),
                new CutRegion("body", 0.5F, 0.85F, new ItemStackTemplate(com.mowmaster.projectcookbook.Registry.PCAquaculture.SHARK_MEAT.get(), 2), 2),
                new CutRegion("tail", 0.85F, 1.0F, new ItemStackTemplate(com.mowmaster.projectcookbook.Registry.PCAquaculture.SHARK_FIN.get()), 1)),
                4, List.of(new ItemStackTemplate(Items.BONE_MEAL, 1)), List.<Holder<Item>>of(com.mowmaster.projectcookbook.Registry.PCAquaculture.SHARK_MEAT, com.mowmaster.projectcookbook.Registry.PCAquaculture.SHARK_FIN), 30, 2, 2, 1.6F), false);

        // Fish: no bleeding or skinning to speak of (a stroke to scale it); 2 cuts, and up to 3 more from fattening.
        // Head at the bottom (0), tail at the top (1): head, belly, caviar, back (fillet), tail.
        fish(carcasses, EntityTypes.COD, com.mowmaster.projectcookbook.Aquaculture.FishKind.COD, Items.COD, Items.COOKED_COD, 0.7F);
        fish(carcasses, EntityTypes.SALMON, com.mowmaster.projectcookbook.Aquaculture.FishKind.SALMON, Items.SALMON, Items.COOKED_SALMON, 0.9F);
        fish(carcasses, EntityTypes.TROPICAL_FISH, com.mowmaster.projectcookbook.Aquaculture.FishKind.TROPICAL, Items.TROPICAL_FISH, Items.TROPICAL_FISH, 0.5F);
        fish(carcasses, EntityTypes.PUFFERFISH, com.mowmaster.projectcookbook.Aquaculture.FishKind.PUFFER, Items.PUFFERFISH, Items.PUFFERFISH, 0.5F);
        // Turtles: a scute from the shell when it's opened up; meat from the neck, flippers and body
        carcasses.add(EntityTypes.TURTLE.builtInRegistryHolder(), new CarcassData(List.of(new ItemStackTemplate(Items.TURTLE_SCUTE, 1)), List.of(
                new CutRegion("neck", 0.0F, 0.3F, new ItemStackTemplate(com.mowmaster.projectcookbook.Registry.PCAquaculture.TURTLE_MEAT.get()), 1),
                new CutRegion("flipper", 0.3F, 0.7F, new ItemStackTemplate(com.mowmaster.projectcookbook.Registry.PCAquaculture.TURTLE_MEAT.get()), 2),
                new CutRegion("body", 0.7F, 1.0F, new ItemStackTemplate(com.mowmaster.projectcookbook.Registry.PCAquaculture.TURTLE_MEAT.get(), 2), 1)),
                3, List.of(new ItemStackTemplate(Items.BONE, 1)), List.of(), 30, 3, 1, 0.9F), false);

        // Squid and glow squid: mantle, ink sacs (by its kind) and tentacles; no bleeding
        squid(carcasses, EntityTypes.SQUID, com.mowmaster.projectcookbook.Registry.PCAquaculture.SQUID_MANTLE.get(), Items.INK_SAC, com.mowmaster.projectcookbook.Registry.PCAquaculture.SQUID_TENTACLES.get());
        squid(carcasses, EntityTypes.GLOW_SQUID, com.mowmaster.projectcookbook.Registry.PCAquaculture.GLOW_SQUID_MANTLE.get(), Items.GLOW_INK_SAC, com.mowmaster.projectcookbook.Registry.PCAquaculture.GLOW_SQUID_TENTACLES.get());
        // Dolphins: head, body and tail meat
        carcasses.add(EntityTypes.DOLPHIN.builtInRegistryHolder(), new CarcassData(List.of(), List.of(
                new CutRegion("head", 0.0F, 0.25F, new ItemStackTemplate(com.mowmaster.projectcookbook.Registry.PCAquaculture.DOLPHIN_MEAT.get()), 1),
                new CutRegion("body", 0.25F, 0.75F, new ItemStackTemplate(com.mowmaster.projectcookbook.Registry.PCAquaculture.DOLPHIN_MEAT.get(), 2), 2),
                new CutRegion("tail", 0.75F, 1.0F, new ItemStackTemplate(com.mowmaster.projectcookbook.Registry.PCAquaculture.DOLPHIN_MEAT.get()), 1)),
                3, List.of(new ItemStackTemplate(Items.BONE, 2)), List.of(Items.COD.builtInRegistryHolder()), 45, 3, 2, 1.4F), false);
        // Frogs: their legs
        carcasses.add(EntityTypes.FROG.builtInRegistryHolder(), new CarcassData(List.of(), List.of(
                new CutRegion("body", 0.0F, 0.5F, new ItemStackTemplate(com.mowmaster.projectcookbook.Registry.PCAquaculture.FROG_LEGS.get()), 1),
                new CutRegion("legs", 0.5F, 1.0F, new ItemStackTemplate(com.mowmaster.projectcookbook.Registry.PCAquaculture.FROG_LEGS.get()), 2)),
                2, List.of(), List.of(), 10, 1, 0, 0.5F), false);
        // Axolotls
        carcasses.add(EntityTypes.AXOLOTL.builtInRegistryHolder(), new CarcassData(List.of(), List.of(
                new CutRegion("body", 0.0F, 1.0F, new ItemStackTemplate(com.mowmaster.projectcookbook.Registry.PCAquaculture.AXOLOTL_MEAT.get()), 2)),
                2, List.of(), List.of(), 10, 1, 0, 0.6F), false);
        // Nautiluses: the shell when it's opened up, and the meat inside
        carcasses.add(EntityTypes.NAUTILUS.builtInRegistryHolder(), new CarcassData(List.of(new ItemStackTemplate(Items.NAUTILUS_SHELL, 1)), List.of(
                new CutRegion("body", 0.0F, 1.0F, new ItemStackTemplate(com.mowmaster.projectcookbook.Registry.PCAquaculture.NAUTILUS_MEAT.get()), 3)),
                2, List.of(), List.of(Items.NAUTILUS_SHELL.builtInRegistryHolder()), 0, 2, 0, 0.9F), false);

        var babies = builder(PCDataMaps.BABY_CARCASSES);
        CarcassData calf = new CarcassData(List.of(new ItemStackTemplate(Items.LEATHER, 1), new ItemStackTemplate(com.mowmaster.projectcookbook.Registry.PCDairy.RENNET.get(), 1)), List.of(
                new CutRegion("chops", 0.0F, 0.35F, new ItemStackTemplate(PCButchery.VEAL_CHOP.get()), 1),
                new CutRegion("cutlet", 0.35F, 0.7F, new ItemStackTemplate(PCButchery.VEAL_CUTLET.get()), 1),
                new CutRegion("shank", 0.7F, 1.0F, new ItemStackTemplate(PCButchery.VEAL_SHANK.get()), 1)),
                3, List.of(new ItemStackTemplate(Items.BONE, 1)), List.of(Items.BEEF.builtInRegistryHolder(), Items.COOKED_BEEF.builtInRegistryHolder()), 30, 2, 1, 0.8F);
        babies.add(EntityTypes.COW.builtInRegistryHolder(), calf, false);
        babies.add(EntityTypes.MOOSHROOM.builtInRegistryHolder(), calf, false);
        babies.add(EntityTypes.SHEEP.builtInRegistryHolder(), new CarcassData(List.of(new ItemStackTemplate(Items.LEATHER, 1), new ItemStackTemplate(com.mowmaster.projectcookbook.Registry.PCDairy.RENNET.get(), 1)), List.of(
                new CutRegion("shoulder", 0.0F, 0.35F, new ItemStackTemplate(PCButchery.LAMB_SHOULDER.get()), 1),
                new CutRegion("rack", 0.35F, 0.65F, new ItemStackTemplate(PCButchery.LAMB_RACK.get()), 1),
                new CutRegion("leg", 0.65F, 1.0F, new ItemStackTemplate(PCButchery.LEG_OF_LAMB.get()), 1)),
                2, List.of(new ItemStackTemplate(Items.BONE, 1)), List.of(Items.MUTTON.builtInRegistryHolder(), Items.COOKED_MUTTON.builtInRegistryHolder()), 25, 2, 1, 0.7F), false);

        // Blood: a cooking pot liquid
        var liquids = builder(PCDataMaps.POT_LIQUIDS);
        liquids.add(PCButchery.BLOOD_BUCKET, new PotLiquidSource(BLOOD, PotLiquidSource.BUCKET, Optional.of(new ItemStackTemplate(Items.BUCKET)), Optional.of(com.mowmaster.projectcookbook.Cooking.LiquidLook.of(0x8A0303, 0xE0))), false);
        liquids.add(PCButchery.BLOOD_BOTTLE, new PotLiquidSource(BLOOD, PotLiquidSource.BOTTLE, Optional.of(new ItemStackTemplate(Items.GLASS_BOTTLE))), false);

        // Curing rack: raw -> cured, seconds
        var curing = builder(PCDataMaps.CURING);
        // Preserving: fruit dries on a curing rack without salt; fruit simmered in syrup dries into candied fruit
        curing.add(Items.APPLE.builtInRegistryHolder(), CuringRecipe.drying(new ItemStackTemplate(com.mowmaster.projectcookbook.Registry.PCPreserving.DRIED_APPLE.get()), 300), false);
        curing.add(Items.SWEET_BERRIES.builtInRegistryHolder(), CuringRecipe.drying(new ItemStackTemplate(com.mowmaster.projectcookbook.Registry.PCPreserving.DRIED_SWEET_BERRIES.get()), 240), false);
        curing.add(Items.GLOW_BERRIES.builtInRegistryHolder(), CuringRecipe.drying(new ItemStackTemplate(com.mowmaster.projectcookbook.Registry.PCPreserving.DRIED_GLOW_BERRIES.get()), 240), false);
        // Chili and cayenne peppers dry on the rack, for the quern
        curing.add(com.mowmaster.projectcookbook.Registry.PCCrops.PRODUCE.get(com.mowmaster.projectcookbook.Registry.PCCrops.Crop.CHILI_PEPPER), CuringRecipe.drying(new ItemStackTemplate(com.mowmaster.projectcookbook.Registry.PCCrops.DRIED_CHILI_PEPPER.get()), 180), false);
        curing.add(com.mowmaster.projectcookbook.Registry.PCCrops.PRODUCE.get(com.mowmaster.projectcookbook.Registry.PCCrops.Crop.CAYENNE_PEPPER), CuringRecipe.drying(new ItemStackTemplate(com.mowmaster.projectcookbook.Registry.PCCrops.DRIED_CAYENNE_PEPPER.get()), 180), false);
        // Fresh herbs dry on the rack (and gain a star, as everything dried there)
        for (var herb : com.mowmaster.projectcookbook.Registry.PCHerbs.Herb.values()) {
            curing.add(com.mowmaster.projectcookbook.Registry.PCHerbs.FRESH.get(herb), CuringRecipe.drying(new ItemStackTemplate(com.mowmaster.projectcookbook.Registry.PCHerbs.DRIED.get(herb).get()), 120), false);
        }
        // Greens dry into herbs for the quern
        for (var greens : List.of(com.mowmaster.projectcookbook.Registry.PCForaging.WILD_GREENS, com.mowmaster.projectcookbook.Registry.PCForaging.DANDELION_GREENS,
                com.mowmaster.projectcookbook.Registry.PCForaging.FIDDLEHEADS)) {
            curing.add(greens, CuringRecipe.drying(new ItemStackTemplate(com.mowmaster.projectcookbook.Registry.PCPantry.DRIED_HERBS.get()), 180), false);
        }
        curing.add(Items.MELON_SLICE.builtInRegistryHolder(), CuringRecipe.drying(new ItemStackTemplate(com.mowmaster.projectcookbook.Registry.PCPreserving.DRIED_MELON.get()), 300), false);
        curing.add(com.mowmaster.projectcookbook.Registry.PCPreserving.SYRUP_APPLE, CuringRecipe.drying(new ItemStackTemplate(com.mowmaster.projectcookbook.Registry.PCPreserving.CANDIED_APPLE.get()), 360), false);
        curing.add(com.mowmaster.projectcookbook.Registry.PCPreserving.SYRUP_MELON_RIND, CuringRecipe.drying(new ItemStackTemplate(com.mowmaster.projectcookbook.Registry.PCPreserving.CANDIED_MELON_RIND.get()), 360), false);
        curing.add(com.mowmaster.projectcookbook.Registry.PCPreserving.SYRUP_CHORUS_FRUIT, CuringRecipe.drying(new ItemStackTemplate(com.mowmaster.projectcookbook.Registry.PCPreserving.CANDIED_CHORUS_FRUIT.get()), 360), false);
        curing.add(Items.BEEF.builtInRegistryHolder(), new CuringRecipe(new ItemStackTemplate(PCButchery.JERKY.get()), 240), false);
        curing.add(Items.MUTTON.builtInRegistryHolder(), new CuringRecipe(new ItemStackTemplate(PCButchery.JERKY.get()), 240), false);
        curing.add(Items.PORKCHOP.builtInRegistryHolder(), new CuringRecipe(new ItemStackTemplate(PCButchery.SALT_PORK.get()), 300), false);
        curing.add(Items.COD.builtInRegistryHolder(), new CuringRecipe(new ItemStackTemplate(PCButchery.DRIED_FISH.get()), 180), false);
        curing.add(com.mowmaster.projectcookbook.Registry.PCFermenting.TARHANA_DOUGH, new CuringRecipe(new ItemStackTemplate(com.mowmaster.projectcookbook.Registry.PCFermenting.TARHANA.get()), 240), false);
        curing.add(Items.SALMON.builtInRegistryHolder(), new CuringRecipe(new ItemStackTemplate(PCButchery.DRIED_FISH.get()), 180), false);
    }

    private void farming() {
        // Cookbook hoes: the quality cap is kept in the advanced soil they till (the best crop quality it allows)
        var tools = builder(PCDataMaps.QUALITY_TOOLS);
        tools.add(PCFarming.HOE_WOOD, new QualityTool(QualityTier.POOR.lastLevel(), 1), false);            // Poor 3 stars
        tools.add(PCFarming.HOE_STONE, new QualityTool(QualityTier.COMMON.firstLevel() + 1, 1), false);    // Common 2 stars
        tools.add(PCFarming.HOE_COPPER, new QualityTool(QualityTier.COMMON.lastLevel(), 1), false);        // Common 3 stars
        tools.add(PCFarming.HOE_IRON, new QualityTool(QualityTier.FINE.lastLevel(), 1), false);            // Fine 3 stars
        tools.add(PCFarming.HOE_GOLD, new QualityTool(QualityTier.EXQUISITE.lastLevel(), 1), false);       // Exquisite 3 stars
        tools.add(PCFarming.HOE_NETHERITE, new QualityTool(QualityTier.MASTERWORK.lastLevel(), 1), false); // Masterwork 3 stars

        // Crops: what a harvest takes from the soil (and which nutrients matter to its quality)
        var crops = builder(PCDataMaps.CROP_NUTRIENTS);
        // nutrients N P K, water it likes (min-max %), climate it likes (biome temperature), water per growth stage
        crops.add(Blocks.WHEAT.builtInRegistryHolder(), new CropNeeds(12, 4, 4, 25, 75, 0.2F, 1.2F, 5), false);
        crops.add(Blocks.CARROTS.builtInRegistryHolder(), new CropNeeds(4, 4, 12, 35, 85, 0.0F, 1.0F, 6), false);
        crops.add(Blocks.POTATOES.builtInRegistryHolder(), new CropNeeds(4, 8, 10, 40, 90, 0.0F, 0.9F, 6), false);
        crops.add(Blocks.BEETROOTS.builtInRegistryHolder(), new CropNeeds(4, 12, 4, 30, 80, 0.3F, 1.4F, 5), false);
        // Field crops: alliums and celery like cool, damp soil; tomatoes and peppers warmth; rice standing water; saffron dry heat
        crops.add(com.mowmaster.projectcookbook.Registry.PCCrops.PLANTS.get(com.mowmaster.projectcookbook.Registry.PCCrops.Crop.GARLIC), new CropNeeds(6, 6, 8, 30, 70, -0.3F, 1.2F, 4), false);
        crops.add(com.mowmaster.projectcookbook.Registry.PCCrops.PLANTS.get(com.mowmaster.projectcookbook.Registry.PCCrops.Crop.ONION), new CropNeeds(6, 6, 8, 35, 80, -0.3F, 1.2F, 5), false);
        crops.add(com.mowmaster.projectcookbook.Registry.PCCrops.PLANTS.get(com.mowmaster.projectcookbook.Registry.PCCrops.Crop.CELERY), new CropNeeds(10, 4, 8, 50, 95, -0.2F, 1.0F, 7), false);
        crops.add(com.mowmaster.projectcookbook.Registry.PCCrops.PLANTS.get(com.mowmaster.projectcookbook.Registry.PCCrops.Crop.RICE), new CropNeeds(10, 6, 6, 75, 100, 0.5F, 2.0F, 9), false);
        crops.add(com.mowmaster.projectcookbook.Registry.PCCrops.PLANTS.get(com.mowmaster.projectcookbook.Registry.PCCrops.Crop.TOMATO), new CropNeeds(8, 8, 10, 40, 85, 0.5F, 1.8F, 6), false);
        crops.add(com.mowmaster.projectcookbook.Registry.PCCrops.PLANTS.get(com.mowmaster.projectcookbook.Registry.PCCrops.Crop.CHILI_PEPPER), new CropNeeds(6, 8, 8, 30, 75, 0.7F, 2.0F, 5), false);
        crops.add(com.mowmaster.projectcookbook.Registry.PCCrops.PLANTS.get(com.mowmaster.projectcookbook.Registry.PCCrops.Crop.CAYENNE_PEPPER), new CropNeeds(6, 8, 8, 30, 75, 0.7F, 2.0F, 5), false);
        crops.add(com.mowmaster.projectcookbook.Registry.PCCrops.PLANTS.get(com.mowmaster.projectcookbook.Registry.PCCrops.Crop.BLACK_PEPPER), new CropNeeds(8, 6, 8, 55, 95, 0.9F, 2.0F, 7), false);
        crops.add(com.mowmaster.projectcookbook.Registry.PCCrops.PLANTS.get(com.mowmaster.projectcookbook.Registry.PCCrops.Crop.SAFFRON), new CropNeeds(4, 8, 6, 20, 55, 0.4F, 2.0F, 3), false);
        crops.add(Blocks.TORCHFLOWER_CROP.builtInRegistryHolder(), new CropNeeds(6, 8, 6, 30, 70, 0.5F, 2.0F, 4), false);
        // Melons and pumpkins: their quality comes from the soil under the stem
        crops.add(Blocks.MELON_STEM.builtInRegistryHolder(), new CropNeeds(6, 8, 12, 40, 90, 0.5F, 2.0F, 6), false);
        crops.add(Blocks.PUMPKIN_STEM.builtInRegistryHolder(), new CropNeeds(6, 10, 10, 35, 85, 0.2F, 1.2F, 6), false);
        crops.add(Blocks.SWEET_BERRY_BUSH.builtInRegistryHolder(), new CropNeeds(4, 6, 10, 25, 80, -0.5F, 1.0F, 4), false);
        // Trees: what growing one from a sapling takes from the soil, the water and climate it grows in
        crops.add(Blocks.OAK_SAPLING.builtInRegistryHolder(), new CropNeeds(10, 8, 10, 25, 85, 0.3F, 1.2F, 10), false);
        crops.add(Blocks.BIRCH_SAPLING.builtInRegistryHolder(), new CropNeeds(8, 8, 8, 30, 85, 0.0F, 0.9F, 8), false);
        crops.add(Blocks.SPRUCE_SAPLING.builtInRegistryHolder(), new CropNeeds(8, 6, 8, 25, 80, -0.8F, 0.6F, 8), false);
        crops.add(Blocks.JUNGLE_SAPLING.builtInRegistryHolder(), new CropNeeds(12, 8, 10, 50, 100, 0.8F, 2.0F, 14), false);
        crops.add(Blocks.ACACIA_SAPLING.builtInRegistryHolder(), new CropNeeds(6, 8, 8, 10, 60, 1.0F, 2.5F, 6), false);
        crops.add(Blocks.DARK_OAK_SAPLING.builtInRegistryHolder(), new CropNeeds(12, 10, 12, 35, 90, 0.4F, 1.0F, 12), false);
        crops.add(Blocks.CHERRY_SAPLING.builtInRegistryHolder(), new CropNeeds(8, 10, 10, 30, 85, 0.3F, 1.0F, 8), false);
        crops.add(Blocks.PALE_OAK_SAPLING.builtInRegistryHolder(), new CropNeeds(10, 8, 10, 30, 90, 0.3F, 1.0F, 10), false);
        crops.add(Blocks.MANGROVE_PROPAGULE.builtInRegistryHolder(), new CropNeeds(10, 8, 8, 60, 100, 0.6F, 1.6F, 12), false);
        crops.add(com.mowmaster.projectcookbook.Registry.PCTrees.HICKORY.sapling(), new CropNeeds(10, 8, 10, 30, 85, 0.3F, 1.2F, 10), false);
        crops.add(com.mowmaster.projectcookbook.Registry.PCTrees.MAPLE.sapling(), new CropNeeds(10, 8, 8, 30, 85, 0.0F, 1.0F, 10), false);
        crops.add(com.mowmaster.projectcookbook.Registry.PCTrees.MESQUITE.sapling(), new CropNeeds(6, 6, 8, 5, 50, 1.0F, 2.5F, 4), false);
        crops.add(com.mowmaster.projectcookbook.Registry.PCTrees.APPLE.sapling(), new CropNeeds(10, 10, 12, 35, 85, 0.2F, 1.0F, 10), false);
        crops.add(com.mowmaster.projectcookbook.Registry.PCTrees.ALDER.sapling(), new CropNeeds(6, 8, 8, 50, 100, -0.2F, 0.9F, 12), false);
        crops.add(com.mowmaster.projectcookbook.Registry.PCTrees.PECAN.sapling(), new CropNeeds(12, 8, 10, 35, 90, 0.6F, 1.5F, 12), false);
        crops.add(com.mowmaster.projectcookbook.Registry.PCTrees.CHESTNUT.sapling(), new CropNeeds(10, 8, 10, 30, 85, 0.3F, 1.1F, 10), false);
        crops.add(com.mowmaster.projectcookbook.Registry.PCTrees.MULBERRY.sapling(), new CropNeeds(8, 8, 10, 30, 85, 0.5F, 1.5F, 8), false);
        crops.add(com.mowmaster.projectcookbook.Registry.PCTrees.JUNIPER.sapling(), new CropNeeds(6, 6, 6, 10, 70, -0.5F, 1.2F, 6), false);
        // Plants for fertilizer blocks (each block of a sugar cane, cactus, bamboo or kelp column is a harvest)
        crops.add(Blocks.SUGAR_CANE.builtInRegistryHolder(), new CropNeeds(3, 2, 6, 40, 100, 0.3F, 2.0F, 3), false);
        crops.add(Blocks.CACTUS.builtInRegistryHolder(), new CropNeeds(2, 2, 4, 0, 40, 0.8F, 2.5F, 1), false);
        crops.add(Blocks.BAMBOO.builtInRegistryHolder(), new CropNeeds(6, 2, 4, 30, 100, 0.5F, 2.0F, 2), false);
        crops.add(Blocks.NETHER_WART.builtInRegistryHolder(), new CropNeeds(4, 6, 4, 0, 100, -1.0F, 3.0F, 2), false);
        crops.add(Blocks.KELP.builtInRegistryHolder(), new CropNeeds(4, 4, 4, 0, 100, -1.0F, 2.0F, 0), false);
        crops.add(Blocks.CAVE_VINES.builtInRegistryHolder(), new CropNeeds(4, 6, 6, 0, 100, -1.0F, 2.0F, 2), false);
        crops.add(com.mowmaster.projectcookbook.Registry.PCBrewing.HOPS, new CropNeeds(8, 6, 8, 35, 85, -0.3F, 1.2F, 4), false);
        crops.add(com.mowmaster.projectcookbook.Registry.PCBrewing.RED_GRAPE_VINE, new CropNeeds(6, 8, 10, 25, 70, 0.3F, 1.6F, 4), false);
        crops.add(com.mowmaster.projectcookbook.Registry.PCBrewing.WHITE_GRAPE_VINE, new CropNeeds(6, 8, 10, 30, 75, 0.0F, 1.3F, 4), false);

        // Compost bin layers: nitrogen (wool, feathers, grass and leaves; meat, which composts four times slower),
        // phosphorus (seeds, bones and bone meal, fish), potassium (fruit, flowers, straw, kelp, sticks)
        var compost = builder(PCDataMaps.COMPOSTABLES);
        Compostable nitrogen = new Compostable(CompostElement.NITROGEN, false);
        Compostable meat = new Compostable(CompostElement.NITROGEN, true);
        Compostable phosphorus = new Compostable(CompostElement.PHOSPHORUS, false);
        Compostable potassium = new Compostable(CompostElement.POTASSIUM, false);
        compost.add(ItemTags.WOOL, nitrogen, false);
        compost.add(com.mowmaster.projectcookbook.Registry.PCBrewing.POMACE, potassium, false);
        compost.add(com.mowmaster.projectcookbook.Registry.PCBrewing.CRUSHED_RED_GRAPES, potassium, false);
        compost.add(com.mowmaster.projectcookbook.Registry.PCBrewing.CRUSHED_WHITE_GRAPES, potassium, false);
        compost.add(ItemTags.LEAVES, nitrogen, false);
        for (Item item : List.of(Items.FEATHER, Items.SHORT_GRASS, Items.TALL_GRASS, Items.FERN, Items.LARGE_FERN, Items.LEAF_LITTER, Items.BUSH)) {
            compost.add(item.builtInRegistryHolder(), nitrogen, false);
        }
        compost.add(Tags.Items.FOODS_RAW_MEAT, meat, false);
        compost.add(Items.ROTTEN_FLESH.builtInRegistryHolder(), meat, false);
        compost.add(Tags.Items.SEEDS, phosphorus, false);
        compost.add(Tags.Items.BONES, phosphorus, false);
        compost.add(Tags.Items.FOODS_RAW_FISH, phosphorus, false);
        compost.add(Items.BONE_MEAL.builtInRegistryHolder(), phosphorus, false);
        compost.add(Tags.Items.FOODS_FRUIT, potassium, false);
        // Vanilla's flowers tag (small and tall); NeoForge's flower tags are deprecated
        compost.add(net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM, Identifier.withDefaultNamespace("flowers")), potassium, false);
        compost.add(Tags.Items.CROPS_WHEAT, potassium, false);
        for (Item item : List.of(Items.KELP, Items.DRIED_KELP, Items.STICK, Items.SUGAR_CANE)) {
            compost.add(item.builtInRegistryHolder(), potassium, false);
        }
        // Our plants (seeds are in c:seeds, above): leafy herbs fresh or dried give nitrogen, spices phosphorus, and produce,
        // grapes, hop cones, dried fruit and cut produce potassium
        for (var item : com.mowmaster.projectcookbook.Farming.PlantItems.freshHerbs()) compost.add(item.get().builtInRegistryHolder(), nitrogen, false);
        for (var item : com.mowmaster.projectcookbook.Farming.PlantItems.driedHerbs()) compost.add(item.get().builtInRegistryHolder(), nitrogen, false);
        for (var item : com.mowmaster.projectcookbook.Farming.PlantItems.spices()) compost.add(item.get().builtInRegistryHolder(), phosphorus, false);
        for (var item : com.mowmaster.projectcookbook.Farming.PlantItems.crops()) {
            if (com.mowmaster.projectcookbook.Farming.PlantItems.freshHerbs().contains(item)) continue;
            compost.add(item.get().builtInRegistryHolder(), potassium, false);
        }
        for (var item : com.mowmaster.projectcookbook.Farming.PlantItems.driedAndCut()) compost.add(item.get().builtInRegistryHolder(), potassium, false);
    }

    private void husbandry() {
        var livestock = builder(PCDataMaps.LIVESTOCK);
        livestock.add(EntityTypes.COW.builtInRegistryHolder(), new LivestockData(8, 8), false);
        livestock.add(EntityTypes.MOOSHROOM.builtInRegistryHolder(), new LivestockData(8, 8), false);
        livestock.add(EntityTypes.PIG.builtInRegistryHolder(), new LivestockData(8, 8), false);
        livestock.add(EntityTypes.SHEEP.builtInRegistryHolder(), new LivestockData(10, 8), false);
        livestock.add(EntityTypes.GOAT.builtInRegistryHolder(), new LivestockData(6, 8), false);
        livestock.add(EntityTypes.CHICKEN.builtInRegistryHolder(), new LivestockData(12, 6), false);
        livestock.add(EntityTypes.RABBIT.builtInRegistryHolder(), new LivestockData(12, 6), false);
        // Bees: many to a hive, and hives near each other
        livestock.add(EntityTypes.BEE.builtInRegistryHolder(), new LivestockData(24, 8), false);
        // Aquaculture: fish (Aquaculture/AquacultureEvents) and turtles
        livestock.add(EntityTypes.COD.builtInRegistryHolder(), new LivestockData(10, 6), false);
        livestock.add(EntityTypes.SALMON.builtInRegistryHolder(), new LivestockData(8, 6), false);
        livestock.add(EntityTypes.TROPICAL_FISH.builtInRegistryHolder(), new LivestockData(12, 6), false);
        livestock.add(EntityTypes.PUFFERFISH.builtInRegistryHolder(), new LivestockData(4, 6), false);
        livestock.add(EntityTypes.TURTLE.builtInRegistryHolder(), new LivestockData(8, 8), false);
        livestock.add(EntityTypes.TADPOLE.builtInRegistryHolder(), new LivestockData(16, 4), false);
        livestock.add(EntityTypes.SQUID.builtInRegistryHolder(), new LivestockData(8, 8), false);
        livestock.add(EntityTypes.GLOW_SQUID.builtInRegistryHolder(), new LivestockData(8, 8), false);
        livestock.add(EntityTypes.DOLPHIN.builtInRegistryHolder(), new LivestockData(4, 12), false);
        livestock.add(EntityTypes.FROG.builtInRegistryHolder(), new LivestockData(8, 6), false);
        livestock.add(EntityTypes.AXOLOTL.builtInRegistryHolder(), new LivestockData(6, 6), false);
        livestock.add(EntityTypes.NAUTILUS.builtInRegistryHolder(), new LivestockData(4, 8), false);

        var fattening = builder(PCDataMaps.FATTENING_FEEDS);
        fattening.add(PCHusbandry.FATTENING_GRAIN_MIX, new FatteningFeed(List.of(EntityTypes.COW, EntityTypes.MOOSHROOM, EntityTypes.SHEEP, EntityTypes.GOAT)), false);
        fattening.add(PCHusbandry.HOG_SLOP, new FatteningFeed(List.of(EntityTypes.PIG)), false);
        fattening.add(PCHusbandry.POULTRY_MASH, new FatteningFeed(List.of(EntityTypes.CHICKEN, EntityTypes.RABBIT)), false);
        fattening.add(com.mowmaster.projectcookbook.Registry.PCAquaculture.FISH_PELLETS, new FatteningFeed(List.of(EntityTypes.COD, EntityTypes.SALMON, EntityTypes.TROPICAL_FISH,
                EntityTypes.PUFFERFISH, EntityTypes.TURTLE, EntityTypes.SQUID, EntityTypes.GLOW_SQUID, EntityTypes.DOLPHIN, EntityTypes.FROG,
                EntityTypes.AXOLOTL, EntityTypes.NAUTILUS)), false);
    }

    private static final Identifier BLOOD = Identifier.fromNamespaceAndPath(PCReferences.MODID, "blood");
    private static final Identifier MILK = Identifier.withDefaultNamespace("milk");
    private static final Identifier BROTH = Identifier.fromNamespaceAndPath(PCReferences.MODID, "broth");

    private static void bake(Builder<FryingRecipe, Item> builder, Item raw, Item baked, int seconds) {
        builder.add(raw.builtInRegistryHolder(), new FryingRecipe(new ItemStackTemplate(baked), seconds), false);
    }

    private static void forage(Builder<com.mowmaster.projectcookbook.Foraging.Forage, net.minecraft.world.level.block.Block> builder, net.minecraft.world.level.block.Block block,
                               Item food, int min, int max, float regrowDays) {
        builder.add(block.builtInRegistryHolder(), new com.mowmaster.projectcookbook.Foraging.Forage(food, min, max, regrowDays), false);
    }

    private static Builder<com.mowmaster.projectcookbook.Smoking.SmokingRecipe, Item> smoking;

    private static final com.mowmaster.projectcookbook.Cookbook.CookbookCategory PRESERVES = com.mowmaster.projectcookbook.Cookbook.CookbookCategory.PRESERVES;
    private static final com.mowmaster.projectcookbook.Cookbook.CookbookCategory SOUPS = com.mowmaster.projectcookbook.Cookbook.CookbookCategory.SOUPS;
    private static final com.mowmaster.projectcookbook.Cookbook.CookbookCategory BREWS = com.mowmaster.projectcookbook.Cookbook.CookbookCategory.BREWS;

    private static com.mowmaster.projectcookbook.Cookbook.CookbookRecipe.Step step(Item item, int count) {
        return com.mowmaster.projectcookbook.Cookbook.CookbookRecipe.Step.of(item, count);
    }

    /** A cookbook pot recipe. */
    private static com.mowmaster.projectcookbook.Cookbook.CookbookRecipe pot(com.mowmaster.projectcookbook.Cookbook.CookbookCategory category, int servings, int seconds,
                                                                       com.mowmaster.projectcookbook.Cookbook.CookbookRecipe.Liquid liquid,
                                                                       com.mowmaster.projectcookbook.Cookbook.CookbookRecipe.Step... steps) {
        return com.mowmaster.projectcookbook.Cookbook.CookbookRecipe.pot(category, List.of(steps), servings, seconds, liquid);
    }

    private static void fry(Builder<FryingRecipe, Item> builder, Item raw, Item cooked, int seconds) {
        builder.add(raw.builtInRegistryHolder(), new FryingRecipe(new ItemStackTemplate(cooked), seconds), false);
        // Meat and fish smoke too (not eggs or potatoes)
        boolean notMeat = raw == Items.POTATO || raw == Items.EGG || raw == Items.TURTLE_EGG;
        if (smoking != null && !notMeat) {
            float days = Math.max(1.0F, Math.min(3.0F, seconds / 15.0F));
            smoking.add(raw.builtInRegistryHolder(), com.mowmaster.projectcookbook.Smoking.SmokingRecipe.meat(cooked, Math.round(days * 4) / 4.0F), false);
        }
    }

    /** A squid's carcass: mantle, ink sacs and tentacles, 3 cuts; no bleeding (its ink replaces the ink sac it would drop). */
    private static void squid(Builder<CarcassData, net.minecraft.world.entity.EntityType<?>> carcasses, net.minecraft.world.entity.EntityType<?> type,
                              Item mantle, Item ink, Item tentacles) {
        carcasses.add(type.builtInRegistryHolder(), new CarcassData(List.of(), List.of(
                new CutRegion("mantle", 0.0F, 0.4F, new ItemStackTemplate(mantle), 2),
                new CutRegion("ink", 0.4F, 0.6F, new ItemStackTemplate(ink), 2),
                new CutRegion("tentacles", 0.6F, 1.0F, new ItemStackTemplate(tentacles), 2)),
                3, List.of(), List.of(ink.builtInRegistryHolder()), 0, 1, 0, 1.0F), false);
    }

    /** A fish's carcass: head, belly, caviar, back (fillet) and tail; 2 cuts (fattening adds up to 3). */
    private static void fish(Builder<CarcassData, net.minecraft.world.entity.EntityType<?>> carcasses, net.minecraft.world.entity.EntityType<?> type,
                             com.mowmaster.projectcookbook.Aquaculture.FishKind kind, Item raw, Item cooked, float length) {
        carcasses.add(type.builtInRegistryHolder(), new CarcassData(List.of(), List.of(
                new CutRegion("head", 0.0F, 0.15F, new ItemStackTemplate(com.mowmaster.projectcookbook.Registry.PCAquaculture.cut(kind, com.mowmaster.projectcookbook.Aquaculture.FishCut.HEAD).get()), 1),
                new CutRegion("belly", 0.15F, 0.4F, new ItemStackTemplate(com.mowmaster.projectcookbook.Registry.PCAquaculture.cut(kind, com.mowmaster.projectcookbook.Aquaculture.FishCut.BELLY).get()), 2),
                new CutRegion("caviar", 0.4F, 0.5F, new ItemStackTemplate(com.mowmaster.projectcookbook.Registry.PCAquaculture.cut(kind, com.mowmaster.projectcookbook.Aquaculture.FishCut.CAVIAR).get()), 1),
                new CutRegion("back", 0.5F, 0.75F, new ItemStackTemplate(com.mowmaster.projectcookbook.Registry.PCAquaculture.cut(kind, com.mowmaster.projectcookbook.Aquaculture.FishCut.FILLET).get()), 2),
                new CutRegion("tail", 0.75F, 1.0F, new ItemStackTemplate(com.mowmaster.projectcookbook.Registry.PCAquaculture.cut(kind, com.mowmaster.projectcookbook.Aquaculture.FishCut.TAIL).get()), 2)),
                2, List.of(new ItemStackTemplate(Items.BONE_MEAL, 1)), List.of(raw.builtInRegistryHolder(), cooked.builtInRegistryHolder(), Items.BONE_MEAL.builtInRegistryHolder()),
                0, 1, 0, length), false);
    }

    // ---- Food effects (Food/FoodEffects) ----
    // Proteins strengthen, dairy makes you resilient, vegetables help with the world around you, fruit helps you get
    // around, grains help you get what you're after (one tool each), herbs heal, spices boost your attributes. Every cut of a creature shares its effect (potency by cut: raw less, prime cuts more);
    // dairy goes by its milk; each vegetable, grain and fruit has its own. Aged, cured and fermented things last longer.
    /** Raw ingredients: eaten as they are they give no effect, only what's made from them does (foraged foods aren't raw). */
    private static java.util.Set<Item> RAW = java.util.Set.of();

    private static java.util.Set<Item> rawIngredients() {
        java.util.Set<Item> raw = new java.util.HashSet<>(List.of(Items.BEEF, Items.PORKCHOP, Items.CHICKEN, Items.MUTTON, Items.RABBIT,
                Items.COD, Items.SALMON, Items.TROPICAL_FISH, Items.EGG, Items.MILK_BUCKET, Items.CARROT, Items.POTATO, Items.BEETROOT,
                Items.PUMPKIN, Items.MELON_SLICE, Items.WHEAT));
        for (var cut : List.of(PCButchery.BRISKET, PCButchery.RIBEYE, PCButchery.SIRLOIN, PCButchery.T_BONE, PCButchery.VEAL_CHOP, PCButchery.VEAL_CUTLET,
                PCButchery.VEAL_SHANK, PCButchery.GROUND_BEEF, PCButchery.RAW_BACON, PCButchery.PORK_LOIN, PCButchery.RAW_HAM, PCButchery.PORK_CHEEK,
                PCButchery.PORK_BELLY, PCButchery.CHICKEN_BREAST, PCButchery.DRUMSTICK, PCButchery.LAMB_RACK, PCButchery.LEG_OF_LAMB,
                PCButchery.LAMB_SHOULDER, PCButchery.MUTTON_CHOP, PCButchery.LEG_OF_MUTTON)) {
            raw.add(cut.get());
        }
        // Raw fish cuts (caviar is eaten as it is), sea creatures' raw meat, turtle and shark
        for (var kind : com.mowmaster.projectcookbook.Aquaculture.FishKind.values()) {
            for (var cut : com.mowmaster.projectcookbook.Aquaculture.FishCut.values()) {
                var item = com.mowmaster.projectcookbook.Registry.PCAquaculture.cut(kind, cut);
                if (item != null && cut != com.mowmaster.projectcookbook.Aquaculture.FishCut.CAVIAR) raw.add(item.get());
            }
        }
        for (var meat : com.mowmaster.projectcookbook.Registry.PCAquaculture.creatureMeats().keySet()) raw.add(meat.get());
        raw.add(com.mowmaster.projectcookbook.Registry.PCAquaculture.TURTLE_MEAT.get());
        raw.add(com.mowmaster.projectcookbook.Registry.PCAquaculture.SHARK_MEAT.get());
        raw.add(com.mowmaster.projectcookbook.Registry.PCAquaculture.SHARK_FIN.get());
        // Farmed produce, fresh herbs and grapes
        for (var item : com.mowmaster.projectcookbook.Farming.PlantItems.crops()) raw.add(item.get());
        return raw;
    }

    private void foodEffects() {
        var effects = builder(PCDataMaps.FOOD_EFFECTS);
        RAW = rawIngredients();

        // ---- Proteins ----
        // Cow (and veal): Strength
        effect(effects, MobEffects.STRENGTH, 0.75F, 1.0F, Items.BEEF, PCButchery.BRISKET.get(), PCButchery.RIBEYE.get(), PCButchery.SIRLOIN.get(), PCButchery.T_BONE.get(),
                PCButchery.VEAL_CHOP.get(), PCButchery.VEAL_CUTLET.get(), PCButchery.VEAL_SHANK.get(), PCButchery.GROUND_BEEF.get());
        effect(effects, MobEffects.STRENGTH, 1.0F, 1.0F, Items.COOKED_BEEF, PCButchery.COOKED_BRISKET.get(), PCButchery.COOKED_VEAL_CHOP.get(), PCButchery.COOKED_VEAL_CUTLET.get(), PCButchery.BRAISED_VEAL_SHANK.get());
        effect(effects, MobEffects.STRENGTH, 1.25F, 1.0F, PCButchery.COOKED_RIBEYE.get(), PCButchery.COOKED_SIRLOIN.get(), PCButchery.COOKED_T_BONE.get());
        effect(effects, MobEffects.STRENGTH, 1.0F, 1.5F, PCButchery.JERKY.get());
        // Pig: Health Boost
        effect(effects, MobEffects.HEALTH_BOOST, 0.75F, 1.0F, Items.PORKCHOP, PCButchery.RAW_BACON.get(), PCButchery.PORK_LOIN.get(), PCButchery.RAW_HAM.get(),
                PCButchery.PORK_CHEEK.get(), PCButchery.PORK_BELLY.get());
        effect(effects, MobEffects.HEALTH_BOOST, 1.0F, 1.0F, Items.COOKED_PORKCHOP, PCButchery.COOKED_PORK_LOIN.get(), PCButchery.COOKED_HAM.get());
        effect(effects, MobEffects.HEALTH_BOOST, 1.0F, 1.25F, PCButchery.COOKED_BACON.get());
        effect(effects, MobEffects.HEALTH_BOOST, 1.0F, 1.5F, PCButchery.SALT_PORK.get());
        effect(effects, MobEffects.HEALTH_BOOST, 1.25F, 2.0F, PCButchery.GUANCIALE.get(), PCButchery.PANCETTA.get());
        // Chicken (and its eggs): Absorption
        effect(effects, MobEffects.ABSORPTION, 0.75F, 1.0F, Items.CHICKEN, PCButchery.CHICKEN_BREAST.get(), PCButchery.DRUMSTICK.get(), Items.EGG);
        effect(effects, MobEffects.ABSORPTION, 1.0F, 1.0F, Items.COOKED_CHICKEN, PCButchery.COOKED_CHICKEN_BREAST.get(), PCButchery.COOKED_DRUMSTICK.get(), PCCooking.FRIED_EGG.get());
        effect(effects, MobEffects.ABSORPTION, 1.0F, 1.5F, com.mowmaster.projectcookbook.Registry.PCFermenting.PICKLED_EGG.get());
        // Sheep: Steadfast
        effect(effects, PCMobEffects.STEADFAST, 0.75F, 1.0F, Items.MUTTON, PCButchery.LAMB_RACK.get(), PCButchery.LEG_OF_LAMB.get(), PCButchery.LAMB_SHOULDER.get(),
                PCButchery.MUTTON_CHOP.get(), PCButchery.LEG_OF_MUTTON.get());
        effect(effects, PCMobEffects.STEADFAST, 1.0F, 1.0F, Items.COOKED_MUTTON, PCButchery.COOKED_MUTTON_CHOP.get(), PCButchery.ROAST_LEG_OF_MUTTON.get(), PCButchery.ROAST_LAMB_SHOULDER.get());
        effect(effects, PCMobEffects.STEADFAST, 1.25F, 1.0F, PCButchery.COOKED_LAMB_RACK.get(), PCButchery.ROAST_LEG_OF_LAMB.get());
        // Rabbit: Regeneration
        effect(effects, MobEffects.REGENERATION, 0.75F, 1.0F, Items.RABBIT);
        effect(effects, MobEffects.REGENERATION, 1.0F, 1.0F, Items.COOKED_RABBIT);
        // Fish, by kind: cod and tropical fish Regeneration, salmon Lifesteal, pufferfish (prepared on the hook) Thorns
        fish(effects, com.mowmaster.projectcookbook.Aquaculture.FishKind.COD, MobEffects.REGENERATION, Items.COD, Items.COOKED_COD);
        fish(effects, com.mowmaster.projectcookbook.Aquaculture.FishKind.SALMON, PCMobEffects.LIFESTEAL, Items.SALMON, Items.COOKED_SALMON);
        fish(effects, com.mowmaster.projectcookbook.Aquaculture.FishKind.TROPICAL, MobEffects.REGENERATION, Items.TROPICAL_FISH, null);
        fish(effects, com.mowmaster.projectcookbook.Aquaculture.FishKind.PUFFER, PCMobEffects.THORNS, null, null);
        effect(effects, MobEffects.REGENERATION, 1.0F, 1.5F, PCButchery.DRIED_FISH.get(), com.mowmaster.projectcookbook.Registry.PCFermenting.RAKFISK.get(),
                com.mowmaster.projectcookbook.Registry.PCFermenting.SURSTROMMING.get());
        effect(effects, MobEffects.REGENERATION, 0.5F, 1.5F, com.mowmaster.projectcookbook.Registry.PCFermenting.FISH_SAUCE.get());
        // Other sea creatures
        creature(effects, MobEffects.REGENERATION, com.mowmaster.projectcookbook.Registry.PCAquaculture.SQUID_MANTLE.get(), com.mowmaster.projectcookbook.Registry.PCAquaculture.COOKED_SQUID_MANTLE.get(),
                com.mowmaster.projectcookbook.Registry.PCAquaculture.SQUID_TENTACLES.get(), com.mowmaster.projectcookbook.Registry.PCAquaculture.COOKED_SQUID_TENTACLES.get(),
                com.mowmaster.projectcookbook.Registry.PCAquaculture.GLOW_SQUID_MANTLE.get(), com.mowmaster.projectcookbook.Registry.PCAquaculture.COOKED_GLOW_SQUID_MANTLE.get(),
                com.mowmaster.projectcookbook.Registry.PCAquaculture.GLOW_SQUID_TENTACLES.get(), com.mowmaster.projectcookbook.Registry.PCAquaculture.COOKED_GLOW_SQUID_TENTACLES.get(),
                com.mowmaster.projectcookbook.Registry.PCAquaculture.AXOLOTL_MEAT.get(), com.mowmaster.projectcookbook.Registry.PCAquaculture.COOKED_AXOLOTL_MEAT.get(),
                com.mowmaster.projectcookbook.Registry.PCAquaculture.FROG_LEGS.get(), com.mowmaster.projectcookbook.Registry.PCAquaculture.COOKED_FROG_LEGS.get());
        creature(effects, MobEffects.STRENGTH, com.mowmaster.projectcookbook.Registry.PCAquaculture.DOLPHIN_MEAT.get(), com.mowmaster.projectcookbook.Registry.PCAquaculture.COOKED_DOLPHIN_MEAT.get());
        creature(effects, MobEffects.ABSORPTION, com.mowmaster.projectcookbook.Registry.PCAquaculture.NAUTILUS_MEAT.get(), com.mowmaster.projectcookbook.Registry.PCAquaculture.COOKED_NAUTILUS_MEAT.get());
        creature(effects, MobEffects.HEALTH_BOOST, com.mowmaster.projectcookbook.Registry.PCAquaculture.TURTLE_MEAT.get(), com.mowmaster.projectcookbook.Registry.PCAquaculture.COOKED_TURTLE_MEAT.get());
        creature(effects, PCMobEffects.LIFESTEAL, com.mowmaster.projectcookbook.Registry.PCAquaculture.SHARK_MEAT.get(), com.mowmaster.projectcookbook.Registry.PCAquaculture.COOKED_SHARK_MEAT.get());
        effect(effects, PCMobEffects.LIFESTEAL, 1.0F, 1.25F, com.mowmaster.projectcookbook.Registry.PCAquaculture.SHARK_FIN.get());
        // Nuts: Absorption
        effect(effects, MobEffects.ABSORPTION, 0.5F, 1.0F, com.mowmaster.projectcookbook.Registry.PCForaging.ACORNS.get(), com.mowmaster.projectcookbook.Registry.PCForaging.PINE_NUTS.get(),
                com.mowmaster.projectcookbook.Registry.PCForaging.BEECHNUTS.get());
        effect(effects, MobEffects.ABSORPTION, 0.75F, 1.0F, com.mowmaster.projectcookbook.Registry.PCForaging.ROASTED_ACORNS.get(), com.mowmaster.projectcookbook.Registry.PCForaging.ROASTED_PINE_NUTS.get(),
                com.mowmaster.projectcookbook.Registry.PCForaging.ROASTED_BEECHNUTS.get());

        // ---- Dairy: by milk (cow Resistance, goat Fire Resistance, mare Fungal), stronger the more refined ----
        dairy(effects, 0.5F, 1.0F, Items.MILK_BUCKET);
        dairy(effects, 0.75F, 1.0F, com.mowmaster.projectcookbook.Registry.PCDairy.CREAM.get(), com.mowmaster.projectcookbook.Registry.PCDairy.BUTTERMILK.get(),
                com.mowmaster.projectcookbook.Registry.PCDairy.LASSI.get(), com.mowmaster.projectcookbook.Registry.PCDairy.AYRAN.get());
        dairy(effects, 1.0F, 1.0F, com.mowmaster.projectcookbook.Registry.PCDairy.BUTTER.get(), com.mowmaster.projectcookbook.Registry.PCDairy.RICOTTA.get(),
                com.mowmaster.projectcookbook.Registry.PCDairy.CURDS.get());
        dairy(effects, 1.0F, 1.25F, com.mowmaster.projectcookbook.Registry.PCDairy.CULTURED_BUTTER.get(), com.mowmaster.projectcookbook.Registry.PCDairy.YOGURT.get(),
                com.mowmaster.projectcookbook.Registry.PCDairy.SOUR_CREAM.get(), com.mowmaster.projectcookbook.Registry.PCDairy.CREME_FRAICHE.get(),
                com.mowmaster.projectcookbook.Registry.PCDairy.KEFIR.get(), com.mowmaster.projectcookbook.Registry.PCDairy.FILMJOLK.get(),
                com.mowmaster.projectcookbook.Registry.PCDairy.AMASI.get(), com.mowmaster.projectcookbook.Registry.PCDairy.KUMIS.get(),
                com.mowmaster.projectcookbook.Registry.PCDairy.SKYR.get(), com.mowmaster.projectcookbook.Registry.PCDairy.LABNEH.get(),
                com.mowmaster.projectcookbook.Registry.PCDairy.QUARK.get(), com.mowmaster.projectcookbook.Registry.PCDairy.COTTAGE_CHEESE.get());
        dairy(effects, 1.25F, 1.0F, com.mowmaster.projectcookbook.Registry.PCDairy.MOZZARELLA.get());
        dairy(effects, 1.5F, 1.5F, com.mowmaster.projectcookbook.Registry.PCDairy.CHEESE_WHEEL.get(), com.mowmaster.projectcookbook.Registry.PCDairy.CHEESE_WEDGE.get());
        dairy(effects, 1.5F, 2.0F, com.mowmaster.projectcookbook.Registry.PCDairy.BLUE_CHEESE_WEDGE.get());
        dairy(effects, 2.0F, 2.0F, com.mowmaster.projectcookbook.Registry.PCDairy.ROMANO_WEDGE.get());

        // ---- Vegetables: the world around you ----
        effect(effects, MobEffects.NIGHT_VISION, 1.0F, 1.0F, Items.CARROT, com.mowmaster.projectcookbook.Registry.PCCrops.DICED_CARROT.get());
        effect(effects, MobEffects.NIGHT_VISION, 2.0F, 1.0F, Items.GOLDEN_CARROT);
        effect(effects, MobEffects.NIGHT_VISION, 1.0F, 1.5F, com.mowmaster.projectcookbook.Registry.PCFermenting.PICKLED_CARROTS.get(), com.mowmaster.projectcookbook.Registry.PCFermenting.FERMENTED_CARROTS.get());
        effect(effects, PCMobEffects.GATHERING, 0.75F, 1.0F, Items.POTATO);
        effect(effects, PCMobEffects.GATHERING, 1.0F, 1.0F, Items.BAKED_POTATO);
        effect(effects, MobEffects.LUCK, 1.0F, 1.0F, Items.BEETROOT);
        effect(effects, MobEffects.LUCK, 1.0F, 1.5F, com.mowmaster.projectcookbook.Registry.PCFermenting.PICKLED_BEETROOT.get());
        effect(effects, PCMobEffects.INSIGHT, 1.0F, 1.0F, Items.PUMPKIN);
        effect(effects, MobEffects.WATER_BREATHING, 0.5F, 1.0F, Items.KELP, Items.SEAGRASS);
        effect(effects, MobEffects.WATER_BREATHING, 0.75F, 1.0F, Items.DRIED_KELP);
        effect(effects, MobEffects.WATER_BREATHING, 1.0F, 1.5F, com.mowmaster.projectcookbook.Registry.PCFermenting.FERMENTED_KELP.get());
        effect(effects, MobEffects.CONDUIT_POWER, 1.0F, 1.0F, com.mowmaster.projectcookbook.Registry.PCForaging.SEA_GREENS.get());
        effect(effects, MobEffects.CONDUIT_POWER, 1.0F, 1.5F, com.mowmaster.projectcookbook.Registry.PCAquaculture.PICKLED_SEA_PICKLES.get());
        effect(effects, MobEffects.BREATH_OF_THE_NAUTILUS, 1.0F, 1.0F, com.mowmaster.projectcookbook.Registry.PCForaging.LILY_PAD_STEM.get());
        // Mushrooms: brown Gathering, red Reach, crimson Fire Resistance, warped Invisibility
        effect(effects, PCMobEffects.GATHERING, 0.75F, 1.0F, Items.BROWN_MUSHROOM, com.mowmaster.projectcookbook.Registry.PCForaging.BROWN_MUSHROOM_CAP.get());
        effect(effects, PCMobEffects.GATHERING, 1.0F, 1.0F, com.mowmaster.projectcookbook.Registry.PCForaging.COOKED_BROWN_MUSHROOM_CAP.get());
        effect(effects, PCMobEffects.REACH, 0.75F, 1.0F, Items.RED_MUSHROOM, com.mowmaster.projectcookbook.Registry.PCForaging.RED_MUSHROOM_CAP.get());
        effect(effects, PCMobEffects.REACH, 1.0F, 1.0F, com.mowmaster.projectcookbook.Registry.PCForaging.COOKED_RED_MUSHROOM_CAP.get());
        effect(effects, MobEffects.FIRE_RESISTANCE, 0.75F, 1.0F, com.mowmaster.projectcookbook.Registry.PCForaging.CRIMSON_CAP.get());
        effect(effects, MobEffects.FIRE_RESISTANCE, 1.0F, 1.0F, com.mowmaster.projectcookbook.Registry.PCForaging.COOKED_CRIMSON_CAP.get());
        effect(effects, MobEffects.INVISIBILITY, 0.75F, 1.0F, com.mowmaster.projectcookbook.Registry.PCForaging.WARPED_CAP.get());
        effect(effects, MobEffects.INVISIBILITY, 1.0F, 1.0F, com.mowmaster.projectcookbook.Registry.PCForaging.COOKED_WARPED_CAP.get());
        effect(effects, PCMobEffects.GATHERING, 1.0F, 1.5F, com.mowmaster.projectcookbook.Registry.PCFermenting.PICKLED_MUSHROOMS.get());
        // Crops (whole and cut share their crop's effect; fresh peppers are vegetables, dried and ground ones spices below)
        var crops = com.mowmaster.projectcookbook.Registry.PCCrops.PRODUCE;
        effect(effects, MobEffects.HERO_OF_THE_VILLAGE, 1.0F, 1.0F, crops.get(com.mowmaster.projectcookbook.Registry.PCCrops.Crop.GARLIC).get(), com.mowmaster.projectcookbook.Registry.PCCrops.MINCED_GARLIC.get());
        effect(effects, PCMobEffects.GREEN_THUMB, 1.0F, 1.0F, crops.get(com.mowmaster.projectcookbook.Registry.PCCrops.Crop.ONION).get(), com.mowmaster.projectcookbook.Registry.PCCrops.SLICED_ONION.get(),
                com.mowmaster.projectcookbook.Registry.PCCrops.DICED_ONION.get());
        effect(effects, PCMobEffects.COOLING, 1.0F, 1.0F, crops.get(com.mowmaster.projectcookbook.Registry.PCCrops.Crop.CELERY).get(), com.mowmaster.projectcookbook.Registry.PCCrops.CHOPPED_CELERY.get());
        effect(effects, PCMobEffects.PHOTOSYNTHESIS, 1.0F, 1.0F, crops.get(com.mowmaster.projectcookbook.Registry.PCCrops.Crop.TOMATO).get(), com.mowmaster.projectcookbook.Registry.PCCrops.TOMATO_SLICES.get(),
                com.mowmaster.projectcookbook.Registry.PCCrops.DICED_TOMATOES.get());
        effect(effects, PCMobEffects.WARMED, 1.0F, 1.0F, crops.get(com.mowmaster.projectcookbook.Registry.PCCrops.Crop.CHILI_PEPPER).get());
        effect(effects, MobEffects.FIRE_RESISTANCE, 1.0F, 1.0F, crops.get(com.mowmaster.projectcookbook.Registry.PCCrops.Crop.CAYENNE_PEPPER).get());

        // ---- Herbs: health. Seasonings, by the unit for the whole batch (Food/FoodEffect.seasoning): potency per unit so
        // one of any form is about a pinch's worth (fresh 8 units, dried 4, crushed 1); dried keeps longer ----
        herb(effects, com.mowmaster.projectcookbook.Registry.PCHerbs.Herb.BASIL, MobEffects.REGENERATION);
        herb(effects, com.mowmaster.projectcookbook.Registry.PCHerbs.Herb.OREGANO, PCMobEffects.PURIFYING);
        herb(effects, com.mowmaster.projectcookbook.Registry.PCHerbs.Herb.ROSEMARY, MobEffects.HEALTH_BOOST);
        herb(effects, com.mowmaster.projectcookbook.Registry.PCHerbs.Herb.THYME, MobEffects.ABSORPTION);
        herb(effects, com.mowmaster.projectcookbook.Registry.PCHerbs.Herb.PARSLEY, PCMobEffects.SECOND_WIND);
        herb(effects, com.mowmaster.projectcookbook.Registry.PCHerbs.Herb.SAGE, PCMobEffects.HEARTY);
        herb(effects, com.mowmaster.projectcookbook.Registry.PCHerbs.Herb.MARJORAM, PCMobEffects.LIFESTEAL);
        herb(effects, com.mowmaster.projectcookbook.Registry.PCHerbs.Herb.FENNEL, PCMobEffects.FUNGAL);
        // Mixed herbs from the pantry
        seasoning(effects, MobEffects.REGENERATION, 0.5F, 1.25F, com.mowmaster.projectcookbook.Registry.PCPantry.DRIED_HERBS.get());
        seasoning(effects, MobEffects.REGENERATION, 1.0F, 1.25F, com.mowmaster.projectcookbook.Registry.PCPantry.GROUND_HERBS.get());
        // Italian seasoning: its herbs, a share of each per unit
        effects.add(PCCooking.ITALIAN_SEASONING, FoodEffect.blend(List.of(com.mowmaster.projectcookbook.Registry.PCHerbs.Herb.BASIL, com.mowmaster.projectcookbook.Registry.PCHerbs.Herb.OREGANO,
                com.mowmaster.projectcookbook.Registry.PCHerbs.Herb.ROSEMARY, com.mowmaster.projectcookbook.Registry.PCHerbs.Herb.THYME, com.mowmaster.projectcookbook.Registry.PCHerbs.Herb.MARJORAM)
                .stream().<Holder<Item>>map(herb -> com.mowmaster.projectcookbook.Registry.PCHerbs.CRUSHED.get(herb).get().builtInRegistryHolder()).toList()), false);

        // ---- Spices: attributes for you and your gear. Seasonings too (whole peppers count by the unit like the rest) ----
        // Salt: Hardened (armour)
        seasoning(effects, PCMobEffects.HARDENED, 1.0F, 1.25F, FirstDraftItemRegistry.FIRSTDRAFT_SALT.get());
        // Black pepper: Keen (attack speed)
        seasoning(effects, PCMobEffects.KEEN, 0.5F, 1.25F, crops.get(com.mowmaster.projectcookbook.Registry.PCCrops.Crop.BLACK_PEPPER).get());
        seasoning(effects, PCMobEffects.KEEN, 1.0F, 1.0F, com.mowmaster.projectcookbook.Registry.PCCrops.GROUND_BLACK_PEPPER.get());
        // Dried chili: Fiery (attack damage)
        seasoning(effects, PCMobEffects.FIERY, 0.5F, 1.25F, com.mowmaster.projectcookbook.Registry.PCCrops.DRIED_CHILI_PEPPER.get());
        seasoning(effects, PCMobEffects.FIERY, 1.25F, 1.25F, com.mowmaster.projectcookbook.Registry.PCCrops.CRUSHED_RED_PEPPER.get());
        // Dried cayenne: Forceful (knockback)
        seasoning(effects, PCMobEffects.FORCEFUL, 0.5F, 1.25F, com.mowmaster.projectcookbook.Registry.PCCrops.DRIED_CAYENNE_PEPPER.get());
        seasoning(effects, PCMobEffects.FORCEFUL, 1.25F, 1.25F, com.mowmaster.projectcookbook.Registry.PCCrops.CAYENNE_POWDER.get());
        // Saffron: Gilded (armour toughness)
        seasoning(effects, PCMobEffects.GILDED, 1.5F, 1.25F, crops.get(com.mowmaster.projectcookbook.Registry.PCCrops.Crop.SAFFRON).get());
        // Wild greens and shoots
        effect(effects, PCMobEffects.PHOTOSYNTHESIS, 1.0F, 1.0F, com.mowmaster.projectcookbook.Registry.PCForaging.WILD_GREENS.get());
        effect(effects, PCMobEffects.REACH, 1.0F, 1.0F, com.mowmaster.projectcookbook.Registry.PCForaging.FIDDLEHEADS.get());
        effect(effects, PCMobEffects.GATHERING, 1.0F, 1.0F, com.mowmaster.projectcookbook.Registry.PCForaging.DANDELION_GREENS.get());
        effect(effects, PCMobEffects.GREEN_THUMB, 1.0F, 1.0F, com.mowmaster.projectcookbook.Registry.PCForaging.EDIBLE_FLOWERS.get());
        effect(effects, PCMobEffects.REACH, 0.75F, 1.0F, com.mowmaster.projectcookbook.Registry.PCForaging.BAMBOO_SHOOT.get());
        effect(effects, PCMobEffects.REACH, 1.0F, 1.0F, com.mowmaster.projectcookbook.Registry.PCForaging.COOKED_BAMBOO_SHOOT.get());
        effect(effects, PCMobEffects.COOLING, 0.75F, 1.0F, com.mowmaster.projectcookbook.Registry.PCForaging.NOPAL.get());
        effect(effects, PCMobEffects.COOLING, 1.0F, 1.0F, com.mowmaster.projectcookbook.Registry.PCForaging.GRILLED_NOPAL.get());
        effect(effects, MobEffects.LUCK, 1.0F, 1.0F, com.mowmaster.projectcookbook.Registry.PCForaging.SUGAR_CANE_ROOT.get());

        // ---- Grains: getting what you're after. Each speeds one kind of tool (Haste only as an evolved effect) ----
        // Wheat: Quarrying (pickaxes)
        effect(effects, PCMobEffects.QUARRYING, 0.5F, 1.0F, Items.WHEAT, FirstDraftItemRegistry.FIRSTDRAFT_FLOUR_WHEAT_WHOLE.get());
        effect(effects, PCMobEffects.QUARRYING, 1.0F, 1.0F, Items.BREAD, PCBlocks.PLATE_ITEMS.get(PlateTier.TRENCHER).get());
        effect(effects, PCMobEffects.QUARRYING, 1.0F, 1.25F, FirstDraftItemRegistry.FIRSTDRAFT_BREAD_SOURDOUGH.get());
        effect(effects, PCMobEffects.QUARRYING, 0.75F, 1.5F, com.mowmaster.projectcookbook.Registry.PCFermenting.TARHANA.get());
        // Rice: Digging (shovels)
        effect(effects, PCMobEffects.DIGGING, 1.0F, 1.0F, crops.get(com.mowmaster.projectcookbook.Registry.PCCrops.Crop.RICE).get());
        // Barley malt: Lumbering (axes)
        effect(effects, PCMobEffects.LUMBERING, 0.75F, 1.0F, com.mowmaster.projectcookbook.Registry.PCBrewing.MALT.get(), com.mowmaster.projectcookbook.Registry.PCBrewing.CRUSHED_MALT.get());
        // Millet (boza): Reaping (hoes)
        effect(effects, PCMobEffects.REAPING, 0.75F, 1.5F, com.mowmaster.projectcookbook.Registry.PCFermenting.BOZA.get());
        // Rye (kvass): Tool Sense (the right tool comes to hand)
        effect(effects, PCMobEffects.TOOL_SENSE, 0.75F, 1.5F, com.mowmaster.projectcookbook.Registry.PCFermenting.KVASS.get());

        // ---- Fruit: getting around ----
        effect(effects, MobEffects.SPEED, 1.0F, 1.0F, Items.APPLE, PCCooking.APPLE_SLICE.get());
        effect(effects, MobEffects.SPEED, 1.0F, 1.5F, com.mowmaster.projectcookbook.Registry.PCPreserving.DRIED_APPLE.get(), com.mowmaster.projectcookbook.Registry.PCPreserving.CANDIED_APPLE.get());
        effect(effects, PCMobEffects.SURE_FOOTING, 1.0F, 1.0F, Items.SWEET_BERRIES);
        effect(effects, PCMobEffects.SURE_FOOTING, 1.0F, 1.5F, com.mowmaster.projectcookbook.Registry.PCPreserving.DRIED_SWEET_BERRIES.get());
        effect(effects, PCMobEffects.FEATHERFOOT, 1.0F, 1.0F, Items.GLOW_BERRIES);
        effect(effects, PCMobEffects.FEATHERFOOT, 1.0F, 1.5F, com.mowmaster.projectcookbook.Registry.PCPreserving.DRIED_GLOW_BERRIES.get());
        effect(effects, MobEffects.DOLPHINS_GRACE, 1.0F, 1.0F, Items.MELON_SLICE);
        effect(effects, MobEffects.DOLPHINS_GRACE, 1.0F, 1.5F, com.mowmaster.projectcookbook.Registry.PCPreserving.DRIED_MELON.get(), com.mowmaster.projectcookbook.Registry.PCPreserving.CANDIED_MELON_RIND.get(),
                com.mowmaster.projectcookbook.Registry.PCFermenting.PICKLED_MELON_RIND.get());
        effect(effects, PCMobEffects.STEP_ASSIST, 1.0F, 1.0F, Items.CHORUS_FRUIT);
        effect(effects, PCMobEffects.STEP_ASSIST, 1.0F, 1.5F, com.mowmaster.projectcookbook.Registry.PCPreserving.CANDIED_CHORUS_FRUIT.get());
        effect(effects, MobEffects.JUMP_BOOST, 1.0F, 1.0F, com.mowmaster.projectcookbook.Registry.PCBrewing.RED_GRAPES.get());
        effect(effects, MobEffects.SLOW_FALLING, 1.0F, 1.0F, com.mowmaster.projectcookbook.Registry.PCBrewing.WHITE_GRAPES.get());

        // ---- Dishes without a cookbook recipe: what they're made of ----
        effects.add(Items.CAKE.builtInRegistryHolder(), FoodEffect.madeOf(List.of(Items.WHEAT.builtInRegistryHolder(), Items.MILK_BUCKET.builtInRegistryHolder(), Items.EGG.builtInRegistryHolder())), false);
        effects.add(Items.PUMPKIN_PIE.builtInRegistryHolder(), FoodEffect.madeOf(List.of(Items.PUMPKIN.builtInRegistryHolder(), Items.EGG.builtInRegistryHolder(), Items.WHEAT.builtInRegistryHolder())), false);
        effects.add(Items.COOKIE.builtInRegistryHolder(), FoodEffect.madeOf(List.of(Items.WHEAT.builtInRegistryHolder())), false);

        // ---- Poisonous: they turn a dish's effects into their opposites ----
        for (Item poison : new Item[] {Items.SPIDER_EYE, Items.FERMENTED_SPIDER_EYE, Items.POISONOUS_POTATO, Items.PUFFERFISH, Items.ROTTEN_FLESH}) {
            effects.add(poison.builtInRegistryHolder(), FoodEffect.poison(), false);
        }
    }

    private static void effect(Builder<FoodEffect, Item> builder, Holder<MobEffect> effect, float potency, float duration, Item... items) {
        for (Item item : items) builder.add(item.builtInRegistryHolder(), rawIf(item, FoodEffect.of(effect, potency, duration)), false);
    }

    private static void dairy(Builder<FoodEffect, Item> builder, float potency, float duration, Item... items) {
        for (Item item : items) builder.add(item.builtInRegistryHolder(), rawIf(item, FoodEffect.dairy(potency, duration)), false);
    }

    private static FoodEffect rawIf(Item item, FoodEffect effect) {
        return RAW.contains(item) ? effect.asRaw() : effect;
    }

    /** A creature's raw and cooked meats, in pairs (raw at three quarters). */
    private static void creature(Builder<FoodEffect, Item> builder, Holder<MobEffect> effect, Item... rawThenCooked) {
        for (int i = 0; i < rawThenCooked.length; i++) effect(builder, effect, i % 2 == 0 ? 0.75F : 1.0F, 1.0F, rawThenCooked[i]);
    }

    /** A fish's cuts (and its vanilla raw and cooked fish): raw at three quarters, cooked whole, caviar strongest (a pufferfish's head and caviar poison). */
    private static void fish(Builder<FoodEffect, Item> builder, com.mowmaster.projectcookbook.Aquaculture.FishKind kind, Holder<MobEffect> effect,
                             @org.jspecify.annotations.Nullable Item raw, @org.jspecify.annotations.Nullable Item cooked) {
        if (raw != null) effect(builder, effect, 0.75F, 1.0F, raw);
        if (cooked != null) effect(builder, effect, 1.0F, 1.0F, cooked);
        for (var cut : com.mowmaster.projectcookbook.Aquaculture.FishCut.values()) {
            var rawCut = com.mowmaster.projectcookbook.Registry.PCAquaculture.cut(kind, cut);
            // A pufferfish's head and caviar are poisonous (fugu)
            boolean poison = kind == com.mowmaster.projectcookbook.Aquaculture.FishKind.PUFFER
                    && (cut == com.mowmaster.projectcookbook.Aquaculture.FishCut.HEAD || cut == com.mowmaster.projectcookbook.Aquaculture.FishCut.CAVIAR);
            if (rawCut != null && poison) builder.add(rawCut.get().builtInRegistryHolder(), FoodEffect.poison(), false);
            else if (rawCut != null) effect(builder, effect, cut == com.mowmaster.projectcookbook.Aquaculture.FishCut.CAVIAR ? 1.5F : 0.75F, 1.0F, rawCut.get());
            var cookedCut = com.mowmaster.projectcookbook.Registry.PCAquaculture.cooked(kind, cut);
            if (cookedCut != null) effect(builder, effect, 1.0F, 1.0F, cookedCut.get());
        }
    }

    /** Herbs and spices: by the unit, for the whole batch (Food/FoodEffect.seasoning). */
    private static void seasoning(Builder<FoodEffect, Item> builder, Holder<MobEffect> effect, float potency, float duration, Item... items) {
        for (Item item : items) builder.add(item.builtInRegistryHolder(), rawIf(item, FoodEffect.seasoning(effect, potency, duration)), false);
    }

    /** An herb fresh (8 units, a quarter each), dried (4 units, a half each, keeps longer) and crushed (1 unit, stronger). */
    private static void herb(Builder<FoodEffect, Item> builder, com.mowmaster.projectcookbook.Registry.PCHerbs.Herb herb, Holder<MobEffect> effect) {
        seasoning(builder, effect, 0.25F, 1.0F, com.mowmaster.projectcookbook.Registry.PCHerbs.FRESH.get(herb).get());
        seasoning(builder, effect, 0.5F, 1.25F, com.mowmaster.projectcookbook.Registry.PCHerbs.DRIED.get(herb).get());
        seasoning(builder, effect, 1.25F, 1.25F, com.mowmaster.projectcookbook.Registry.PCHerbs.CRUSHED.get(herb).get());
    }

    // What each effect grows into in exquisite and masterwork food, and what it turns into in poisoned food
    private void effectProfiles() {
        var profiles = builder(PCDataMaps.EFFECT_PROFILES);
        // Proteins
        profile(profiles, MobEffects.STRENGTH, PCMobEffects.STEADFAST, MobEffects.WEAKNESS);
        profile(profiles, MobEffects.HEALTH_BOOST, MobEffects.REGENERATION, MobEffects.WITHER);
        profile(profiles, MobEffects.ABSORPTION, MobEffects.HEALTH_BOOST, MobEffects.HUNGER);
        profile(profiles, PCMobEffects.STEADFAST, MobEffects.STRENGTH, MobEffects.WEAKNESS);
        profile(profiles, MobEffects.REGENERATION, MobEffects.ABSORPTION, MobEffects.POISON);
        profile(profiles, PCMobEffects.LIFESTEAL, MobEffects.STRENGTH, MobEffects.WITHER);
        profile(profiles, PCMobEffects.THORNS, MobEffects.RESISTANCE, MobEffects.POISON);
        // Dairy
        profile(profiles, MobEffects.RESISTANCE, PCMobEffects.STONE_SKIN, MobEffects.WEAKNESS);
        profile(profiles, MobEffects.FIRE_RESISTANCE, PCMobEffects.COOLING, MobEffects.WEAKNESS);
        profile(profiles, PCMobEffects.FUNGAL, MobEffects.ABSORPTION, MobEffects.POISON);
        profile(profiles, PCMobEffects.STONE_SKIN, MobEffects.RESISTANCE, MobEffects.WEAKNESS);
        profile(profiles, PCMobEffects.WARMED, MobEffects.FIRE_RESISTANCE, MobEffects.SLOWNESS);
        profile(profiles, PCMobEffects.COOLING, MobEffects.FIRE_RESISTANCE, MobEffects.NAUSEA);
        // Vegetables
        profile(profiles, MobEffects.NIGHT_VISION, MobEffects.INVISIBILITY, MobEffects.BLINDNESS);
        profile(profiles, MobEffects.HASTE, PCMobEffects.GATHERING, MobEffects.MINING_FATIGUE);
        profile(profiles, MobEffects.LUCK, MobEffects.HERO_OF_THE_VILLAGE, MobEffects.UNLUCK);
        profile(profiles, PCMobEffects.INSIGHT, MobEffects.LUCK, MobEffects.NAUSEA);
        profile(profiles, MobEffects.WATER_BREATHING, MobEffects.CONDUIT_POWER, MobEffects.NAUSEA);
        profile(profiles, MobEffects.CONDUIT_POWER, MobEffects.DOLPHINS_GRACE, MobEffects.MINING_FATIGUE);
        profile(profiles, MobEffects.BREATH_OF_THE_NAUTILUS, MobEffects.WATER_BREATHING, MobEffects.NAUSEA);
        profile(profiles, PCMobEffects.GATHERING, MobEffects.HASTE, MobEffects.SLOWNESS);
        profile(profiles, PCMobEffects.REACH, MobEffects.HASTE, MobEffects.MINING_FATIGUE);
        profile(profiles, MobEffects.HERO_OF_THE_VILLAGE, MobEffects.LUCK, MobEffects.UNLUCK);
        profile(profiles, MobEffects.INVISIBILITY, MobEffects.NIGHT_VISION, MobEffects.GLOWING);
        profile(profiles, PCMobEffects.PHOTOSYNTHESIS, MobEffects.REGENERATION, MobEffects.HUNGER);
        profile(profiles, PCMobEffects.GREEN_THUMB, PCMobEffects.PHOTOSYNTHESIS, MobEffects.HUNGER);
        // Grains: all grow into Haste
        profile(profiles, PCMobEffects.QUARRYING, MobEffects.HASTE, MobEffects.MINING_FATIGUE);
        profile(profiles, PCMobEffects.DIGGING, MobEffects.HASTE, MobEffects.MINING_FATIGUE);
        profile(profiles, PCMobEffects.LUMBERING, MobEffects.HASTE, MobEffects.MINING_FATIGUE);
        profile(profiles, PCMobEffects.REAPING, MobEffects.HASTE, MobEffects.MINING_FATIGUE);
        profile(profiles, PCMobEffects.TOOL_SENSE, MobEffects.HASTE, MobEffects.MINING_FATIGUE);
        // Herbs (Regeneration, Health Boost, Absorption, Lifesteal and Fungal are above)
        profile(profiles, PCMobEffects.PURIFYING, MobEffects.REGENERATION, MobEffects.POISON);
        profile(profiles, PCMobEffects.SECOND_WIND, MobEffects.ABSORPTION, MobEffects.WITHER);
        profile(profiles, PCMobEffects.HEARTY, MobEffects.REGENERATION, MobEffects.HUNGER);
        profile(profiles, PCMobEffects.SATIATED, PCMobEffects.HEARTY, MobEffects.HUNGER);
        // Spices
        profile(profiles, PCMobEffects.HARDENED, MobEffects.RESISTANCE, MobEffects.WEAKNESS);
        profile(profiles, PCMobEffects.KEEN, MobEffects.STRENGTH, MobEffects.MINING_FATIGUE);
        profile(profiles, PCMobEffects.FIERY, MobEffects.STRENGTH, MobEffects.WEAKNESS);
        profile(profiles, PCMobEffects.FORCEFUL, PCMobEffects.STEADFAST, MobEffects.WEAKNESS);
        profile(profiles, PCMobEffects.GILDED, PCMobEffects.HARDENED, MobEffects.WEAKNESS);
        // Fruit
        profile(profiles, MobEffects.SPEED, PCMobEffects.SURE_FOOTING, MobEffects.SLOWNESS);
        profile(profiles, PCMobEffects.SURE_FOOTING, MobEffects.SPEED, MobEffects.SLOWNESS);
        profile(profiles, PCMobEffects.FEATHERFOOT, MobEffects.SLOW_FALLING, MobEffects.SLOWNESS);
        profile(profiles, MobEffects.DOLPHINS_GRACE, MobEffects.WATER_BREATHING, MobEffects.SLOWNESS);
        profile(profiles, PCMobEffects.STEP_ASSIST, MobEffects.JUMP_BOOST, MobEffects.SLOWNESS);
        profile(profiles, MobEffects.JUMP_BOOST, PCMobEffects.FEATHERFOOT, MobEffects.SLOWNESS);
        profile(profiles, MobEffects.SLOW_FALLING, MobEffects.JUMP_BOOST, MobEffects.LEVITATION);
    }

    private static void profile(Builder<EffectProfile, MobEffect> builder, Holder<MobEffect> effect, Holder<MobEffect> evolved, Holder<MobEffect> opposite) {
        builder.add(com.mowmaster.projectcookbook.Food.FoodEffects.registered(effect), EffectProfile.of(evolved, opposite), false);
    }

    private static void add(Builder<FoodGroups, Item> builder, Item item, FoodGroups groups) {
        builder.add(item.builtInRegistryHolder(), groups, false);
    }
}
