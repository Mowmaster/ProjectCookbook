package com.mowmaster.projectcookbook.Recipes;

import com.mojang.serialization.MapCodec;
import com.mowmaster.projectcookbook.Quality.QualityHelper;
import com.mowmaster.projectcookbook.Registry.PCRecipeSerializers;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.RecipeBookCategory;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * A shapeless recipe whose result gets a quality from its inputs (see QualityHelper.computeCraftedLevel).
 * Wraps a vanilla ShapelessRecipe, so its JSON is the same as "minecraft:crafting_shapeless" apart from the type.
 */
public class QualityShapelessRecipe implements CraftingRecipe {
    public static final MapCodec<QualityShapelessRecipe> MAP_CODEC = ShapelessRecipe.MAP_CODEC.xmap(QualityShapelessRecipe::new, QualityShapelessRecipe::inner);
    public static final StreamCodec<RegistryFriendlyByteBuf, QualityShapelessRecipe> STREAM_CODEC = ShapelessRecipe.STREAM_CODEC.map(QualityShapelessRecipe::new, QualityShapelessRecipe::inner);

    private final ShapelessRecipe inner;

    public QualityShapelessRecipe(ShapelessRecipe inner) {
        this.inner = inner;
    }

    public ShapelessRecipe inner() {
        return inner;
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return inner.matches(input, level);
    }

    @Override
    public ItemStack assemble(CraftingInput input) {
        ItemStack result = inner.assemble(input);
        return QualityHelper.withLevel(result, QualityHelper.computeCraftedLevel(input.items()));
    }

    @Override
    public RecipeSerializer<? extends CraftingRecipe> getSerializer() {
        return PCRecipeSerializers.QUALITY_SHAPELESS.get();
    }

    @Override
    public CraftingBookCategory category() {
        return inner.category();
    }

    @Override
    public boolean showNotification() {
        return inner.showNotification();
    }

    @Override
    public String group() {
        return inner.group();
    }

    @Override
    public PlacementInfo placementInfo() {
        return inner.placementInfo();
    }

    @Override
    public RecipeBookCategory recipeBookCategory() {
        return inner.recipeBookCategory();
    }

    @Override
    public List<RecipeDisplay> display() {
        return inner.display();
    }
}
