package com.mowmaster.projectcookbook.Brewing;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

import java.util.Optional;

/**
 * A label on a bottle of a drink (projectcookbook:bottle_label): its colour (the label was dyed) and its text (the label
 * was named in an anvil), which becomes the bottle's name. Put on in crafting: the bottle and a label.
 */
public record BottleLabel(int color, Optional<String> text) {
    /** An undyed label: paper. */
    public static final int PAPER = 0xF2EBD9;

    public static final Codec<BottleLabel> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.optionalFieldOf("color", PAPER).forGetter(BottleLabel::color),
            Codec.string(0, 50).optionalFieldOf("text").forGetter(BottleLabel::text)
    ).apply(instance, BottleLabel::new));

    public static final StreamCodec<ByteBuf, BottleLabel> STREAM_CODEC = ByteBufCodecs.fromCodec(CODEC);
}
