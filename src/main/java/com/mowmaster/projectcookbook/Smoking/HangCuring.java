package com.mowmaster.projectcookbook.Smoking;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.mowmaster.projectcookbook.Registry.PCDataMaps;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import org.jspecify.annotations.Nullable;

/**
 * Data map value (projectcookbook:hang_curing), keyed by what's hung: hung on a smoking hook out of the smoke, it cures in
 * the air into its result over this many days (guanciale from seasoned pork cheek), a quality star better.
 */
public record HangCuring(ItemStackTemplate result, float days) {
    public static final Codec<HangCuring> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ItemStackTemplate.CODEC.fieldOf("result").forGetter(HangCuring::result),
            Codec.floatRange(0.05F, 30.0F).fieldOf("days").forGetter(HangCuring::days)
    ).apply(instance, HangCuring::new));

    public static @Nullable HangCuring of(ItemStack stack) {
        return stack.isEmpty() ? null : stack.typeHolder().getData(PCDataMaps.HANG_CURING);
    }

    public int ticks() {
        return Math.round(days * 24000);
    }
}
