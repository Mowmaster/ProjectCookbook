package com.mowmaster.projectcookbook.Butchery;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.item.ItemStackTemplate;

/** Data map value (projectcookbook:curing), keyed by the raw item: what it cures into on a salted curing rack, and how long it takes. */
public record CuringRecipe(ItemStackTemplate result, int seconds) {
    public static final Codec<CuringRecipe> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ItemStackTemplate.CODEC.fieldOf("result").forGetter(CuringRecipe::result),
            Codec.intRange(1, 24000).fieldOf("seconds").forGetter(CuringRecipe::seconds)
    ).apply(instance, CuringRecipe::new));

    public int ticks() {
        return seconds * 20;
    }
}
