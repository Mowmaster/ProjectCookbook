package com.mowmaster.projectcookbook.Compat.Jei;

import com.mowmaster.projectcookbook.Cookbook.CookbookRecipe;
import com.mowmaster.projectcookbook.PCReferences;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;
import mezz.jei.api.recipe.types.IRecipeType;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

import java.util.ArrayList;
import java.util.List;

/**
 * A cookbook recipe at one station: its ingredients (as many as each step takes) in a grid, the dish and its servings,
 * and how long it cooks and in what liquid. Optional ingredients say so when hovered.
 */
public class CookbookCategory extends AbstractRecipeCategory<CookbookDisplay> {
    private static final int COLUMNS = 4;
    private static final int ROWS = 3;
    private static final int WIDTH = 150;
    private static final int HEIGHT = 84;

    public CookbookCategory(IGuiHelper gui, IRecipeType<CookbookDisplay> type, CookbookRecipe.Station station, ItemLike icon) {
        super(type, Component.translatable("jei." + PCReferences.MODID + ".cookbook", station.displayName()), gui.createDrawableItemLike(icon), WIDTH, HEIGHT);
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, CookbookDisplay display, IFocusGroup focuses) {
        List<CookbookRecipe.Step> steps = display.recipe().steps();
        for (int i = 0; i < steps.size() && i < COLUMNS * ROWS; i++) {
            CookbookRecipe.Step step = steps.get(i);
            List<ItemStack> stacks = new ArrayList<>();
            for (Holder<Item> item : step.ingredient().items().toList()) stacks.add(new ItemStack(item, Math.min(64, step.count())));
            var slot = builder.addInputSlot(1 + (i % COLUMNS) * 18, 1 + (i / COLUMNS) * 18).setStandardSlotBackground().addItemStacks(stacks);
            if (!step.key()) slot.addRichTooltipCallback((view, tooltip) -> tooltip.add(Component.translatable("jei." + PCReferences.MODID + ".optional")));
        }
        builder.addOutputSlot(124, 19).setOutputSlotBackground().add(new ItemStack(display.dish(), display.recipe().servings()));
        builder.setShapeless();
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, CookbookDisplay display, IFocusGroup focuses) {
        builder.addRecipeArrow().setPosition(96, 19);
        CookbookRecipe recipe = display.recipe();
        List<FormattedText> lines = new ArrayList<>();
        CookbookRecipe.Station station = recipe.station();
        boolean cooked = station == CookbookRecipe.Station.SKILLET || station == CookbookRecipe.Station.OVEN || recipe.inPot();
        if (cooked) lines.add(Component.translatable("jei." + PCReferences.MODID + ".time", PCJeiPlugin.time(recipe.seconds())));
        recipe.liquid().ifPresent(liquid -> lines.add(Component.translatable("jei." + PCReferences.MODID + ".liquid", liquid.name(), liquid.units())));
        if (!lines.isEmpty()) builder.addText(lines, WIDTH, HEIGHT - 58).setPosition(0, 58).setColor(0xFF404040);
    }
}
