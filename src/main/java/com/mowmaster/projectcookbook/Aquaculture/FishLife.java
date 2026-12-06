package com.mowmaster.projectcookbook.Aquaculture;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * A farmed fish's life (an attachment, PCAttachments.FISH_LIFE): how long until a young fish is grown (it swims at
 * half size, growing as it ages: the scale attribute), and breeding: how long it's ready to spawn, and how long until
 * it can again. Vanilla fish don't breed or grow; tagged ones fed fish food do (AquacultureEvents).
 */
public class FishLife {
    /** Ticks a young fish takes to grow up (as long as a calf: 20 minutes). */
    public static final int GROW_TICKS = 24000;
    public static final float YOUNG_SCALE = 0.5F;
    /** Ticks a fed fish is ready to spawn. */
    public static final int LOVE_TICKS = 600;
    /** Ticks before it can spawn again (5 minutes, as other animals). */
    public static final int COOLDOWN_TICKS = 6000;

    public static final Codec<FishLife> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.optionalFieldOf("grow", 0).forGetter(f -> f.grow),
            Codec.INT.optionalFieldOf("love", 0).forGetter(f -> f.love),
            Codec.INT.optionalFieldOf("cooldown", 0).forGetter(f -> f.cooldown)
    ).apply(instance, FishLife::new));

    public static final net.minecraft.network.codec.StreamCodec<io.netty.buffer.ByteBuf, FishLife> STREAM_CODEC = net.minecraft.network.codec.ByteBufCodecs.fromCodec(CODEC);

    private int grow;
    private int love;
    private int cooldown;

    public FishLife() {
        this(0, 0, 0);
    }

    private FishLife(int grow, int love, int cooldown) {
        this.grow = grow;
        this.love = love;
        this.cooldown = cooldown;
    }

    public boolean young() {
        return grow > 0;
    }

    public int growLeft() {
        return grow;
    }

    /** Born young. */
    public void hatch() {
        grow = GROW_TICKS;
        cooldown = 0;
        love = 0;
    }

    /** How big it is now: half size when hatched, full size grown. */
    public float scale() {
        return young() ? YOUNG_SCALE + (1.0F - YOUNG_SCALE) * (1.0F - (float) grow / GROW_TICKS) : 1.0F;
    }

    public boolean inLove() {
        return love > 0;
    }

    public boolean canBreed() {
        return !young() && cooldown <= 0 && love <= 0;
    }

    public void fallInLove() {
        love = LOVE_TICKS;
    }

    public void bred() {
        love = 0;
        cooldown = COOLDOWN_TICKS;
    }

    public int cooldownLeft() {
        return cooldown;
    }

    /** Time passes (ticks): growing, love fading, cooldown ending. Returns true if it just grew up. */
    public boolean age(int ticks) {
        boolean wasYoung = young();
        grow = Math.max(0, grow - ticks);
        love = Math.max(0, love - ticks);
        cooldown = Math.max(0, cooldown - ticks);
        return wasYoung && !young();
    }
}
