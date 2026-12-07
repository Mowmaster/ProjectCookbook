package com.mowmaster.projectcookbook.Smoking;

import com.mowmaster.projectcookbook.Cooking.Heat;
import com.mowmaster.projectcookbook.PCReferences;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.StringRepresentable;

/**
 * How hot smoke is where it hangs. It comes off a smoker firebox as hot as the fire (a Warm fire gives cold smoke) and
 * cools a step every FALLOFF blocks it spreads, so a big smokehouse is hot by the firebox and cold at the far end.
 * <ul>
 * <li>Cold: smokes cheese (and gives meat too much smoke without cooking it through).</li>
 * <li>Low, Medium, High: hot smoking, faster the hotter, but meat left too long dries out, and cheese melts.</li>
 * </ul>
 */
public enum SmokeHeat implements StringRepresentable {
    COLD("cold", ChatFormatting.AQUA),
    LOW("low", ChatFormatting.GOLD),
    MEDIUM("medium", ChatFormatting.RED),
    HIGH("high", ChatFormatting.DARK_RED);

    /** Blocks of spreading for smoke to cool a step. */
    public static final int FALLOFF = 4;

    private final String name;
    private final ChatFormatting color;

    SmokeHeat(String name, ChatFormatting color) {
        this.name = name;
        this.color = color;
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    /** The smoke a running fire gives off: Warm cold, then Low, Medium, High. Null if it isn't burning yet. */
    public static SmokeHeat ofFire(Heat heat) {
        return switch (heat) {
            case WARM -> COLD;
            case LOW -> LOW;
            case MEDIUM -> MEDIUM;
            case HIGH -> HIGH;
            default -> null;
        };
    }

    /** As hot as smoke from this fire is after spreading this many blocks. */
    public SmokeHeat cooledBy(int distance) {
        return values()[Math.max(0, ordinal() - Math.max(0, distance - 1) / FALLOFF)];
    }

    /** One step toward another heat (smoke warms and cools slowly). */
    public SmokeHeat toward(SmokeHeat target) {
        if (target.ordinal() > ordinal()) return values()[ordinal() + 1];
        if (target.ordinal() < ordinal()) return values()[ordinal() - 1];
        return this;
    }

    public MutableComponent displayName() {
        return Component.translatable("smoke_heat." + PCReferences.MODID + "." + name).withStyle(color);
    }
}
