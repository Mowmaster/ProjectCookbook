package com.mowmaster.projectcookbook.Aquaculture.Fishing;

import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * How a hooked fish fights (FishFight): how hard it pulls (aggression, 0 to 1) and in what pattern. While it pulls,
 * reeling builds tension faster and brings it in slower; with the line slack, a pulling fish swims off with it.
 */
public enum FishProfile {
    /** Cod: a steady, even pull that swells and eases. */
    COD(0.35F, Pattern.STEADY),
    /** Salmon: strong runs now and then, calm between. */
    SALMON(0.6F, Pattern.SURGES),
    /** Tropical fish: darts every which way. */
    TROPICAL(0.45F, Pattern.ERRATIC),
    /** Pufferfish: sudden hard bursts. */
    PUFFER(0.75F, Pattern.BURSTS),
    /** Anything else that bites (other mods' fish). */
    OTHER(0.4F, Pattern.STEADY);

    public enum Pattern { STEADY, SURGES, ERRATIC, BURSTS }

    private final float aggression;
    private final Pattern pattern;

    FishProfile(float aggression, Pattern pattern) {
        this.aggression = aggression;
        this.pattern = pattern;
    }

    public float aggression() { return aggression; }
    public Pattern pattern() { return pattern; }

    public static FishProfile of(ItemStack caught) {
        if (caught.is(Items.COD)) return COD;
        if (caught.is(Items.SALMON)) return SALMON;
        if (caught.is(Items.TROPICAL_FISH)) return TROPICAL;
        if (caught.is(Items.PUFFERFISH)) return PUFFER;
        return OTHER;
    }

    /** How hard it pulls this tick (0 to 1), from the last pull and the fight's tick count. */
    public float pull(float last, int tick, RandomSource random) {
        return switch (pattern) {
            case STEADY -> aggression * (0.6F + 0.4F * Mth.sin(tick / 20.0F));
            case SURGES -> (tick % 80) < 25 ? aggression : aggression * 0.3F;
            case ERRATIC -> Mth.clamp(last + (random.nextFloat() - 0.5F) * 0.3F, 0.05F, aggression);
            case BURSTS -> last > aggression * 0.5F && random.nextFloat() < 0.88F ? last : random.nextFloat() < 0.04F ? 1.0F : aggression * 0.2F;
        };
    }
}
