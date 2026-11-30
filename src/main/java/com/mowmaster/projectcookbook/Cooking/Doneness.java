package com.mowmaster.projectcookbook.Cooking;

import com.mowmaster.projectcookbook.PCReferences;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

/**
 * How far along food on the stove is, from cooking progress against the recipe's cook time:
 * cooking until done, then a perfect window (+1 quality star), then overcooking (-1 star), then burnt.
 * Left burnt on a lit stove, it catches fire (see StoveBlockEntity).
 */
public enum Doneness {
    COOKING(ChatFormatting.YELLOW, 0),
    PERFECT(ChatFormatting.GREEN, 1),
    OVERCOOKED(ChatFormatting.GOLD, -1),
    BURNT(ChatFormatting.DARK_RED, 0);

    /** Perfect from 100% to 135% of the cook time, overcooked to 175%, burnt after; fire at 250%. */
    public static final float PERFECT_UNTIL = 1.35F;
    public static final float OVERCOOKED_UNTIL = 1.75F;
    public static final float FIRE_AT = 2.5F;

    private final ChatFormatting color;
    private final int qualityChange;

    Doneness(ChatFormatting color, int qualityChange) {
        this.color = color;
        this.qualityChange = qualityChange;
    }

    public static Doneness of(int progress, int cookTicks) {
        float ratio = cookTicks <= 0 ? 0 : (float) progress / cookTicks;
        if (ratio < 1.0F) return COOKING;
        if (ratio < PERFECT_UNTIL) return PERFECT;
        if (ratio < OVERCOOKED_UNTIL) return OVERCOOKED;
        return BURNT;
    }

    public static boolean onFire(int progress, int cookTicks) {
        return cookTicks > 0 && progress >= cookTicks * FIRE_AT;
    }

    public int qualityChange() {
        return qualityChange;
    }

    public Component displayName() {
        return Component.translatable("doneness." + PCReferences.MODID + "." + name().toLowerCase()).withStyle(color);
    }
}
