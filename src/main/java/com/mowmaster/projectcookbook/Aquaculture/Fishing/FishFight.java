package com.mowmaster.projectcookbook.Aquaculture.Fishing;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

import java.util.Optional;

/**
 * The reeling minigame (a player attachment, PCAttachments.FISH_FIGHT; synced for the HUD, not saved). A bar, with
 * the fish sliding up and down it (FishProfile) and a catch zone the player moves: hold right-click and the zone rises,
 * let go and it sinks. While the fish is in the zone the catch meter fills (landed when it's full); out of it, the
 * meter drains (gone when it's empty). Pin the zone hard against the top too long and the line snaps.
 */
public class FishFight {
    public static final Codec<FishFight> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Identifier.CODEC.optionalFieldOf("fish").forGetter(f -> Optional.ofNullable(f.fish)),
            Codec.INT.optionalFieldOf("profile", 0).forGetter(f -> f.profile),
            Codec.FLOAT.optionalFieldOf("fish_pos", 0.0F).forGetter(f -> f.fishPos),
            Codec.FLOAT.optionalFieldOf("zone_pos", 0.0F).forGetter(f -> f.zonePos),
            Codec.FLOAT.optionalFieldOf("zone_size", 0.25F).forGetter(f -> f.zoneSize),
            Codec.FLOAT.optionalFieldOf("progress", 0.0F).forGetter(f -> f.progress),
            Codec.INT.optionalFieldOf("pinned", 0).forGetter(f -> f.pinned)
    ).apply(instance, FishFight::new));

    public static final StreamCodec<ByteBuf, FishFight> STREAM_CODEC = ByteBufCodecs.fromCodec(CODEC);

    public static final float START_PROGRESS = 0.3F;
    public static final float BASE_ZONE = 0.22F;
    /** Ticks the zone can be held hard against the top before the line snaps. */
    public static final int PIN_LIMIT = 50;

    private Identifier fish;
    private int profile;
    private float fishPos;
    private float zonePos;
    private float zoneSize;
    private float progress;
    private int pinned;
    // Server only
    private float fishTarget;
    private float fishSpeed;
    private int fishTimer;
    private float zoneVel;
    private int tick;
    private net.minecraft.world.phys.Vec3 hookPos = net.minecraft.world.phys.Vec3.ZERO;

    public FishFight() {
        this(Optional.empty(), 0, 0.0F, 0.0F, BASE_ZONE, 0.0F, 0);
    }

    private FishFight(Optional<Identifier> fish, int profile, float fishPos, float zonePos, float zoneSize, float progress, int pinned) {
        this.fish = fish.orElse(null);
        this.profile = profile;
        this.fishPos = fishPos;
        this.zonePos = zonePos;
        this.zoneSize = zoneSize;
        this.progress = progress;
        this.pinned = pinned;
    }

    public boolean active() { return fish != null; }
    public Identifier fish() { return fish; }
    public FishProfile profile() { return FishProfile.values()[Math.min(profile, FishProfile.values().length - 1)]; }
    /** Where the fish is on the bar (0 bottom, 1 top). */
    public float fishPos() { return fishPos; }
    /** The bottom of the catch zone (0 to 1 - zoneSize). */
    public float zonePos() { return zonePos; }
    public float zoneSize() { return zoneSize; }
    public float progress() { return progress; }
    /** How close the line is to snapping (0 to 1). */
    public float strain() { return (float) pinned / PIN_LIMIT; }
    public int tick() { return tick; }
    public net.minecraft.world.phys.Vec3 hookPos() { return hookPos; }

    public boolean fishInZone() {
        return fishPos >= zonePos && fishPos <= zonePos + zoneSize;
    }

    /** Hooked: the zone sized for the rod and the Aquaculturist's skill (0 to 1). */
    public void start(Identifier fish, FishProfile profile, net.minecraft.world.phys.Vec3 hookPos, RodTier rod, float skill) {
        this.fish = fish;
        this.profile = profile.ordinal();
        this.zoneSize = BASE_ZONE + rod.zoneBonus() + 0.1F * skill;
        this.fishPos = 0.5F;
        this.fishTarget = 0.5F;
        this.fishSpeed = 0.0F;
        this.fishTimer = 0;
        this.zonePos = 0.5F - zoneSize / 2.0F;
        this.zoneVel = 0.0F;
        this.progress = START_PROGRESS;
        this.pinned = 0;
        this.tick = 0;
        this.hookPos = hookPos;
    }

    public void stop() {
        fish = null;
        progress = 0.0F;
        pinned = 0;
        tick = 0;
    }

    /** A tick: the fish slides; the zone rises (reeling) or sinks; the meter fills or drains. Difficulty 0.5 (easy) to 1. */
    public void step(boolean reeling, float difficulty, RodTier rod, RandomSource random) {
        tick++;
        // The fish: picks somewhere to go now and then, and slides there (never jumping)
        if (--fishTimer <= 0 || Math.abs(fishTarget - fishPos) < 0.01F) {
            float[] move = profile().nextMove(fishPos, random);
            fishTarget = move[0];
            fishSpeed = move[1] * (0.5F + 0.5F * difficulty);
            fishTimer = profile().restlessness(random);
        }
        float toward = fishTarget - fishPos;
        fishPos = Mth.clamp(fishPos + Math.signum(toward) * Math.min(Math.abs(toward), fishSpeed), 0.0F, 1.0F);

        // The zone: lifts while reeling, sinks otherwise, with a little weight to it
        zoneVel += reeling ? 0.0028F : -0.0024F;
        zoneVel *= 0.9F;
        zonePos += zoneVel;
        float top = 1.0F - zoneSize;
        if (zonePos <= 0.0F) {
            zonePos = 0.0F;
            zoneVel = Math.max(0.0F, zoneVel) * -0.3F;
        } else if (zonePos >= top) {
            zonePos = top;
            zoneVel = Math.min(0.0F, zoneVel);
        }
        // Hauling hard against the top strains the line
        if (reeling && zonePos >= top - 0.001F) pinned++;
        else pinned = Math.max(0, pinned - 2);

        // The catch meter
        if (fishInZone()) progress += 0.006F * rod.catchRate();
        else progress -= 0.005F * difficulty;
    }

    public boolean snapped() { return pinned >= PIN_LIMIT; }
    public boolean landed() { return progress >= 1.0F; }
    public boolean escaped() { return progress <= 0.0F; }
}
