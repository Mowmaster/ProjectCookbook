package com.mowmaster.projectcookbook.Farming;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * Data map value (projectcookbook:crop_nutrients) on crop blocks: how much of each nutrient a harvest takes from the
 * soil (which also says which nutrients matter to its quality, weighted by these amounts), the water it likes (it
 * stops growing outside that range), the climate it likes (biome temperature; it stops growing outside that), and the
 * water each growth stage uses.
 */
public record CropNeeds(int nitrogen, int phosphorus, int potassium, int waterMin, int waterMax, float coldest, float hottest, int waterUse) {
    public static final CropNeeds DEFAULT = new CropNeeds(6, 6, 6, 25, 90, -0.5F, 2.0F, 5);

    public static final Codec<CropNeeds> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.intRange(0, 100).optionalFieldOf("n", 0).forGetter(CropNeeds::nitrogen),
            Codec.intRange(0, 100).optionalFieldOf("p", 0).forGetter(CropNeeds::phosphorus),
            Codec.intRange(0, 100).optionalFieldOf("k", 0).forGetter(CropNeeds::potassium),
            Codec.intRange(0, 100).optionalFieldOf("water_min", 25).forGetter(CropNeeds::waterMin),
            Codec.intRange(0, 100).optionalFieldOf("water_max", 90).forGetter(CropNeeds::waterMax),
            Codec.FLOAT.optionalFieldOf("coldest", -0.5F).forGetter(CropNeeds::coldest),
            Codec.FLOAT.optionalFieldOf("hottest", 2.0F).forGetter(CropNeeds::hottest),
            Codec.intRange(0, 100).optionalFieldOf("water_use", 5).forGetter(CropNeeds::waterUse)
    ).apply(instance, CropNeeds::new));

    /** Just the nutrients (water and climate as the defaults). */
    public CropNeeds(int nitrogen, int phosphorus, int potassium) {
        this(nitrogen, phosphorus, potassium, DEFAULT.waterMin, DEFAULT.waterMax, DEFAULT.coldest, DEFAULT.hottest, DEFAULT.waterUse);
    }

    public int total() {
        return nitrogen + phosphorus + potassium;
    }
}
