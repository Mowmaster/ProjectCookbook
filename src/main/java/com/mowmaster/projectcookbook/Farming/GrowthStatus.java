package com.mowmaster.projectcookbook.Farming;

import com.mowmaster.projectcookbook.PCReferences;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

/** Whether a crop on advanced soil grows, or why not (Soil.growthStatus). */
public enum GrowthStatus {
    GROWING(ChatFormatting.DARK_GREEN),
    GROWN(ChatFormatting.DARK_GREEN),
    TOO_DRY(ChatFormatting.GOLD),
    TOO_WET(ChatFormatting.DARK_AQUA),
    TOO_COLD(ChatFormatting.AQUA),
    TOO_HOT(ChatFormatting.RED),
    STARVING(ChatFormatting.RED);

    private final ChatFormatting color;

    GrowthStatus(ChatFormatting color) {
        this.color = color;
    }

    public boolean grows() {
        return this == GROWING;
    }

    public Component displayName(Object... args) {
        return Component.translatable("soil." + PCReferences.MODID + ".status." + name().toLowerCase(), args).withStyle(color);
    }
}
