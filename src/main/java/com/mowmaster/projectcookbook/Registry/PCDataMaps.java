package com.mowmaster.projectcookbook.Registry;

import com.mowmaster.projectcookbook.Nutrition.FoodGroups;
import com.mowmaster.projectcookbook.PCReferences;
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

    public static void register(IEventBus eventBus) {
        eventBus.addListener(PCDataMaps::registerDataMaps);
    }

    private static void registerDataMaps(RegisterDataMapTypesEvent event) {
        event.register(FOOD_GROUPS);
        event.register(QUALITY_TOOLS);
    }
}
