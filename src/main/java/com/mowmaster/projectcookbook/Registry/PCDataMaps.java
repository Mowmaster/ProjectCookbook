package com.mowmaster.projectcookbook.Registry;

import com.mowmaster.projectcookbook.Butchery.CarcassData;
import com.mowmaster.projectcookbook.Butchery.CuringRecipe;
import com.mowmaster.projectcookbook.Farming.CropNeeds;
import com.mowmaster.projectcookbook.Farming.Compostable;
import com.mowmaster.projectcookbook.Husbandry.FatteningFeed;
import net.minecraft.world.level.block.Block;
import com.mowmaster.projectcookbook.Husbandry.LivestockData;
import com.mowmaster.projectcookbook.Cooking.ChoppingRecipe;
import net.minecraft.world.entity.EntityType;
import com.mowmaster.projectcookbook.Cooking.FryingRecipe;
import com.mowmaster.projectcookbook.Cooking.PotLiquidSource;
import com.mowmaster.projectcookbook.Cooking.StoveFuel;
import com.mowmaster.projectcookbook.Food.ServingTemperature;
import com.mowmaster.projectcookbook.Nutrition.FoodGroups;
import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Plating.DishData;
import com.mowmaster.projectcookbook.Plating.Garnish;
import com.mowmaster.projectcookbook.Quality.QualityTool;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.datamaps.DataMapType;
import net.neoforged.neoforge.registries.datamaps.RegisterDataMapTypesEvent;

/** Item data maps, so packs and other mods can add their foods and tools. Synced so tooltips work on clients. */
public class PCDataMaps {
    /** What an ingredient or food brings to what it's eaten in (Food/FoodEffects). */
    public static final DataMapType<Item, com.mowmaster.projectcookbook.Food.FoodEffect> FOOD_EFFECTS = DataMapType
            .builder(Identifier.fromNamespaceAndPath(PCReferences.MODID, "food_effects"), Registries.ITEM, com.mowmaster.projectcookbook.Food.FoodEffect.CODEC)
            .synced(com.mowmaster.projectcookbook.Food.FoodEffect.CODEC, false)
            .build();

    /** On a mob effect: what it evolves into in fine food, and its opposite in poisoned food (Food/FoodEffects). */
    public static final DataMapType<net.minecraft.world.effect.MobEffect, com.mowmaster.projectcookbook.Food.EffectProfile> EFFECT_PROFILES = DataMapType
            .builder(Identifier.fromNamespaceAndPath(PCReferences.MODID, "effect_profiles"), Registries.MOB_EFFECT, com.mowmaster.projectcookbook.Food.EffectProfile.CODEC)
            .synced(com.mowmaster.projectcookbook.Food.EffectProfile.CODEC, false)
            .build();

    /** What a finished pot of a dish looks like: a soup's colour, not the bowl or bottle it's served in (Cooking/LiquidLook). */
    public static final DataMapType<Item, com.mowmaster.projectcookbook.Cooking.LiquidLook> DISH_LOOKS = DataMapType
            .builder(Identifier.fromNamespaceAndPath(PCReferences.MODID, "dish_looks"), Registries.ITEM, com.mowmaster.projectcookbook.Cooking.LiquidLook.CODEC)
            .synced(com.mowmaster.projectcookbook.Cooking.LiquidLook.CODEC, false)
            .build();

    public static final DataMapType<Item, FoodGroups> FOOD_GROUPS = DataMapType
            .builder(Identifier.fromNamespaceAndPath(PCReferences.MODID, "food_groups"), Registries.ITEM, FoodGroups.CODEC)
            .synced(FoodGroups.CODEC, false)
            .build();

    public static final DataMapType<Item, QualityTool> QUALITY_TOOLS = DataMapType
            .builder(Identifier.fromNamespaceAndPath(PCReferences.MODID, "quality_tools"), Registries.ITEM, QualityTool.CODEC)
            .synced(QualityTool.CODEC, false)
            .build();

