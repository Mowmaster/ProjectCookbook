package com.mowmaster.projectcookbook.Milling;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.mowmaster.projectcookbook.Quality.QualityTier;
import com.mowmaster.projectcookbook.Registry.PCDataMaps;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * Data map value (projectcookbook:milling), keyed by what goes into a quern: what it grinds into, and how many units
 * (pantry units: one item each) one gives at each quality tier, Poor to Masterwork. Better ingredients grind further:
 * grain by GRAIN (1, 4, 8, 16, 32), dried herbs and spices by SPICE (1, 2, 4, 6, 8). What comes out keeps the input's
 * quality.
 */
public record MillingRecipe(ItemStackTemplate result, List<Integer> yields) {
    public static final List<Integer> GRAIN = List.of(1, 4, 8, 16, 32);
    public static final List<Integer> SPICE = List.of(1, 2, 4, 6, 8);

    public static final Codec<MillingRecipe> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ItemStackTemplate.CODEC.fieldOf("result").forGetter(MillingRecipe::result),
            Codec.intRange(1, 64).listOf(1, QualityTier.values().length).fieldOf("yields").forGetter(MillingRecipe::yields)
    ).apply(instance, MillingRecipe::new));

    public static @Nullable MillingRecipe of(ItemStack stack) {
        return stack.isEmpty() ? null : stack.typeHolder().getData(PCDataMaps.MILLING);
    }

    /** Units one gives at this quality level (a list shorter than the tiers repeats its last). */
    public int yield(int level) {
        int tier = QualityTier.fromLevel(level).ordinal();
        return yields.get(Math.min(tier, yields.size() - 1));
    }
}
