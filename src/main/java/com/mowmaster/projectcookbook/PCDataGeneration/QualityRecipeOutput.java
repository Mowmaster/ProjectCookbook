package com.mowmaster.projectcookbook.PCDataGeneration;

import com.mowmaster.projectcookbook.Recipes.QualityShapelessRecipe;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.Registry;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.neoforged.neoforge.common.conditions.ICondition;

import java.util.stream.Stream;

/**
 * Datagen only: a RecipeOutput that saves vanilla shapeless recipes as quality shapeless recipes,
 * so the vanilla ShapelessRecipeBuilder can be used: {@code shapeless(...).save(QualityRecipeOutput.wrap(output), name)}.
 * Both accept methods are implemented (no @Override) because NeoForge adds one with conditions.
 */
public class QualityRecipeOutput implements RecipeOutput {
    private final RecipeOutput delegate;

    private QualityRecipeOutput(RecipeOutput delegate) {
        this.delegate = delegate;
    }

    public static RecipeOutput wrap(RecipeOutput output) {
        return new QualityRecipeOutput(output);
    }

    private static Recipe<?> convert(Recipe<?> recipe) {
        return recipe instanceof ShapelessRecipe shapeless ? new QualityShapelessRecipe(shapeless) : recipe;
    }

    public void accept(ResourceKey<Recipe<?>> key, Recipe<?> recipe, AdvancementHolder advancement) {
        delegate.accept(key, convert(recipe), advancement);
    }

    public void accept(ResourceKey<Recipe<?>> key, Recipe<?> recipe, AdvancementHolder advancement, ICondition... conditions) {
        delegate.accept(key, convert(recipe), advancement, conditions);
    }

    @Override
    public Advancement.Builder advancement() {
        return delegate.advancement();
    }

    @Override
    public <S> HolderGetter<S> lookup(ResourceKey<? extends Registry<? extends S>> registryKey) {
        return delegate.lookup(registryKey);
    }

    @Override
    public <S> Stream<Holder.Reference<S>> listContextElements(ResourceKey<? extends Registry<? extends S>> registryKey) {
        return delegate.listContextElements(registryKey);
    }
}
