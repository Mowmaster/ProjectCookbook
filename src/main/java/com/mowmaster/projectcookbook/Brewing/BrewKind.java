package com.mowmaster.projectcookbook.Brewing;

import com.mojang.serialization.Codec;
import com.mowmaster.projectcookbook.PCReferences;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;

/**
 * What a brew is, from its sugar (BrewSugar): mead from honey, cider from pressed apples, beer from wort (wine comes later). Each ferments for its
 * own time: primary fermentation is done enough to move on after primaryMinDays, and has turned all the sugar it can
 * into alcohol by primaryFullDays (stopping sooner leaves a sweeter, weaker drink). Ageing: the strongest a cask can
 * take it, how long it improves, and when it turns (Ageing).
 */
public enum BrewKind implements StringRepresentable {
    MEAD("mead", 2, 6, 0xE3A93B, 20.0F, 48, 96),
    /** From pressed apple juice. A cask softens its fruit and turns it amber; bottles keep it fresh. */
    CIDER("cider", 1, 4, 0xE8D58A, 12.0F, 36, 72),
    /** From wort (boiled crushed malt or grain, with hops and spices): see BeerProfile. Barrel ageing suits it for 4 to 24 days. */
    BEER("beer", 2, 5, 0xD9A441, 10.0F, 24, 40);

    public static final Codec<BrewKind> CODEC = StringRepresentable.fromEnum(BrewKind::values);

    private final String name;
    private final int primaryMinDays;
    private final int primaryFullDays;
    private final int color;
    private final float maxAbv;
    private final int peakDays;
    private final int turnDays;

    BrewKind(String name, int primaryMinDays, int primaryFullDays, int color, float maxAbv, int peakDays, int turnDays) {
        this.name = name;
        this.primaryMinDays = primaryMinDays;
        this.primaryFullDays = primaryFullDays;
        this.color = color;
        this.maxAbv = maxAbv;
        this.peakDays = peakDays;
        this.turnDays = turnDays;
    }

    /** The strongest cask ageing can take it (ABV %). */
    public float maxAbv() {
        return maxAbv;
    }

    /** Days of ageing (cask days, or bottle days over 4) it keeps improving for; after that it slowly declines. */
    public int peakDays() {
        return peakDays;
    }

    /** Days of ageing after which it has turned (gone off). */
    public int turnDays() {
        return turnDays;
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    public int primaryMinDays() {
        return primaryMinDays;
    }

    public int primaryFullDays() {
        return primaryFullDays;
    }

    public int color() {
        return color;
    }

    /** The colour cask ageing takes it towards (over 24 days), or -1 if it keeps its own (BrewKind: cider ambers). */
    public int caskColor() {
        return this == CIDER ? 0xB8742A : -1;
    }

    /** Whether a cask softens its fruit flavour (a step every 12 days) where bottles keep it (cider). */
    public boolean caskSoftensFruit() {
        return this == CIDER;
    }

    /** What drinking it mainly does (DrinkEffects): mead regenerates, cider quickens, beer strengthens. */
    public net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> baseEffect() {
        return switch (this) {
            case MEAD -> net.minecraft.world.effect.MobEffects.REGENERATION;
            case CIDER -> net.minecraft.world.effect.MobEffects.HASTE;
            case BEER -> net.minecraft.world.effect.MobEffects.STRENGTH;
        };
    }

    public Component displayName() {
        return Component.translatable("brew." + PCReferences.MODID + "." + name);
    }
}
