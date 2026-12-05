package com.mowmaster.projectcookbook.Brewing;

import com.mojang.serialization.Codec;
import com.mowmaster.projectcookbook.PCReferences;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;

/**
 * What a brew is, from its sugar (BrewSugar): mead from honey (cider, beer and wine come later). Each ferments for its
 * own time: primary fermentation is done enough to move on after primaryMinDays, and has turned all the sugar it can
 * into alcohol by primaryFullDays (stopping sooner leaves a sweeter, weaker drink).
 */
public enum BrewKind implements StringRepresentable {
    MEAD("mead", 2, 6, 0xE3A93B);

    public static final Codec<BrewKind> CODEC = StringRepresentable.fromEnum(BrewKind::values);

    private final String name;
    private final int primaryMinDays;
    private final int primaryFullDays;
    private final int color;

    BrewKind(String name, int primaryMinDays, int primaryFullDays, int color) {
        this.name = name;
        this.primaryMinDays = primaryMinDays;
        this.primaryFullDays = primaryFullDays;
        this.color = color;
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
