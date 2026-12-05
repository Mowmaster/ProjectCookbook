package com.mowmaster.projectcookbook.Brewing;

import com.mojang.serialization.Codec;
import com.mowmaster.projectcookbook.PCReferences;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;

/**
 * How strongly fruit added after primary fermentation flavours a brew, by how long it was left in: from 2 days
 * (crisp, delicate) to 4 or more (intense, lingering).
 */
public enum FruitIntensity implements StringRepresentable {
    CRISP("crisp"), BRIGHT("bright"), BALANCED("balanced"), RICH("rich"), INTENSE("intense");

    public static final Codec<FruitIntensity> CODEC = StringRepresentable.fromEnum(FruitIntensity::values);
    public static final float MIN_DAYS = 2.0F;
    public static final float FULL_DAYS = 4.0F;

    private final String name;

    FruitIntensity(String name) {
        this.name = name;
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    /** The intensity after this many days with the fruit in (null before it's had the 2 days it needs). */
    public static FruitIntensity ofDays(float days) {
        if (days < MIN_DAYS) return null;
        int step = (int) ((days - MIN_DAYS) / ((FULL_DAYS - MIN_DAYS) / 4.0F));
        return values()[Math.min(values().length - 1, step)];
    }

    public Component displayName() {
        return Component.translatable("fruit_intensity." + PCReferences.MODID + "." + name);
    }
}
