package com.mowmaster.projectcookbook.Husbandry;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * Data map value (projectcookbook:livestock) on entity types: animals whose care is tracked (AnimalCare), and how many
 * of them can live within crowdRadius blocks of each other before they feel crowded.
 */
public record LivestockData(int crowdLimit, int crowdRadius) {
    public static final Codec<LivestockData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.intRange(1, 256).optionalFieldOf("crowd_limit", 8).forGetter(LivestockData::crowdLimit),
            Codec.intRange(1, 32).optionalFieldOf("crowd_radius", 8).forGetter(LivestockData::crowdRadius)
    ).apply(instance, LivestockData::new));
}