    /** Items served in portions from a serving dish. */
    public static final DataMapType<Item, DishData> DISHES = DataMapType
            .builder(Identifier.fromNamespaceAndPath(PCReferences.MODID, "dishes"), Registries.ITEM, DishData.CODEC)
            .synced(DishData.CODEC, false)
            .build();

    /** Items that garnish a plated meal, and the presentation they add. */
    public static final DataMapType<Item, Garnish> GARNISHES = DataMapType
            .builder(Identifier.fromNamespaceAndPath(PCReferences.MODID, "garnishes"), Registries.ITEM, Garnish.CODEC)
            .synced(Garnish.CODEC, false)
            .build();

    /** Foods that are better warm or chilled, and for how long. */
    public static final DataMapType<Item, ServingTemperature> SERVING_TEMPERATURES = DataMapType
            .builder(Identifier.fromNamespaceAndPath(PCReferences.MODID, "serving_temperatures"), Registries.ITEM, ServingTemperature.CODEC)
            .synced(ServingTemperature.CODEC, false)
            .build();

    /** Pan cooking, keyed by the raw item. */
    public static final DataMapType<Item, FryingRecipe> FRYING = DataMapType
            .builder(Identifier.fromNamespaceAndPath(PCReferences.MODID, "frying"), Registries.ITEM, FryingRecipe.CODEC)
            .synced(FryingRecipe.CODEC, false)
            .build();

    /** Oven baking, keyed by the raw item (same shape as frying: result and seconds at Medium heat). */
    public static final DataMapType<Item, FryingRecipe> BAKING = DataMapType
            .builder(Identifier.fromNamespaceAndPath(PCReferences.MODID, "baking"), Registries.ITEM, FryingRecipe.CODEC)
            .synced(FryingRecipe.CODEC, false)
            .build();

    /** Cutting board recipes, keyed by the item chopped. */
    public static final DataMapType<Item, ChoppingRecipe> CHOPPING = DataMapType
            .builder(Identifier.fromNamespaceAndPath(PCReferences.MODID, "chopping"), Registries.ITEM, ChoppingRecipe.CODEC)
            .synced(ChoppingRecipe.CODEC, false)
            .build();

    /** Items that pour a liquid into a cooking pot. */
    public static final DataMapType<Item, PotLiquidSource> POT_LIQUIDS = DataMapType
            .builder(Identifier.fromNamespaceAndPath(PCReferences.MODID, "pot_liquids"), Registries.ITEM, PotLiquidSource.CODEC)
            .synced(PotLiquidSource.CODEC, false)
            .build();

    /** Keyed by entity type: animals that leave a carcass when killed with a butcher's knife, and what it gives. */
    public static final DataMapType<EntityType<?>, CarcassData> CARCASSES = DataMapType
            .builder(Identifier.fromNamespaceAndPath(PCReferences.MODID, "carcasses"), Registries.ENTITY_TYPE, CarcassData.CODEC)
            .build();

    /** Keyed by entity type: what the young animal's carcass gives instead (calves: veal, lambs: lamb; rennet). */
    public static final DataMapType<EntityType<?>, CarcassData> BABY_CARCASSES = DataMapType
            .builder(Identifier.fromNamespaceAndPath(PCReferences.MODID, "baby_carcasses"), Registries.ENTITY_TYPE, CarcassData.CODEC)
            .build();

    /** Keyed by item: what it becomes pickled in vinegar and/or fermented in brine in a jar (Fermenting/Pickling). */
    public static final DataMapType<Item, com.mowmaster.projectcookbook.Fermenting.Pickling> PICKLING = DataMapType
            .builder(Identifier.fromNamespaceAndPath(PCReferences.MODID, "pickling"), Registries.ITEM, com.mowmaster.projectcookbook.Fermenting.Pickling.CODEC)
            .build();

