package com.mowmaster.projectcookbook.Butchery;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.item.ItemStackTemplate;

/** One piece hanging on a curing rack: the raw item, its progress, and the recipe's time and result (copied when hung). */
public record CuringSlot(ItemStackTemplate input, int progress, int ticks, ItemStackTemplate result) {
    public static final Codec<CuringSlot> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ItemStackTemplate.CODEC.fieldOf("input").forGetter(CuringSlot::input),
            Codec.INT.optionalFieldOf("progress", 0).forGetter(CuringSlot::progress),
            Codec.INT.fieldOf("ticks").forGetter(CuringSlot::ticks),
            ItemStackTemplate.CODEC.fieldOf("result").forGetter(CuringSlot::result)
    ).apply(instance, CuringSlot::new));

    public boolean isDone() {
        return progress >= ticks;
    }

    public float ratio() {
        return ticks <= 0 ? 1 : Math.min(1.0F, (float) progress / ticks);
    }

    public CuringSlot tick() {
        return isDone() ? this : new CuringSlot(input, progress + 1, ticks, result);
    }
}
