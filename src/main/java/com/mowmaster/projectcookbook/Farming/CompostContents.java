package com.mowmaster.projectcookbook.Farming;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

import java.util.List;

/**
 * Item component (projectcookbook:compost): what one compost adds to the soil. Worked out from the bin it came from:
 * all one kind, +20 of that; an even mix of all three, +15 each; any other mix, +2 for each layer of each kind.
 */
public record CompostContents(int nitrogen, int phosphorus, int potassium) {
    /** Compost without a component (creative): an even mix. */
    public static final CompostContents BALANCED = new CompostContents(15, 15, 15);

    public static final Codec<CompostContents> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.optionalFieldOf("n", 0).forGetter(CompostContents::nitrogen),
            Codec.INT.optionalFieldOf("p", 0).forGetter(CompostContents::phosphorus),
            Codec.INT.optionalFieldOf("k", 0).forGetter(CompostContents::potassium)
    ).apply(instance, CompostContents::new));

    public static final StreamCodec<ByteBuf, CompostContents> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, CompostContents::nitrogen,
            ByteBufCodecs.VAR_INT, CompostContents::phosphorus,
            ByteBufCodecs.VAR_INT, CompostContents::potassium,
            CompostContents::new);

    /** What a bin's layers make, per compost item. */
    public static CompostContents fromLayers(List<CompostElement> layers) {
        int n = 0, p = 0, k = 0;
        for (CompostElement layer : layers) {
            switch (layer) {
                case NITROGEN -> n++;
                case PHOSPHORUS -> p++;
                case POTASSIUM -> k++;
            }
        }
        int kinds = (n > 0 ? 1 : 0) + (p > 0 ? 1 : 0) + (k > 0 ? 1 : 0);
        if (kinds == 1) return new CompostContents(n > 0 ? 20 : 0, p > 0 ? 20 : 0, k > 0 ? 20 : 0);
        if (kinds == 3 && n == p && p == k) return BALANCED;
        return new CompostContents(n * 2, p * 2, k * 2);
    }

    /** The texture compost like this shows: its one kind, or mixed. */
    public net.minecraft.resources.Identifier texture() {
        int kinds = (nitrogen > 0 ? 1 : 0) + (phosphorus > 0 ? 1 : 0) + (potassium > 0 ? 1 : 0);
        if (kinds != 1) return CompostElement.mixedTexture();
        return (nitrogen > 0 ? CompostElement.NITROGEN : phosphorus > 0 ? CompostElement.PHOSPHORUS : CompostElement.POTASSIUM).texture();
    }
}
