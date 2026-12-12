package com.mowmaster.projectcookbook.Farming;

import com.mowmaster.projectcookbook.PCReferences;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.Compostable;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProvider;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.ModifyDefaultComponentsEvent;

import java.util.List;
import java.util.function.Supplier;

/**
 * Our plants in vanilla's composter (its minecraft:compostable component, as vanilla's own seeds and crops have): seeds as
 * likely to add a layer as wheat seeds (low), crops as wheat or a carrot (medium), dried and cut things in between (low to
 * medium). Our compost bin has its own list (projectcookbook:compostables).
 */
@EventBusSubscriber(modid = PCReferences.MODID)
public final class PlantComposting {
    private PlantComposting() {}

    @SubscribeEvent
    public static void onModifyComponents(ModifyDefaultComponentsEvent event) {
        compostable(event, PlantItems.seeds(), ContextIntProviders.COMPOSTABLE_LOW);
        compostable(event, PlantItems.crops(), ContextIntProviders.COMPOSTABLE_MEDIUM);
        compostable(event, PlantItems.driedHerbs(), ContextIntProviders.COMPOSTABLE_LOW_MEDIUM);
        compostable(event, PlantItems.spices(), ContextIntProviders.COMPOSTABLE_LOW_MEDIUM);
        compostable(event, PlantItems.driedAndCut(), ContextIntProviders.COMPOSTABLE_LOW_MEDIUM);
    }

    private static void compostable(ModifyDefaultComponentsEvent event, List<Supplier<? extends Item>> items, ResourceKey<ContextIntProvider> chance) {
        for (Supplier<? extends Item> item : items) {
            event.modify(item.get(), (builder, lookup, it) -> builder.set(DataComponents.COMPOSTABLE, new Compostable(chance)));
        }
    }
}
