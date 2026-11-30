package com.mowmaster.projectcookbook.Cooking;

import com.mowmaster.projectcookbook.PCReferences;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;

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

    // ---- Progress nodes ----

    public static final int NODES = 6;
    private static final int COOKING_COLOR = 0xFFD84A;
    private static final int PERFECT_COLOR = 0x55E055;
    private static final int OVERCOOKED_COLOR = 0xC85A00;
    private static final int BURNT_COLOR = 0x1A1A1A;
    private static final int EMPTY_COLOR = 0x555555;

    /**
     * A row of nodes for cooking progress (progress / cook time): yellow nodes fill while cooking, all green when
     * perfect, then green turns dark orange node by node while overcooking, then dark orange turns black while
     * burning, until it catches fire.
     */
    public static Component progressNodes(float ratio) {
        int[] colors = new int[NODES];
        if (ratio < 1.0F) {
            int filled = Math.round(ratio * NODES);
            for (int i = 0; i < NODES; i++) colors[i] = i < filled ? COOKING_COLOR : EMPTY_COLOR;
        } else if (ratio < PERFECT_UNTIL) {
            java.util.Arrays.fill(colors, PERFECT_COLOR);
        } else if (ratio < OVERCOOKED_UNTIL) {
            int turned = Math.round((ratio - PERFECT_UNTIL) / (OVERCOOKED_UNTIL - PERFECT_UNTIL) * NODES);
            for (int i = 0; i < NODES; i++) colors[i] = i < turned ? OVERCOOKED_COLOR : PERFECT_COLOR;
        } else {
            int turned = Math.round(Math.min((ratio - OVERCOOKED_UNTIL) / (FIRE_AT - OVERCOOKED_UNTIL), 1.0F) * NODES);
            for (int i = 0; i < NODES; i++) colors[i] = i < turned ? BURNT_COLOR : OVERCOOKED_COLOR;
        }
        MutableComponent nodes = Component.empty();
        for (int color : colors) nodes.append(Component.literal("■").withStyle(Style.EMPTY.withColor(color)));
        return nodes;
    }

    public int qualityChange() {
        return qualityChange;
    }

    public Component displayName() {
        return Component.translatable("doneness." + PCReferences.MODID + "." + name().toLowerCase()).withStyle(color);
    }
}