    /** Keyed by item: bait for our fishing rods (Aquaculture/Fishing/Bait). Synced, for tooltips. */
    public static final DataMapType<Item, com.mowmaster.projectcookbook.Aquaculture.Fishing.Bait> BAIT = DataMapType
            .builder(Identifier.fromNamespaceAndPath(PCReferences.MODID, "bait"), Registries.ITEM, com.mowmaster.projectcookbook.Aquaculture.Fishing.Bait.CODEC)
            .synced(com.mowmaster.projectcookbook.Aquaculture.Fishing.Bait.CODEC, false)
            .build();

    /** Keyed by entity type: farm animals whose care is tracked (Husbandry), and their crowding limits. */
    public static final DataMapType<EntityType<?>, LivestockData> LIVESTOCK = DataMapType
            .builder(Identifier.fromNamespaceAndPath(PCReferences.MODID, "livestock"), Registries.ENTITY_TYPE, LivestockData.CODEC)
            .synced(LivestockData.CODEC, false)
            .build();

    /** Feeds that fatten animals up for more cuts of meat, and which animals they're for. */
    public static final DataMapType<Item, FatteningFeed> FATTENING_FEEDS = DataMapType
            .builder(Identifier.fromNamespaceAndPath(PCReferences.MODID, "fattening_feeds"), Registries.ITEM, FatteningFeed.CODEC)
            .synced(FatteningFeed.CODEC, false)
            .build();

    /** Keyed by crop block: the nutrients a harvest takes from the soil (and which matter to its quality). */
    public static final DataMapType<Block, CropNeeds> CROP_NUTRIENTS = DataMapType
            .builder(Identifier.fromNamespaceAndPath(PCReferences.MODID, "crop_nutrients"), Registries.BLOCK, CropNeeds.CODEC)
            .build();

    /** Items a compost bin takes, and what a layer of each gives. */
    public static final DataMapType<Item, Compostable> COMPOSTABLES = DataMapType
            .builder(Identifier.fromNamespaceAndPath(PCReferences.MODID, "compostables"), Registries.ITEM, Compostable.CODEC)
            .synced(Compostable.CODEC, false)
            .build();

    /** Keyed by item: ingredients kept in kitchen containers, their colour, label letter and kind (Pantry/PantryIngredient). */
    public static final DataMapType<Item, com.mowmaster.projectcookbook.Pantry.PantryIngredient> PANTRY = DataMapType
            .builder(Identifier.fromNamespaceAndPath(PCReferences.MODID, "pantry"), Registries.ITEM, com.mowmaster.projectcookbook.Pantry.PantryIngredient.CODEC)
            .synced(com.mowmaster.projectcookbook.Pantry.PantryIngredient.CODEC, false)
            .build();

    /** Keyed by block: wild plants a knife cuts food from, and how long they take to regrow (Foraging/Forage). */
    public static final DataMapType<Block, com.mowmaster.projectcookbook.Foraging.Forage> FORAGE = DataMapType
            .builder(Identifier.fromNamespaceAndPath(PCReferences.MODID, "forage"), Registries.BLOCK, com.mowmaster.projectcookbook.Foraging.Forage.CODEC)
            .synced(com.mowmaster.projectcookbook.Foraging.Forage.CODEC, false)
            .build();

    /** Keyed by item: meat and cheese that can be smoked, how long it takes, and what meat cooks into (Smoking/SmokedFood). */
    public static final DataMapType<Item, com.mowmaster.projectcookbook.Smoking.SmokingRecipe> SMOKING = DataMapType
            .builder(Identifier.fromNamespaceAndPath(PCReferences.MODID, "smoking"), Registries.ITEM, com.mowmaster.projectcookbook.Smoking.SmokingRecipe.CODEC)
            .synced(com.mowmaster.projectcookbook.Smoking.SmokingRecipe.CODEC, false)
            .build();

    /** Curing rack recipes, keyed by the raw item. */
    public static final DataMapType<Item, CuringRecipe> CURING = DataMapType
            .builder(Identifier.fromNamespaceAndPath(PCReferences.MODID, "curing"), Registries.ITEM, CuringRecipe.CODEC)
            .synced(CuringRecipe.CODEC, false)
            .build();

