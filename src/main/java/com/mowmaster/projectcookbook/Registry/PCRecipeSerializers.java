package com.mowmaster.projectcookbook.Registry;

import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Recipes.KeepHoeShapedRecipe;
import com.mowmaster.projectcookbook.Recipes.QualityCampfireRecipe;
import com.mowmaster.projectcookbook.Recipes.QualityShapelessRecipe;
import com.mowmaster.projectcookbook.Recipes.QualitySmeltingRecipe;
import com.mowmaster.projectcookbook.Recipes.QualitySmokingRecipe;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class PCRecipeSerializers {
    public static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER, PCReferences.MODID);

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<QualityShapelessRecipe>> QUALITY_SHAPELESS = SERIALIZERS.register("quality_shapeless",
            () -> new RecipeSerializer<>(QualityShapelessRecipe.MAP_CODEC, QualityShapelessRecipe.STREAM_CODEC));

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<QualitySmeltingRecipe>> QUALITY_SMELTING = SERIALIZERS.register("quality_smelting",
            () -> new RecipeSerializer<>(AbstractCookingRecipe.cookingMapCodec(QualitySmeltingRecipe::new), AbstractCookingRecipe.cookingStreamCodec(QualitySmeltingRecipe::new)));

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<QualitySmokingRecipe>> QUALITY_SMOKING = SERIALIZERS.register("quality_smoking",
            () -> new RecipeSerializer<>(AbstractCookingRecipe.cookingMapCodec(QualitySmokingRecipe::new), AbstractCookingRecipe.cookingStreamCodec(QualitySmokingRecipe::new)));

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<QualityCampfireRecipe>> QUALITY_CAMPFIRE = SERIALIZERS.register("quality_campfire_cooking",
            () -> new RecipeSerializer<>(AbstractCookingRecipe.cookingMapCodec(QualityCampfireRecipe::new), AbstractCookingRecipe.cookingStreamCodec(QualityCampfireRecipe::new)));

    /** Shaped crafting that gives back the Cookbook hoe used (crop sticks, breeder sticks). */
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<KeepHoeShapedRecipe>> KEEP_HOE_SHAPED = SERIALIZERS.register("keep_hoe_shaped",
            () -> new RecipeSerializer<>(KeepHoeShapedRecipe.MAP_CODEC, KeepHoeShapedRecipe.STREAM_CODEC));

    /** Staves into planks, lids and casks, keeping their wood (Recipes/WoodworkingRecipes). */
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<com.mowmaster.projectcookbook.Recipes.WoodworkingRecipes.StavePlanks>> STAVE_PLANKS = SERIALIZERS.register("stave_planks",
            () -> new RecipeSerializer<>(com.mowmaster.projectcookbook.Recipes.WoodworkingRecipes.StavePlanks.MAP_CODEC, com.mowmaster.projectcookbook.Recipes.WoodworkingRecipes.StavePlanks.STREAM_CODEC));
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<com.mowmaster.projectcookbook.Recipes.WoodworkingRecipes.BarrelLid>> BARREL_LID = SERIALIZERS.register("barrel_lid",
            () -> new RecipeSerializer<>(com.mowmaster.projectcookbook.Recipes.WoodworkingRecipes.BarrelLid.MAP_CODEC, com.mowmaster.projectcookbook.Recipes.WoodworkingRecipes.BarrelLid.STREAM_CODEC));
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<com.mowmaster.projectcookbook.Recipes.WoodworkingRecipes.Cask>> CASK = SERIALIZERS.register("cask",
            () -> new RecipeSerializer<>(com.mowmaster.projectcookbook.Recipes.WoodworkingRecipes.Cask.MAP_CODEC, com.mowmaster.projectcookbook.Recipes.WoodworkingRecipes.Cask.STREAM_CODEC));

    /** A spice jar on its own: emptied (Recipes/EmptyJarRecipe). */
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<com.mowmaster.projectcookbook.Recipes.EmptyJarRecipe>> EMPTY_JAR = SERIALIZERS.register("empty_jar",
            () -> new RecipeSerializer<>(com.mowmaster.projectcookbook.Recipes.EmptyJarRecipe.MAP_CODEC, com.mowmaster.projectcookbook.Recipes.EmptyJarRecipe.STREAM_CODEC));

    /** A cask and a stick: a butter churn of the cask's wood (Recipes/ButterChurnRecipe). */
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<com.mowmaster.projectcookbook.Recipes.ButterChurnRecipe>> BUTTER_CHURN = SERIALIZERS.register("butter_churn",
            () -> new RecipeSerializer<>(com.mowmaster.projectcookbook.Recipes.ButterChurnRecipe.MAP_CODEC, com.mowmaster.projectcookbook.Recipes.ButterChurnRecipe.STREAM_CODEC));

    /** A bottle of a drink and a label: the labelled bottle (Recipes/LabelBottleRecipe). */
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<com.mowmaster.projectcookbook.Recipes.LabelBottleRecipe>> LABEL_BOTTLE = SERIALIZERS.register("label_bottle",
            () -> new RecipeSerializer<>(com.mowmaster.projectcookbook.Recipes.LabelBottleRecipe.MAP_CODEC, com.mowmaster.projectcookbook.Recipes.LabelBottleRecipe.STREAM_CODEC));

    /** A bottle of a drink and a honeycomb: sealed with wax, it stops ageing (Recipes/WaxBottleRecipe). */
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<com.mowmaster.projectcookbook.Recipes.WaxBottleRecipe>> WAX_BOTTLE = SERIALIZERS.register("wax_bottle",
            () -> new RecipeSerializer<>(com.mowmaster.projectcookbook.Recipes.WaxBottleRecipe.MAP_CODEC, com.mowmaster.projectcookbook.Recipes.WaxBottleRecipe.STREAM_CODEC));
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<com.mowmaster.projectcookbook.Recipes.BlueCheeseRecipe>> BLUE_CHEESE = SERIALIZERS.register("blue_cheese",
            () -> new RecipeSerializer<>(com.mowmaster.projectcookbook.Recipes.BlueCheeseRecipe.MAP_CODEC, com.mowmaster.projectcookbook.Recipes.BlueCheeseRecipe.STREAM_CODEC));
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<com.mowmaster.projectcookbook.Recipes.DyeCheeseRecipe>> DYE_CHEESE = SERIALIZERS.register("dye_cheese",
            () -> new RecipeSerializer<>(com.mowmaster.projectcookbook.Recipes.DyeCheeseRecipe.MAP_CODEC, com.mowmaster.projectcookbook.Recipes.DyeCheeseRecipe.STREAM_CODEC));
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<com.mowmaster.projectcookbook.Recipes.WaxCheeseRecipe>> WAX_CHEESE = SERIALIZERS.register("wax_cheese",
            () -> new RecipeSerializer<>(com.mowmaster.projectcookbook.Recipes.WaxCheeseRecipe.MAP_CODEC, com.mowmaster.projectcookbook.Recipes.WaxCheeseRecipe.STREAM_CODEC));

    /** A rocks or highball glass and a snowball: iced (Recipes/IceGlassRecipe). */
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<com.mowmaster.projectcookbook.Recipes.IceGlassRecipe>> ICE_GLASS = SERIALIZERS.register("ice_glass",
            () -> new RecipeSerializer<>(com.mowmaster.projectcookbook.Recipes.IceGlassRecipe.MAP_CODEC, com.mowmaster.projectcookbook.Recipes.IceGlassRecipe.STREAM_CODEC));

    public static void register(IEventBus eventBus) {
        SERIALIZERS.register(eventBus);
    }
}
