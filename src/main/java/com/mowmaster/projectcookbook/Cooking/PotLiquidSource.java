package com.mowmaster.projectcookbook.Cooking;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStackTemplate;

import java.util.Optional;

/**
 * Data map value (projectcookbook:pot_liquids), keyed by an item that pours a liquid into a cooking pot: which liquid
 * (an id, e.g. minecraft:water, or later projectcookbook:broth), how many levels it adds (a pot holds 3), and what's
 * left in hand (bucket -> empty bucket). Water bottles are handled in code, since they're potions.
 */
public record PotLiquidSource(Identifier liquid, int levels, Optional<ItemStackTemplate> remainder) {
    public static final Codec<PotLiquidSource> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Identifier.CODEC.fieldOf("liquid").forGetter(PotLiquidSource::liquid),
            Codec.intRange(1, PotRecipe.MAX_LIQUID).optionalFieldOf("levels", 1).forGetter(PotLiquidSource::levels),
            ItemStackTemplate.CODEC.optionalFieldOf("remainder").forGetter(PotLiquidSource::remainder)
    ).apply(instance, PotLiquidSource::new));
}
