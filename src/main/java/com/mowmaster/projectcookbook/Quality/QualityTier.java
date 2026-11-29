package com.mowmaster.projectcookbook.Quality;

import com.mowmaster.projectcookbook.PCReferences;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/**
 * Quality is stored as a level from 0 (Poor 1 star) to 14 (Masterwork 3 stars): five tiers of three grades each.
 * Small steps let tools and equipment raise quality slowly, one grade at a time, while keeping the number of
 * different stacks of one item low. Items without a quality are level 0 (Poor), so vanilla ingredients start at the bottom.
 *
 * The tier values below scale food buffs; levels between tiers interpolate toward the next tier.
 */
public enum QualityTier {
    //          name          color                    duration  amplifier  chance  bonus saturation (fraction of the food's own)
    POOR       ("poor",       ChatFormatting.GRAY,      0.5F,     0,         0.5F,   0.0F),
    COMMON     ("common",     ChatFormatting.WHITE,     1.0F,     0,         1.0F,   0.1F),
    FINE       ("fine",       ChatFormatting.GREEN,     1.5F,     0,         1.5F,   0.25F),
    EXQUISITE  ("exquisite",  ChatFormatting.AQUA,      2.0F,     0,         2.0F,   0.5F),
    MASTERWORK ("masterwork", ChatFormatting.GOLD,      3.0F,     1,         4.0F,   1.0F);

    public static final int GRADES = 3;
    public static final int MIN_LEVEL = 0;
    public static final int MAX_LEVEL = values().length * GRADES - 1;

    private final String name;
    private final ChatFormatting color;
    private final float durationMultiplier;
    private final int amplifierBonus;
    private final float chanceMultiplier;
    private final float bonusSaturation;

    QualityTier(String name, ChatFormatting color, float durationMultiplier, int amplifierBonus, float chanceMultiplier, float bonusSaturation) {
        this.name = name;
        this.color = color;
        this.durationMultiplier = durationMultiplier;
        this.amplifierBonus = amplifierBonus;
        this.chanceMultiplier = chanceMultiplier;
        this.bonusSaturation = bonusSaturation;
    }

    public static int clampLevel(int level) {
        return Mth.clamp(level, MIN_LEVEL, MAX_LEVEL);
    }

    public static QualityTier fromLevel(int level) {
        return values()[clampLevel(level) / GRADES];
    }

    /** Grade within the tier: 1 to 3 stars. */
    public static int stars(int level) {
        return clampLevel(level) % GRADES + 1;
    }

    /** The first level of this tier (1 star). */
    public int firstLevel() {
        return ordinal() * GRADES;
    }

    /** The last level of this tier (3 stars). */
    public int lastLevel() {
        return ordinal() * GRADES + GRADES - 1;
    }

    // Buff scaling for a level: this tier's value, moving a third of the way to the next tier per star.
    private static float interpolate(int level, java.util.function.ToDoubleFunction<QualityTier> value) {
        QualityTier tier = fromLevel(level);
        QualityTier next = tier.ordinal() + 1 < values().length ? values()[tier.ordinal() + 1] : tier;
        float progress = (float) (clampLevel(level) % GRADES) / GRADES;
        return (float) Mth.lerp(progress, value.applyAsDouble(tier), value.applyAsDouble(next));
    }

    public static float durationMultiplier(int level) { return interpolate(level, t -> t.durationMultiplier); }
    public static float chanceMultiplier(int level) { return interpolate(level, t -> t.chanceMultiplier); }
    public static float bonusSaturation(int level) { return interpolate(level, t -> t.bonusSaturation); }
    /** Only whole tiers raise the amplifier (Masterwork: +1). */
    public static int amplifierBonus(int level) { return fromLevel(level).amplifierBonus; }

    public ChatFormatting color() {
        return color;
    }

    public Component displayName() {
        return Component.translatable("quality." + PCReferences.MODID + "." + name).withStyle(color);
    }

    /** "Fine ★★☆" */
    public static Component describe(int level) {
        QualityTier tier = fromLevel(level);
        int stars = stars(level);
        return Component.empty()
                .append(tier.displayName())
                .append(Component.literal(" " + "★".repeat(stars) + "☆".repeat(GRADES - stars)).withStyle(tier.color));
    }
}
