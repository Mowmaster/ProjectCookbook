package com.mowmaster.projectcookbook.Aquaculture.Fishing;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;

import java.util.Optional;

/**
 * A fish on the line, being reeled in (a player attachment, PCAttachments.FISH_FIGHT; synced so the HUD can draw it):
 * what was hooked, how far in it is (progress, 0 to 1: landed at 1, lost at 0), the line's tension (snaps at 1), how
 * hard the fish is pulling, and how long the line's been slack. Not saved: a fight ends if you leave.
 */
public class FishFight {
    public static final Codec<FishFight> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Identifier.CODEC.optionalFieldOf("fish").forGetter(f -> Optional.ofNullable(f.fish)),
            Codec.INT.optionalFieldOf("profile", 0).forGetter(f -> f.profile),
            Codec.FLOAT.optionalFieldOf("progress", 0.0F).forGetter(f -> f.progress),
            Codec.FLOAT.optionalFieldOf("tension", 0.0F).forGetter(f -> f.tension),
            Codec.FLOAT.optionalFieldOf("pull", 0.0F).forGetter(f -> f.pull),
            Codec.INT.optionalFieldOf("slack", 0).forGetter(f -> f.slack),
            Codec.INT.optionalFieldOf("tick", 0).forGetter(f -> f.tick)
    ).apply(instance, FishFight::new));

    public static final StreamCodec<ByteBuf, FishFight> STREAM_CODEC = ByteBufCodecs.fromCodec(CODEC);

    /** Ticks of slack line before the fish gets away. */
    public static final int SLACK_LIMIT = 60;
    public static final float START_PROGRESS = 0.25F;
    public static final float START_TENSION = 0.3F;

    private Identifier fish;
    private int profile;
    private float progress;
    private float tension;
    private float pull;
    private int slack;
    private int tick;
    /** Where the hook was (server only), to bring the fish in from. */
    private net.minecraft.world.phys.Vec3 hookPos = net.minecraft.world.phys.Vec3.ZERO;

    public FishFight() {
        this(Optional.empty(), 0, 0.0F, 0.0F, 0.0F, 0, 0);
    }

    private FishFight(Optional<Identifier> fish, int profile, float progress, float tension, float pull, int slack, int tick) {
        this.fish = fish.orElse(null);
        this.profile = profile;
        this.progress = progress;
        this.tension = tension;
        this.pull = pull;
        this.slack = slack;
        this.tick = tick;
    }

    public boolean active() { return fish != null; }
    public Identifier fish() { return fish; }
    public FishProfile profile() { return FishProfile.values()[Math.min(profile, FishProfile.values().length - 1)]; }
    public float progress() { return progress; }
    public float tension() { return tension; }
    public float pull() { return pull; }
    public int slack() { return slack; }
    public int tick() { return tick; }
    public net.minecraft.world.phys.Vec3 hookPos() { return hookPos; }

    public void start(Identifier fish, FishProfile profile, net.minecraft.world.phys.Vec3 hookPos) {
        this.fish = fish;
        this.profile = profile.ordinal();
        this.progress = START_PROGRESS;
        this.tension = START_TENSION;
        this.pull = 0.0F;
        this.slack = 0;
        this.tick = 0;
        this.hookPos = hookPos;
    }

    public void stop() {
        fish = null;
        progress = 0.0F;
        tension = 0.0F;
        pull = 0.0F;
        slack = 0;
        tick = 0;
    }

    /** A tick of the fight: reeling or not; difficulty (0.5 easiest to 1) from the Aquaculturist's level; the rod. */
    public void step(boolean reeling, float difficulty, RodTier rod, net.minecraft.util.RandomSource random) {
        tick++;
        pull = profile().pull(pull, tick, random);
        if (reeling) {
            tension += (0.010F + 0.030F * pull) * difficulty * rod.tension();
            progress += rod.reelSpeed() * (1.0F - 0.8F * pull);
            slack = 0;
        } else {
            tension = Math.max(0.0F, tension - 0.025F);
            progress -= 0.006F * pull * difficulty;
        }
        // Line left slack too long: the fish slips the hook
        if (!reeling && tension < 0.08F) slack++;
    }

    public boolean snapped() { return tension >= 1.0F; }
    public boolean landed() { return progress >= 1.0F; }
    public boolean escaped() { return progress <= 0.0F || slack >= SLACK_LIMIT; }
}
