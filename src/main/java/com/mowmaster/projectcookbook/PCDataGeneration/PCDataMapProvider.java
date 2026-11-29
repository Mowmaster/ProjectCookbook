package com.mowmaster.projectcookbook.PCDataGeneration;

import com.mowmaster.projectcookbook.Items.FirstDraftItemRegistry;
import com.mowmaster.projectcookbook.Nutrition.FoodGroup;
import com.mowmaster.projectcookbook.Nutrition.FoodGroups;
import com.mowmaster.projectcookbook.Quality.QualityTier;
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
    }

    private void qualityTools() {
        var tools = builder(PCDataMaps.QUALITY_TOOLS);
        // Each use adds one grade (star) over the ingredients, up to the tool's cap. Better tools raise the cap.
        // Primitive tools: no better than Poor 3 stars.
        tools.add(FirstDraftItemRegistry.FIRSTDRAFT_MORTAR_AND_PESTLE, new QualityTool(QualityTier.POOR.lastLevel(), 1), false);
        tools.add(FirstDraftItemRegistry.FIRSTDRAFT_TOOL_YEAST_PRIMITIVE, new QualityTool(QualityTier.POOR.lastLevel(), 1), false);
        // Stone: up to Common 3 stars.
        tools.add(FirstDraftItemRegistry.STONE_MORTAR_AND_PESTLE, new QualityTool(QualityTier.COMMON.lastLevel(), 1), false);
    }

    private void foodGroups() {
        var groups = builder(PCDataMaps.FOOD_GROUPS);

        // Project Cookbook
        groups.add(FirstDraftItemRegistry.FIRSTDRAFT_FLOUR_WHEAT_WHOLE, FoodGroups.of(GRAIN), false);
        groups.add(FirstDraftItemRegistry.FIRSTDRAFT_YEAST_PRIMITIVE, FoodGroups.of(GRAIN), false);
        groups.add(FirstDraftItemRegistry.FIRSTDRAFT_DOUGH_SOURDOUGH_PRIMITIVE, FoodGroups.of(GRAIN), false);
        groups.add(FirstDraftItemRegistry.FIRSTDRAFT_BREAD_SOURDOUGH, FoodGroups.of(GRAIN), false);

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

    private static void add(Builder<FoodGroups, Item> builder, Item item, FoodGroups groups) {
        builder.add(item.builtInRegistryHolder(), groups, false);
    }
}