    /** The cookbook's recipes, keyed by the dish each makes. */
    public static final DataMapType<Item, com.mowmaster.projectcookbook.Cookbook.CookbookRecipe> COOKBOOK = DataMapType
            .builder(Identifier.fromNamespaceAndPath(PCReferences.MODID, "cookbook"), Registries.ITEM, com.mowmaster.projectcookbook.Cookbook.CookbookRecipe.CODEC)
            .synced(com.mowmaster.projectcookbook.Cookbook.CookbookRecipe.CODEC, false)
            .build();

    /** How many units of room an ingredient takes in a pan or pot (Cookbook/IngredientUnits). */
    public static final DataMapType<Item, com.mowmaster.projectcookbook.Cookbook.IngredientUnits> INGREDIENT_UNITS = DataMapType
            .builder(Identifier.fromNamespaceAndPath(PCReferences.MODID, "ingredient_units"), Registries.ITEM, com.mowmaster.projectcookbook.Cookbook.IngredientUnits.CODEC)
            .synced(com.mowmaster.projectcookbook.Cookbook.IngredientUnits.CODEC, false)
            .build();

    /** How much faster or slower an ingredient makes cooking (Cooking/CookTime). */
    public static final DataMapType<Item, com.mowmaster.projectcookbook.Cooking.CookTime> COOK_TIME = DataMapType
            .builder(Identifier.fromNamespaceAndPath(PCReferences.MODID, "cook_time"), Registries.ITEM, com.mowmaster.projectcookbook.Cooking.CookTime.CODEC)
            .synced(com.mowmaster.projectcookbook.Cooking.CookTime.CODEC, false)
            .build();

    /** Cuts that cook by degrees (rare, medium, well done), and which they're best at. */
    public static final DataMapType<Item, com.mowmaster.projectcookbook.Cooking.CookPreference> COOK_PREFERENCE = DataMapType
            .builder(Identifier.fromNamespaceAndPath(PCReferences.MODID, "cook_preference"), Registries.ITEM, com.mowmaster.projectcookbook.Cooking.CookPreference.CODEC)
            .synced(com.mowmaster.projectcookbook.Cooking.CookPreference.CODEC, false)
            .build();

    /** What cures in the air on a hook, out of the smoke (Smoking/HangCuring). */
    public static final DataMapType<Item, com.mowmaster.projectcookbook.Smoking.HangCuring> HANG_CURING = DataMapType
            .builder(Identifier.fromNamespaceAndPath(PCReferences.MODID, "hang_curing"), Registries.ITEM, com.mowmaster.projectcookbook.Smoking.HangCuring.CODEC)
            .synced(com.mowmaster.projectcookbook.Smoking.HangCuring.CODEC, false)
            .build();

    /** What a quern grinds things into, and how many units at each quality. */
    public static final DataMapType<Item, com.mowmaster.projectcookbook.Milling.MillingRecipe> MILLING = DataMapType
            .builder(Identifier.fromNamespaceAndPath(PCReferences.MODID, "milling"), Registries.ITEM, com.mowmaster.projectcookbook.Milling.MillingRecipe.CODEC)
            .synced(com.mowmaster.projectcookbook.Milling.MillingRecipe.CODEC, false)
            .build();

    /** How long each fuel keeps a stove lit. */
    public static final DataMapType<Item, StoveFuel> STOVE_FUELS = DataMapType
            .builder(Identifier.fromNamespaceAndPath(PCReferences.MODID, "stove_fuels"), Registries.ITEM, StoveFuel.CODEC)
            .synced(StoveFuel.CODEC, false)
            .build();

    /** Brew bases (honey...): the brew, volume and sugar each adds to a fermenting jar (Brewing/BrewSugar). */
    public static final DataMapType<Item, com.mowmaster.projectcookbook.Brewing.BrewSugar> BREW_SUGARS = DataMapType
            .builder(Identifier.fromNamespaceAndPath(PCReferences.MODID, "brew_sugars"), Registries.ITEM, com.mowmaster.projectcookbook.Brewing.BrewSugar.CODEC)
            .synced(com.mowmaster.projectcookbook.Brewing.BrewSugar.CODEC, false)
            .build();

