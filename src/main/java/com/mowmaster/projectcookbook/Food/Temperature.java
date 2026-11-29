package com.mowmaster.projectcookbook.Food;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;

/** Hot foods are best fresh from cooking; cold treats are best chilled. */
public enum Temperature implements StringRepresentable {
    HOT("hot"),
    COLD("cold");

    public static final Codec<Temperature> CODEC = StringRepresentable.fromEnum(Temperature::values);
    public static final StreamCodec<ByteBuf, Temperature> STREAM_CODEC = ByteBufCodecs.idMapper(i -> values()[i], Temperature::ordinal);

    private final String name;

    Temperature(String name) {
        this.name = name;
    }

    @Override
    public String getSerializedName() {
        return name;
    }
}
