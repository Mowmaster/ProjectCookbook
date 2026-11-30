package com.mowmaster.projectcookbook.Cooking;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.item.ItemStackTemplate;

/** Data map value (projectcookbook:frying), keyed by the raw item: what it fries into and how many seconds it takes. */
public record FryingRecipe(ItemStackTemplate result, int seconds) {
    public static final Codec<FryingRecipe> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ItemStackTemplate.CODEC.fieldOf("result").forGetter(FryingRecipe::result),
            Codec.intRange(1, 3600).fieldOf("seconds").forGetter(FryingRecipe::seconds)
    ).apply(instance, FryingRecipe::new));

    public int ticks() {
        return seconds * 20;
    }
}
