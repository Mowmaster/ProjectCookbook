package com.mowmaster.projectcookbook.Cooking;

import com.mowmaster.projectcookbook.PCReferences;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;

/**
 * How far along food on the stove is, from cooking progress against the recipe's cook time:
 * cooking until done, then a perfect window (+1 quality star), then overcooking (-1 star), then burnt.
 * Food with a CookPreference (steaks, chops) cooks by degrees: Rare from half its cook time, Medium from three quarters,
 * then Well Done (the perfect window); the stars it gains depend on its preferred degree (CookPreference).
 * Left burnt on a lit burner, it catches fire (see Cooktop; poor stoves sooner, StoveTier).
 */
public enum Doneness {
    COOKING(ChatFormatting.YELLOW, 0),
    RARE(ChatFormatting.RED, 0),
    MEDIUM(ChatFormatting.LIGHT_PURPLE, 0),
    PERFECT(ChatFormatting.GREEN, 1),
    OVERCOOKED(ChatFormatting.GOLD, -1),
    BURNT(ChatFormatting.DARK_RED, 0);

    /** Perfect from 100% to 135% of the cook time, overcooked to 175%, burnt after; fire at 250%. */
    public static final float PERFECT_UNTIL = 1.35F;
    public static final float OVERCOOKED_UNTIL = 1.75F;
    public static final float FIRE_AT = 2.5F;
    /** Food cooked by degrees: rare from half the cook time, medium from three quarters. */
    public static final float RARE_FROM = 0.5F;
    public static final float MEDIUM_FROM = 0.75F;

    private final ChatFormatting color;
    private final int qualityChange;

    Doneness(ChatFormatting color, int qualityChange) {
        this.color = color;
        this.qualityChange = qualityChange;
    }

    public static Doneness of(float progress, int cookTicks) {
        return of(progress, cookTicks, false);
    }

    /** byDegrees: food with a CookPreference, which is rare, then medium, before it's done. */
    public static Doneness of(float progress, int cookTicks, boolean byDegrees) {
        float ratio = cookTicks <= 0 ? 0 : progress / cookTicks;
        if (ratio < 1.0F) {
            if (!byDegrees || ratio < RARE_FROM) return COOKING;
            return ratio < MEDIUM_FROM ? RARE : MEDIUM;
        }
        if (ratio < PERFECT_UNTIL) return PERFECT;
        if (ratio < OVERCOOKED_UNTIL) return OVERCOOKED;
        return BURNT;
    }

    public static boolean onFire(float progress, int cookTicks, float fireAt) {
        return cookTicks > 0 && progress >= cookTicks * fireAt;
    }

    // ---- Progress nodes ----

    public static final int NODES = 6;
    private static final int COOKING_COLOR = 0xFFD84A;
    private static final int PERFECT_COLOR = 0x55E055;
    private static final int OVERCOOKED_COLOR = 0xC85A00;
    private static final int BURNT_COLOR = 0x1A1A1A;
    private static final int EMPTY_COLOR = 0x555555;

    /**
     * A row of nodes for cooking progress (progress / cook time), each stage counting down to the next:
     * yellow nodes fill while cooking; once perfect they're green and turn dark orange node by node as it nears
     * overcooking; once overcooked they turn black node by node as it nears burning; burnt is all black.
     */
    public static Component progressNodes(float ratio) {
        int[] colors = new int[NODES];
        if (ratio < 1.0F) {
            int filled = Math.round(ratio * NODES);
            for (int i = 0; i < NODES; i++) colors[i] = i < filled ? COOKING_COLOR : EMPTY_COLOR;
        } else if (ratio < PERFECT_UNTIL) {
            // Perfect: counting down to overcooked
            int turned = (int) ((ratio - 1.0F) / (PERFECT_UNTIL - 1.0F) * NODES);
            for (int i = 0; i < NODES; i++) colors[i] = i < turned ? OVERCOOKED_COLOR : PERFECT_COLOR;
        } else if (ratio < OVERCOOKED_UNTIL) {
            // Overcooked: counting down to burnt
            int turned = (int) ((ratio - PERFECT_UNTIL) / (OVERCOOKED_UNTIL - PERFECT_UNTIL) * NODES);
            for (int i = 0; i < NODES; i++) colors[i] = i < turned ? BURNT_COLOR : OVERCOOKED_COLOR;
        } else {
            // Burnt: no countdown to the fire
            java.util.Arrays.fill(colors, BURNT_COLOR);
        }
        MutableComponent nodes = Component.empty();
        for (int color : colors) nodes.append(Component.literal("■").withStyle(Style.EMPTY.withColor(color)));
        return nodes;
    }

    /** Cooking or baking experience for taking food out at this doneness (raw and burnt teach nothing). */
    public int skillXp() {
        return switch (this) {
            case COOKING, BURNT -> 0;
            case RARE, MEDIUM -> 3;
            case PERFECT -> 4;
            case OVERCOOKED -> 2;
        };
    }

    public int qualityChange() {
        return qualityChange;
    }

    public Component displayName() {
        return Component.translatable("doneness." + PCReferences.MODID + "." + name().toLowerCase()).withStyle(color);
    }

    /** For food cooked by degrees: "Rare", "Medium", "Well Done", the preferred one marked with a star. */
    public Component displayName(@org.jspecify.annotations.Nullable CookPreference preference) {
        if (preference == null || CookPreference.Degree.of(this) == null) return displayName();
        String name = this == PERFECT ? "well_done" : name().toLowerCase();
        MutableComponent text = Component.translatable("doneness." + PCReferences.MODID + "." + name).withStyle(color);
        if (preference.prefers(this)) text.append(Component.literal(" ★").withStyle(ChatFormatting.YELLOW));
        return text;
    }
}
