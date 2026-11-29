package com.mowmaster.projectcookbook.Registry;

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

    public static void register(IEventBus eventBus) {
        eventBus.addListener(PCDataMaps::registerDataMaps);
    }

    private static void registerDataMaps(RegisterDataMapTypesEvent event) {
        event.register(FOOD_GROUPS);
        event.register(QUALITY_TOOLS);
        event.register(DISHES);
        event.register(GARNISHES);
        event.register(SERVING_TEMPERATURES);
    }
}
