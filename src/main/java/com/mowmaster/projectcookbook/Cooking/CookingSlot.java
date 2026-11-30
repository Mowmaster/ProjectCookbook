package com.mowmaster.projectcookbook.Cooking;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.item.ItemStackTemplate;

/** One item frying in a pan: the raw item, its progress, and the recipe's cook time and result (copied when added). */
public record CookingSlot(ItemStackTemplate input, int progress, int cookTicks, ItemStackTemplate result) {
    public static final Codec<CookingSlot> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ItemStackTemplate.CODEC.fieldOf("input").forGetter(CookingSlot::input),
            Codec.INT.optionalFieldOf("progress", 0).forGetter(CookingSlot::progress),
            Codec.INT.fieldOf("cook_ticks").forGetter(CookingSlot::cookTicks),
            ItemStackTemplate.CODEC.fieldOf("result").forGetter(CookingSlot::result)
    ).apply(instance, CookingSlot::new));

    public CookingSlot withProgress(int progress) {
        return new CookingSlot(input, progress, cookTicks, result);
    }

    public Doneness doneness() {
        return Doneness.of(progress, cookTicks);
    }

    public float ratio() {
        return cookTicks <= 0 ? 0 : (float) progress / cookTicks;
    }
}
