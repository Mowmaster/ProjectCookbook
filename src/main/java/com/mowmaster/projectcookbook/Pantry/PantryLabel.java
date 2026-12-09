package com.mowmaster.projectcookbook.Pantry;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.Item;

import java.util.Optional;

/**
 * A label on a kitchen container (projectcookbook:pantry_label): it keeps the container for one ingredient, the one
 * that was in it when labelled, or the next one put in if it was empty. Shears take it off.
 */
public record PantryLabel(Optional<Item> filter) {
    public static final PantryLabel BLANK = new PantryLabel(Optional.empty());

    public static final Codec<PantryLabel> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            BuiltInRegistries.ITEM.byNameCodec().optionalFieldOf("filter").forGetter(PantryLabel::filter)
    ).apply(instance, PantryLabel::new));

    public static final StreamCodec<ByteBuf, PantryLabel> STREAM_CODEC = ByteBufCodecs.fromCodec(CODEC);

    public boolean allows(Item item) {
        return filter.isEmpty() || filter.get() == item;
    }
}
