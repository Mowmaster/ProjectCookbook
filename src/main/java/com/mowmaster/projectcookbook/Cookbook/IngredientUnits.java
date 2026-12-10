package com.mowmaster.projectcookbook.Cookbook;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.mowmaster.projectcookbook.Pantry.PantryIngredient;
import com.mowmaster.projectcookbook.Registry.PCDataMaps;
import net.minecraft.world.item.ItemStack;

/**
 * Data map value (projectcookbook:ingredient_units), keyed by an item: how many units of room one takes in cookware.
 * A pan or pot slot holds SLOT units (a stock pot's, four times that). Without an entry: a pantry ingredient (spices,
 * flour, sugar: PantryIngredient) is 1 unit, so a slot holds 64 of it; anything else is a whole ingredient (a steak, a
 * carrot) and fills a slot by itself. Prepared ingredients get an entry in between (cut carrots, say 16: four to a slot).
 */
public record IngredientUnits(int units) {
    public static final int SLOT = 64;

    public static final Codec<IngredientUnits> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.intRange(1, SLOT).fieldOf("units").forGetter(IngredientUnits::units)
    ).apply(instance, IngredientUnits::new));

    /** Units of room one of this takes. */
    public static int of(ItemStack stack) {
        if (stack.isEmpty()) return 0;
        IngredientUnits entry = stack.typeHolder().getData(PCDataMaps.INGREDIENT_UNITS);
        if (entry != null) return entry.units();
        return PantryIngredient.of(stack) != null ? 1 : SLOT;
    }
}
