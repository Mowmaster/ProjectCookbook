package com.mowmaster.projectcookbook.Aquaculture.Fishing;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * Data map value (projectcookbook:bait) on items: bait for our fishing rods, used up one per cast (from a tackle box
 * first, then the inventory, as arrows for a bow): fish bite sooner (lure_ticks) and better catches come up (luck).
 */
public record Bait(int lureTicks, int luck) {
    public static final Codec<Bait> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.intRange(0, 400).optionalFieldOf("lure_ticks", 20).forGetter(Bait::lureTicks),
            Codec.intRange(0, 5).optionalFieldOf("luck", 0).forGetter(Bait::luck)
    ).apply(instance, Bait::new));
}
