package com.mowmaster.projectcookbook.Butchery;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.item.ItemStackTemplate;

/**
 * Data map value (projectcookbook:curing), keyed by the raw item: what it cures into on a curing rack, how long it
 * takes, and whether it needs salt (meat and fish do; fruit just dries, and needs none).
 */
public record CuringRecipe(ItemStackTemplate result, int seconds, boolean salt) {
    public static final Codec<CuringRecipe> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ItemStackTemplate.CODEC.fieldOf("result").forGetter(CuringRecipe::result),
            Codec.intRange(1, 24000).fieldOf("seconds").forGetter(CuringRecipe::seconds),
            Codec.BOOL.optionalFieldOf("salt", true).forGetter(CuringRecipe::salt)
    ).apply(instance, CuringRecipe::new));

    /** Salt-cured. */
    public CuringRecipe(ItemStackTemplate result, int seconds) {
        this(result, seconds, true);
    }

    /** Dried, no salt (fruit). */
    public static CuringRecipe drying(ItemStackTemplate result, int seconds) {
        return new CuringRecipe(result, seconds, false);
    }

    public int ticks() {
        return seconds * 20;
    }
}
