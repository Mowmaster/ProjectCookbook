package com.mowmaster.projectcookbook.Foraging;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;

/**
 * Data map value (projectcookbook:forage), keyed by a wild plant block: what a knife cuts from it (min to max of the
 * item; breaking it with a knife gives one more), and how many days it takes to regrow after being cut.
 */
public record Forage(Item result, int min, int max, float regrowDays) {
    public static final Codec<Forage> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            BuiltInRegistries.ITEM.byNameCodec().fieldOf("result").forGetter(Forage::result),
            Codec.intRange(1, 16).optionalFieldOf("min", 1).forGetter(Forage::min),
            Codec.intRange(1, 16).optionalFieldOf("max", 1).forGetter(Forage::max),
            Codec.floatRange(0.05F, 30.0F).optionalFieldOf("regrow_days", 1.0F).forGetter(Forage::regrowDays)
    ).apply(instance, Forage::new));

    public int regrowTicks() {
        return Math.round(regrowDays * 24000);
    }
}
