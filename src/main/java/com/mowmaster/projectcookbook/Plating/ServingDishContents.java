package com.mowmaster.projectcookbook.Plating;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStackTemplate;

/** Item component: the dish on a carried serving dish, and how many portions are left. */
public record ServingDishContents(ItemStackTemplate dish, int portionsLeft) {
    public static final Codec<ServingDishContents> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ItemStackTemplate.CODEC.fieldOf("dish").forGetter(ServingDishContents::dish),
            Codec.intRange(1, 32).fieldOf("portions_left").forGetter(ServingDishContents::portionsLeft)
    ).apply(instance, ServingDishContents::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, ServingDishContents> STREAM_CODEC = StreamCodec.composite(
            ItemStackTemplate.STREAM_CODEC, ServingDishContents::dish,
            ByteBufCodecs.VAR_INT, ServingDishContents::portionsLeft,
            ServingDishContents::new);
}
