package com.mowmaster.projectcookbook.Aquaculture.Fishing;

import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * How a hooked fish moves up and down the bar in the reeling minigame (FishFight): it always slides toward where it's
 * heading, never jumps, but how far it goes, how fast, and how often it changes its mind differ by fish.
 */
public enum FishProfile {
    /** Cod: drifts gently, a short way at a time. */
    COD(Pattern.STEADY, 0.006F),
    /** Salmon: calm, then strong runs right across the bar. */
    SALMON(Pattern.SURGES, 0.006F),
    /** Tropical fish: darts every which way, often. */
    TROPICAL(Pattern.ERRATIC, 0.011F),
    /** Pufferfish: sits nearly still, then bursts away fast. */
    PUFFER(Pattern.BURSTS, 0.003F),
    /** Anything else that bites (other mods' fish). */
    OTHER(Pattern.STEADY, 0.007F);

    public enum Pattern { STEADY, SURGES, ERRATIC, BURSTS }

    private final Pattern pattern;
    private final float cruise;

    FishProfile(Pattern pattern, float cruise) {
        this.pattern = pattern;
        this.cruise = cruise;
    }

    public Pattern pattern() { return pattern; }

    public static FishProfile of(ItemStack caught) {
        if (caught.is(Items.COD)) return COD;
        if (caught.is(Items.SALMON)) return SALMON;
        if (caught.is(Items.TROPICAL_FISH)) return TROPICAL;
        if (caught.is(Items.PUFFERFISH)) return PUFFER;
        return OTHER;
    }

    /** Where it heads next, and how fast it'll slide there (a share of the bar a tick). */
    public float[] nextMove(float pos, RandomSource random) {
        return switch (pattern) {
            case STEADY -> new float[] {Mth.clamp(pos + (random.nextFloat() - 0.5F) * 0.5F, 0.0F, 1.0F), cruise};
            case SURGES -> random.nextFloat() < 0.35F
                    ? new float[] {pos < 0.5F ? 0.75F + random.nextFloat() * 0.25F : random.nextFloat() * 0.25F, cruise * 3.0F}
                    : new float[] {Mth.clamp(pos + (random.nextFloat() - 0.5F) * 0.3F, 0.0F, 1.0F), cruise};
            case ERRATIC -> new float[] {random.nextFloat(), cruise * (0.7F + random.nextFloat() * 0.8F)};
            case BURSTS -> random.nextFloat() < 0.3F
                    ? new float[] {pos < 0.5F ? 0.7F + random.nextFloat() * 0.3F : random.nextFloat() * 0.3F, cruise * 9.0F}
                    : new float[] {Mth.clamp(pos + (random.nextFloat() - 0.5F) * 0.1F, 0.0F, 1.0F), cruise};
        };
    }

    /** Ticks before it changes its mind (if it hasn't got there yet). */
    public int restlessness(RandomSource random) {
        return switch (pattern) {
            case STEADY -> 40 + random.nextInt(40);
            case SURGES -> 30 + random.nextInt(50);
            case ERRATIC -> 10 + random.nextInt(15);
            case BURSTS -> 20 + random.nextInt(40);
        };
    }
}
