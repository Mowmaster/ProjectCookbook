package com.mowmaster.projectcookbook.Brewing;

import com.mowmaster.projectcookbook.Quality.QualityTier;

import java.util.Optional;

/**
 * What the alcohol still makes (AlcoholStillBlockEntity). A finished brew distils into its spirit: beer into whiskey,
 * wine into brandy, cider into apple brandy, mead into honey spirit, fruit wine into fruit brandy; pomace and water into
 * grappa. Distilling concentrates the alcohol: what comes out is the wash's alcohol at 40% (a second run through the
 * still: 65%, and a quality star better). It loses the brew's sweetness, hops and ageing, but keeps a fruit brandy's fruit.
 */
public final class Spirits {
    private Spirits() {}

    /** A fresh spirit's colour: water-clear (a cask ambers the brown spirits, BrewKind.caskColor). */
    public static final int CLEAR = 0xEEE8DA;
    public static final int CASK_AMBER = 0xA8601E;
    /** Alcohol (%) of a first run, and a second. */
    public static final float FIRST_RUN = 40.0F;
    public static final float SECOND_RUN = 65.0F;
    /** Alcohol (mB of pure alcohol) each pomace gives grappa. */
    public static final float POMACE_ALCOHOL = 15.0F;
    /** Most pomace a still takes for grappa (with a bucket or more of water). */
    public static final int MAX_POMACE = 16;

    /** The spirit a brew distils into. */
    public static BrewKind spiritOf(BrewKind kind) {
        return switch (kind) {
            case MEAD -> BrewKind.HONEY_SPIRIT;
            case CIDER -> BrewKind.APPLE_BRANDY;
            case BEER -> BrewKind.WHISKEY;
            case RED_WINE, WHITE_WINE -> BrewKind.BRANDY;
            case FRUIT_WINE -> BrewKind.FRUIT_BRANDY;
            default -> kind;
        };
    }

    /** Whether a drink can go in the still: any finished brew, or a spirit that's only been through once. */
    public static boolean canDistil(Drink drink) {
        return !drink.kind().isSpirit() || drink.abv() < SECOND_RUN - 1.0F;
    }

    /** The alcohol a run of this wash comes out at. */
    public static float targetAbv(Drink wash) {
        return wash.kind().isSpirit() ? SECOND_RUN : FIRST_RUN;
    }

    /**
     * The spirit a wash (as it is on this day) distils into, its quality changed by how the run was heated (gentle: +1;
     * scorched: -1).
     */
    public static Drink distil(Drink wash, long day, int qualityChange) {
        BrewKind kind = spiritOf(wash.kind());
        boolean second = wash.kind().isSpirit();
        int quality = Ageing.of(wash, day).quality() + (second ? 1 : 0) + qualityChange;
        Optional<net.minecraft.resources.Identifier> fruit = kind == BrewKind.FRUIT_BRANDY ? wash.fruit() : Optional.empty();
        return Drink.fresh(kind, targetAbv(wash), 0.0F, fruit, Optional.empty(), QualityTier.clampLevel(quality), wash.yeast(), CLEAR, Optional.empty());
    }

    /** Grappa from pomace (of this quality), its quality changed by how the run was heated. */
    public static Drink grappa(int pomaceQuality, int qualityChange) {
        return Drink.fresh(BrewKind.GRAPPA, FIRST_RUN, 0.0F, Optional.empty(), Optional.empty(), QualityTier.clampLevel(pomaceQuality + qualityChange),
                Yeast.NATURAL, CLEAR, Optional.empty());
    }
}
