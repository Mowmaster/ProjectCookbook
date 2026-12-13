package com.mowmaster.projectcookbook.Compat.Jei;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;
import mezz.jei.api.recipe.types.IRecipeType;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.world.level.ItemLike;

import java.util.ArrayList;
import java.util.List;

/** One input, an arrow, one output, and a few lines about it underneath (how long, how many chops...). */
public class ConversionCategory extends AbstractRecipeCategory<ConversionRecipe> {
    private static final int WIDTH = 120;
    private static final int HEIGHT = 52;

    public ConversionCategory(IGuiHelper gui, IRecipeType<ConversionRecipe> type, Component title, ItemLike icon) {
        super(type, title, gui.createDrawableItemLike(icon), WIDTH, HEIGHT);
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, ConversionRecipe recipe, IFocusGroup focuses) {
        builder.addInputSlot(20, 6).setStandardSlotBackground().add(recipe.input());
        builder.addOutputSlot(82, 6).setOutputSlotBackground().add(recipe.output());
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, ConversionRecipe recipe, IFocusGroup focuses) {
        builder.addRecipeArrow().setPosition(46, 6);
        if (!recipe.info().isEmpty()) {
            List<FormattedText> lines = new ArrayList<>(recipe.info());
            builder.addText(lines, WIDTH, HEIGHT - 28).setPosition(0, 28).setColor(0xFF404040);
        }
    }
}
