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
 * A cheese wheel's making (projectcookbook:cheese): whose milk, the day it was pressed, whether it was salted, the curds'
 * quality, and the day it was last turned. It ages from the day it was pressed (Stage): fresh, young, aged, then mature,
 * a quality star better at each.
 * <ul>
 * <li>Natural rind (unwaxed): it must be turned now and then (CheeseWheelItem.turn), or it goes mouldy: more than
 *     KEEPS_SALTED days unturned (KEEPS_UNSALTED if unsalted). Kept turned to RIND_DAYS old, its rind matures: a star
 *     better than a waxed wheel can be.</li>
 * <li>Waxed: never mouldy and needs no turning, but ages slower (WAXED_SPEED) and never gets the rind's star.</li>
 * <li>Blue cheese: its mould is meant to be there; it never goes mouldy and needs no turning.</li>
 * </ul>
 */
public record Cheese(MilkKind kind, long madeDay, boolean salted, int quality, long turnedDay) {
    public static final Codec<Cheese> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            MilkKind.CODEC.optionalFieldOf("kind", MilkKind.COW).forGetter(Cheese::kind),
            Codec.LONG.fieldOf("made_day").forGetter(Cheese::madeDay),
            Codec.BOOL.optionalFieldOf("salted", false).forGetter(Cheese::salted),
            Codec.INT.optionalFieldOf("quality", 0).forGetter(Cheese::quality),
            Codec.LONG.optionalFieldOf("turned_day", -1L).forGetter(Cheese::turnedDay)
    ).apply(instance, Cheese::new));

    public static final StreamCodec<ByteBuf, Cheese> STREAM_CODEC = ByteBufCodecs.fromCodec(CODEC);

    /** Days a natural rind can go unturned before it goes mouldy: salted, and not. */
    public static final int KEEPS_SALTED = 14;
    public static final int KEEPS_UNSALTED = 7;
    /** How fast a waxed wheel ages (its days count for this much). */
    public static final float WAXED_SPEED = 0.75F;
    /** Age at which a natural rind, kept turned, matures (a star). */
    public static final int RIND_DAYS = 30;
    /** Stars lost once mouldy. */
    public static final int MOULD_LOSS = 3;

    public Cheese(MilkKind kind, long madeDay, boolean salted, int quality) {
        this(kind, madeDay, salted, quality, -1L);
    }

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

    /** Days since it was pressed. */
    public long age(long today) {
        return Math.max(0, today - madeDay);
    }

    /** Its age as ageing counts it: slower under wax. */
    public float agedDays(long today, boolean waxed) {
        return age(today) * (waxed ? WAXED_SPEED : 1.0F);
    }

    public Stage stage(long today, boolean waxed) {
        float aged = agedDays(today, waxed);
        Stage stage = Stage.FRESH;
        for (Stage each : Stage.values()) if (aged >= each.fromDay) stage = each;
        return stage;
    }

    /** The day it was last turned (the day it was pressed, if never). */
    public long lastTurned() {
        return turnedDay >= madeDay ? turnedDay : madeDay;
    }

    public long daysUnturned(long today) {
        return Math.max(0, today - lastTurned());
    }

    public int keeps() {
        return salted ? KEEPS_SALTED : KEEPS_UNSALTED;
    }

    /** Whether it needs turning to stay good: a natural rind (not waxed, not blue). */
    public static boolean needsTurning(boolean waxed, boolean blue) {
        return !waxed && !blue;
    }

    /** Days left before an unturned natural rind goes mouldy. */
    public long daysUntilMould(long today) {
        return keeps() - daysUnturned(today);
    }

    public boolean mouldy(long today, boolean waxed, boolean blue) {
        return needsTurning(waxed, blue) && daysUnturned(today) > keeps();
    }

    /** A natural rind kept turned to RIND_DAYS old: a star better. */
    public boolean rindMatured(long today, boolean waxed, boolean blue) {
        return needsTurning(waxed, blue) && age(today) >= RIND_DAYS && !mouldy(today, waxed, blue);
    }

    /** Turned today. */
    public Cheese turned(long today) {
        return new Cheese(kind, madeDay, salted, quality, today);
    }

    /** Its quality now: a star for each stage of ageing, one less unsalted, one more for a matured rind, three less mouldy. */
    public int qualityNow(long today, boolean waxed, boolean blue) {
        int now = quality + stage(today, waxed).ordinal() + (salted ? 0 : -1);
        if (rindMatured(today, waxed, blue)) now += 1;
        if (mouldy(today, waxed, blue)) now -= MOULD_LOSS;
        return QualityTier.clampLevel(now);
    }
}