    /** Fruit for flavouring a brew after primary fermentation (Brewing/BrewFruit). */
    public static final DataMapType<Item, com.mowmaster.projectcookbook.Brewing.BrewFruit> BREW_FRUITS = DataMapType
            .builder(Identifier.fromNamespaceAndPath(PCReferences.MODID, "brew_fruits"), Registries.ITEM, com.mowmaster.projectcookbook.Brewing.BrewFruit.CODEC)
            .synced(com.mowmaster.projectcookbook.Brewing.BrewFruit.CODEC, false)
            .build();

    /** Fruit for the crushing tub: what it crushes into (Brewing/BrewCrush). */
    public static final DataMapType<Item, com.mowmaster.projectcookbook.Brewing.BrewCrush> CRUSHING = DataMapType
            .builder(Identifier.fromNamespaceAndPath(PCReferences.MODID, "crushing"), Registries.ITEM, com.mowmaster.projectcookbook.Brewing.BrewCrush.CODEC)
            .synced(com.mowmaster.projectcookbook.Brewing.BrewCrush.CODEC, false)
            .build();

    /** Crushed fruit for the fruit press: the brew its juice makes, and the juice's volume and sugar (Brewing/BrewSugar). */
    public static final DataMapType<Item, com.mowmaster.projectcookbook.Brewing.BrewSugar> PRESSING = DataMapType
            .builder(Identifier.fromNamespaceAndPath(PCReferences.MODID, "pressing"), Registries.ITEM, com.mowmaster.projectcookbook.Brewing.BrewSugar.CODEC)
            .synced(com.mowmaster.projectcookbook.Brewing.BrewSugar.CODEC, false)
            .build();

    /** Spices boiled with a beer's wort: the flavour and effect each gives (Brewing/BrewSpice). */
    public static final DataMapType<Item, com.mowmaster.projectcookbook.Brewing.BrewSpice> BREW_SPICES = DataMapType
            .builder(Identifier.fromNamespaceAndPath(PCReferences.MODID, "brew_spices"), Registries.ITEM, com.mowmaster.projectcookbook.Brewing.BrewSpice.CODEC)
            .synced(com.mowmaster.projectcookbook.Brewing.BrewSpice.CODEC, false)
            .build();

    public static void register(IEventBus eventBus) {
        eventBus.addListener(PCDataMaps::registerDataMaps);
    }

    private static void registerDataMaps(RegisterDataMapTypesEvent event) {
        event.register(FOOD_GROUPS);
        event.register(DISH_LOOKS);
        event.register(FOOD_EFFECTS);
        event.register(EFFECT_PROFILES);
        event.register(BREW_SUGARS);
        event.register(CRUSHING);
        event.register(PRESSING);
        event.register(BREW_FRUITS);
        event.register(BREW_SPICES);
        event.register(QUALITY_TOOLS);
        event.register(DISHES);
        event.register(GARNISHES);
        event.register(SERVING_TEMPERATURES);
        event.register(FRYING);
        event.register(SMOKING);
        event.register(FORAGE);
        event.register(PANTRY);
        event.register(BAKING);
        event.register(CHOPPING);
        event.register(STOVE_FUELS);
        event.register(POT_LIQUIDS);
        event.register(CARCASSES);
        event.register(BABY_CARCASSES);
        event.register(PICKLING);
        event.register(BAIT);
        event.register(CURING);
        event.register(MILLING);
        event.register(HANG_CURING);
        event.register(COOK_PREFERENCE);
        event.register(COOKBOOK);
        event.register(INGREDIENT_UNITS);
        event.register(COOK_TIME);
        event.register(LIVESTOCK);
        event.register(CROP_NUTRIENTS);
        event.register(COMPOSTABLES);
        event.register(FATTENING_FEEDS);
    }
}
