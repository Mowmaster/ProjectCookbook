package com.mowmaster.projectcookbook.Cooking;

import com.mowmaster.projectcookbook.PCReferences;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.StringRepresentable;

/**
 * How hot a stove (or a burner, oven or warmer it heats) is running, and what that means for cooking speed and fuel use,
 * both relative to Medium (the old normal speed).
 * <ul>
 * <li>Transition: heating up (fuel just added to a cold stove) or cooling down (out of fuel, or switched off). Cooks at
 *     1/8 speed; warm food in a warmer loses warmth.</li>
 * <li>Warm: 1/4 speed. A warmer box keeps food warm instead of cooking it.</li>
 * <li>Low: half speed, half the fuel. Medium: normal. High: twice as fast, twice the fuel.</li>
 * </ul>
 */
public enum Heat implements StringRepresentable {
    COLD("cold", 0.0F, 0.0F, ChatFormatting.DARK_GRAY),
    TRANSITION("transition", 0.125F, 0.25F, ChatFormatting.GRAY),
    WARM("warm", 0.25F, 0.25F, ChatFormatting.YELLOW),
    LOW("low", 0.5F, 0.5F, ChatFormatting.GOLD),
    MEDIUM("medium", 1.0F, 1.0F, ChatFormatting.RED),
    HIGH("high", 2.0F, 2.0F, ChatFormatting.DARK_RED);

    private final String name;
    private final float cookSpeed;
    private final float fuelUse;
    private final ChatFormatting color;

    Heat(String name, float cookSpeed, float fuelUse, ChatFormatting color) {
        this.name = name;
        this.cookSpeed = cookSpeed;
        this.fuelUse = fuelUse;
        this.color = color;
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    /** Cooking speed compared with Medium. */
    public float cookSpeed() {
        return cookSpeed;
    }

    /** Fuel burnt per tick (Medium burns one tick of fuel per tick). */
    public float fuelUse() {
        return fuelUse;
    }

    public boolean isOn() {
        return cookSpeed > 0;
    }

    /** A running heat (Warm to High), not off and not heating up or cooling down. */
    public boolean isRunning() {
        return ordinal() >= WARM.ordinal();
    }

    /** Some steps cooler, but never below Warm (a range's far burners). Off and transition stay as they are. */
    public Heat lower(int steps) {
        if (!isRunning() || steps <= 0) return this;
        return values()[Math.max(WARM.ordinal(), ordinal() - steps)];
    }

    /** A wood/coal stove's heat from how full its firebox is: 4 quarters High, 3 Medium, 2 Low, 1 Warm. */
    public static Heat ofFuelQuarter(int quarter) {
        return switch (quarter) {
            case 4 -> HIGH;
            case 3 -> MEDIUM;
            case 2 -> LOW;
            case 1 -> WARM;
            default -> COLD;
        };
    }

    public MutableComponent displayName() {
        return Component.translatable("heat." + PCReferences.MODID + "." + name).withStyle(color);
    }
}
