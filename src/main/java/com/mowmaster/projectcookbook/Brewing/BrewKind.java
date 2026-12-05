package com.mowmaster.projectcookbook.Brewing;

import com.mojang.serialization.Codec;
import com.mowmaster.projectcookbook.PCReferences;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;

/**
 * What a brew is, from its sugar (BrewSugar): mead from honey (cider, beer and wine come later). Each ferments for its
 * own time: primary fermentation is done enough to move on after primaryMinDays, and has turned all the sugar it can
 * into alcohol by primaryFullDays (stopping sooner leaves a sweeter, weaker drink). Ageing: the strongest a cask can
 * take it, how long it improves, and when it turns (Ageing).
 */
public enum BrewKind implements StringRepresentable {
    MEAD("mead", 2, 6, 0xE3A93B, 20.0F, 48, 96);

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

    public Component displayName() {
        return Component.translatable("brew." + PCReferences.MODID + "." + name);
    }
}
