package com.mowmaster.projectcookbook.Fermenting;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;

import java.util.Optional;

/**
 * Data map value (projectcookbook:pickling) on items: what a vegetable (or egg, mushroom...) becomes in a jar
 * (PickleBatch): pickled in vinegar, and/or lacto-fermented in salted water. Any item can be added as data.
 */
public record Pickling(Optional<Holder<Item>> pickled, Optional<Holder<Item>> fermented) {
    public static final Codec<Pickling> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            BuiltInRegistries.ITEM.holderByNameCodec().optionalFieldOf("pickled").forGetter(Pickling::pickled),
            BuiltInRegistries.ITEM.holderByNameCodec().optionalFieldOf("fermented").forGetter(Pickling::fermented)
    ).apply(instance, Pickling::new));

    public static Pickling pickled(Holder<Item> result) {
        return new Pickling(Optional.of(result), Optional.empty());
    }

    public static Pickling fermented(Holder<Item> result) {
        return new Pickling(Optional.empty(), Optional.of(result));
    }

    public static Pickling both(Holder<Item> pickled, Holder<Item> fermented) {
        return new Pickling(Optional.of(pickled), Optional.of(fermented));
    }

    /** What it becomes by this method, if it can. */
    public Optional<Holder<Item>> result(boolean vinegar) {
        return vinegar ? pickled : fermented;
    }
}
