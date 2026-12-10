package com.mowmaster.projectcookbook.Cooking;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.mowmaster.projectcookbook.Registry.PCDataMaps;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * Data map value (projectcookbook:cook_time), keyed by an ingredient: how much longer (above 1) or shorter (below 1)
 * it makes cooking take. Jarred ingredients (jams, pickles) are already soft and cook faster; dried ones take longer to
 * soften. In a pan, each item's own; in a pot, the average of what's in it.
 */
public record CookTime(float multiplier) {
    public static final Codec<CookTime> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.floatRange(0.1F, 10.0F).fieldOf("multiplier").forGetter(CookTime::multiplier)
    ).apply(instance, CookTime::new));

    public static float of(ItemStack stack) {
        CookTime entry = stack.isEmpty() ? null : stack.typeHolder().getData(PCDataMaps.COOK_TIME);
        return entry != null ? entry.multiplier() : 1.0F;
    }

    /** The average over several ingredients (1 if none). */
    public static float average(List<ItemStack> stacks) {
        if (stacks.isEmpty()) return 1.0F;
        float sum = 0;
        for (ItemStack stack : stacks) sum += of(stack);
        return sum / stacks.size();
    }
}
