package com.mowmaster.projectcookbook.Compat.Jei;

import com.mowmaster.projectcookbook.Cookbook.CookbookRecipe;
import net.minecraft.world.item.Item;

/** A cookbook recipe (projectcookbook:cookbook data map) and the dish it makes, for JEI. */
public record CookbookDisplay(Item dish, CookbookRecipe recipe) {}
