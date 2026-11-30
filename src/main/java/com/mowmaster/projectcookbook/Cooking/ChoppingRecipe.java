package com.mowmaster.projectcookbook.Cooking;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.item.ItemStackTemplate;

/** Data map value (projectcookbook:chopping), keyed by the item: what it's cut into (count included) and how many chops it takes. */
public record ChoppingRecipe(ItemStackTemplate result, int chops) {
    public static final Codec<ChoppingRecipe> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ItemStackTemplate.CODEC.fieldOf("result").forGetter(ChoppingRecipe::result),
            Codec.intRange(1, 32).optionalFieldOf("chops", 3).forGetter(ChoppingRecipe::chops)
    ).apply(instance, ChoppingRecipe::new));
}
