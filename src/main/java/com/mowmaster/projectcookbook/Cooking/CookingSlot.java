package com.mowmaster.projectcookbook.Cooking;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.item.ItemStackTemplate;

/**
 * One item cooking (in a pan or an oven): the raw item, its progress in ticks at Medium heat (heat and cookware make
 * it go faster or slower, so it's fractional), and the recipe's cook time and result (copied when added).
 */
public record CookingSlot(ItemStackTemplate input, float progress, int cookTicks, ItemStackTemplate result) {
    public static final Codec<CookingSlot> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ItemStackTemplate.CODEC.fieldOf("input").forGetter(CookingSlot::input),
            Codec.FLOAT.optionalFieldOf("progress", 0.0F).forGetter(CookingSlot::progress),
            Codec.INT.fieldOf("cook_ticks").forGetter(CookingSlot::cookTicks),
            ItemStackTemplate.CODEC.fieldOf("result").forGetter(CookingSlot::result)
    ).apply(instance, CookingSlot::new));

    public CookingSlot withProgress(float progress) {
        return new CookingSlot(input, progress, cookTicks, result);
    }

    public Doneness doneness() {
        return Doneness.of(progress, cookTicks);
    }

    public float ratio() {
        return cookTicks <= 0 ? 0 : progress / cookTicks;
    }
}
