package com.mowmaster.projectcookbook.Brewing;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.item.ItemStackTemplate;

/** Data map value (projectcookbook:crushing), on fruit for the crushing tub: what each crushes into (apple: crushed apples). */
public record BrewCrush(ItemStackTemplate result) {
    public static final Codec<BrewCrush> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ItemStackTemplate.CODEC.fieldOf("result").forGetter(BrewCrush::result)
    ).apply(instance, BrewCrush::new));
}
