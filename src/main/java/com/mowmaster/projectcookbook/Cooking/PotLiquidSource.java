package com.mowmaster.projectcookbook.Cooking;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStackTemplate;

import java.util.Optional;

/**
 * Data map value (projectcookbook:pot_liquids), keyed by an item that pours a liquid into a cooking pot: which liquid
 * (an id, e.g. minecraft:water, or later projectcookbook:broth), how many units of it it adds (a bucket BUCKET, a
 * bottle BOTTLE; how much a pot holds depends on it, CookwareType.liquidUnits), and what's left in hand (bucket -> empty
 * bucket), and what the liquid looks like in a pot (LiquidLook; the first source of a liquid with a look gives it). Water
 * bottles are handled in code, since they're potions.
 */
public record PotLiquidSource(Identifier liquid, int units, Optional<ItemStackTemplate> remainder, Optional<LiquidLook> look) {
    /** Units of liquid in a bucket, and in a bottle. */
    public static final int BUCKET = 16;
    public static final int BOTTLE = 4;
    public static final Identifier WATER = Identifier.withDefaultNamespace("water");

    public static final Codec<PotLiquidSource> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Identifier.CODEC.fieldOf("liquid").forGetter(PotLiquidSource::liquid),
            Codec.intRange(1, 256).optionalFieldOf("units", BOTTLE).forGetter(PotLiquidSource::units),
            ItemStackTemplate.CODEC.optionalFieldOf("remainder").forGetter(PotLiquidSource::remainder),
            LiquidLook.CODEC.optionalFieldOf("look").forGetter(PotLiquidSource::look)
    ).apply(instance, PotLiquidSource::new));

    public PotLiquidSource(Identifier liquid, int units, Optional<ItemStackTemplate> remainder) {
        this(liquid, units, remainder, Optional.empty());
    }
}
