package com.mowmaster.projectcookbook.Food;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * Item component (projectcookbook:fresh): the food is warm or chilled until a game time.
 *
 * @param expiresAt game time the warmth or chill wears off, or PENDING: just cooked and still in the furnace, where the
 *                  timer hasn't started (a timestamp there would stop the furnace's output from stacking)
 */
public record FreshState(Temperature temperature, long expiresAt) {
    public static final long PENDING = -1L;

    public static final Codec<FreshState> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Temperature.CODEC.fieldOf("temperature").forGetter(FreshState::temperature),
            Codec.LONG.optionalFieldOf("expires_at", PENDING).forGetter(FreshState::expiresAt)
    ).apply(instance, FreshState::new));

    public static final StreamCodec<ByteBuf, FreshState> STREAM_CODEC = StreamCodec.composite(
            Temperature.STREAM_CODEC, FreshState::temperature,
            ByteBufCodecs.VAR_LONG, FreshState::expiresAt,
            FreshState::new);

    public boolean isPending() {
        return expiresAt == PENDING;
    }

    public boolean isActive(long gameTime) {
        return isPending() || gameTime < expiresAt;
    }
}
