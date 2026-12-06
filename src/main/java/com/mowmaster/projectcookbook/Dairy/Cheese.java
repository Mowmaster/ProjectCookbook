package com.mowmaster.projectcookbook.Dairy;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Quality.QualityTier;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * A cheese wheel's making (projectcookbook:cheese): whose milk, the day it was pressed, whether it was salted, and the
 * curds' quality. It ages from the day it was pressed (Stage): fresh, young, aged, then mature, a quality star better at
 * each. Left unwaxed too long it goes mouldy (sooner if unsalted); waxed (a honeycomb, in crafting) it never does.
 */
public record Cheese(MilkKind kind, long madeDay, boolean salted, int quality) {
    public static final Codec<Cheese> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            MilkKind.CODEC.optionalFieldOf("kind", MilkKind.COW).forGetter(Cheese::kind),
            Codec.LONG.fieldOf("made_day").forGetter(Cheese::madeDay),
            Codec.BOOL.optionalFieldOf("salted", false).forGetter(Cheese::salted),
            Codec.INT.optionalFieldOf("quality", 0).forGetter(Cheese::quality)
    ).apply(instance, Cheese::new));

    public static final StreamCodec<ByteBuf, Cheese> STREAM_CODEC = ByteBufCodecs.fromCodec(CODEC);

    /** Days an unwaxed cheese keeps before going mouldy: salted, and not. */
    public static final int KEEPS_SALTED = 60;
    public static final int KEEPS_UNSALTED = 30;

    public enum Stage {
        FRESH(0), YOUNG(3), AGED(12), MATURE(30);

        private final int fromDay;

        Stage(int fromDay) {
            this.fromDay = fromDay;
        }

        public Component displayName() {
            return Component.translatable("cheese." + PCReferences.MODID + "." + name().toLowerCase());
        }
    }

    public long age(long today) {
        return Math.max(0, today - madeDay);
    }

    public Stage stage(long today) {
        long age = age(today);
        Stage stage = Stage.FRESH;
        for (Stage each : Stage.values()) if (age >= each.fromDay) stage = each;
        return stage;
    }

    public boolean mouldy(long today, boolean waxed) {
        return !waxed && age(today) > (salted ? KEEPS_SALTED : KEEPS_UNSALTED);
    }

    /** Its quality now: a star better for each stage of ageing, three worse once mouldy. */
    public int qualityNow(long today, boolean waxed) {
        int now = quality + stage(today).ordinal() + (salted ? 0 : -1);
        if (mouldy(today, waxed)) now -= 3;
        return QualityTier.clampLevel(now);
    }
}
