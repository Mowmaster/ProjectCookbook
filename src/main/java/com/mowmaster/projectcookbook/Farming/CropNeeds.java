package com.mowmaster.projectcookbook.Farming;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * Data map value (projectcookbook:crop_nutrients) on crop blocks: how much of each nutrient a harvest takes from the
 * soil, which also says which nutrients matter to its quality (weighted by these amounts).
 */
public record CropNeeds(int nitrogen, int phosphorus, int potassium) {
    public static final CropNeeds DEFAULT = new CropNeeds(6, 6, 6);

    public static final Codec<CropNeeds> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.intRange(0, 100).optionalFieldOf("n", 0).forGetter(CropNeeds::nitrogen),
            Codec.intRange(0, 100).optionalFieldOf("p", 0).forGetter(CropNeeds::phosphorus),
            Codec.intRange(0, 100).optionalFieldOf("k", 0).forGetter(CropNeeds::potassium)
    ).apply(instance, CropNeeds::new));

    public int total() {
        return nitrogen + phosphorus + potassium;
    }
}
