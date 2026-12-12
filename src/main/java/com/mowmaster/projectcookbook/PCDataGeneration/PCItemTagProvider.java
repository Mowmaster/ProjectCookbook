package com.mowmaster.projectcookbook.PCDataGeneration;

import com.mowmaster.projectcookbook.Farming.PlantItems;
import com.mowmaster.projectcookbook.PCReferences;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentInitializers;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.data.ItemTagsProvider;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

/**
 * Our items in the common tags: every food in c:foods, what's harvested in c:crops, what's planted in c:seeds. (26.x tag
 * appenders take registry keys.)
 */
public class PCItemTagProvider extends ItemTagsProvider {
    public PCItemTagProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> lookupProvider) {
        super(output, lookupProvider, PCReferences.MODID);
    }

    @Override
    protected void addTags(HolderLookup.Provider provider) {
        // Every food of ours (anything with food values). Item components aren't bound during datagen, and running every
        // initializer trips NeoForge's component checks on some vanilla items, so run only ours, each on its own.
        var foods = tag(Tags.Items.FOODS);
        for (DataComponentInitializers.InitializerEntry<?> entry : BuiltInRegistries.DATA_COMPONENT_INITIALIZERS.initializers) {
            ResourceKey<?> key = entry.key();
            if (!key.isFor(Registries.ITEM) || !key.identifier().getNamespace().equals(PCReferences.MODID)) continue;
            DataComponentMap.Builder builder = DataComponentMap.builder();
            try {
                entry.run(builder, provider);
            } catch (RuntimeException e) {
                continue;
            }
            if (builder.build().has(DataComponents.FOOD)) foods.add(ResourceKey.create(Registries.ITEM, key.identifier()));
        }
        add(Tags.Items.CROPS, PlantItems.crops());
        add(Tags.Items.SEEDS, PlantItems.seeds());
    }

    private void add(TagKey<Item> tag, List<Supplier<? extends Item>> items) {
        var appender = tag(tag);
        for (Supplier<? extends Item> item : items) appender.add(key(item.get()));
    }

    private static ResourceKey<Item> key(Item item) {
        return BuiltInRegistries.ITEM.getResourceKey(item).orElseThrow();
    }
}
