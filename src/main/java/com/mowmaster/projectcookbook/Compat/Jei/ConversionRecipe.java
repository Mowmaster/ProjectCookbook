package com.mowmaster.projectcookbook.Compat.Jei;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.List;

/** One thing made into another at a station (frying, baking, chopping, milling, curing, smoking, hang curing), for JEI. */
public record ConversionRecipe(Ingredient input, ItemStack output, List<Component> info) {}
