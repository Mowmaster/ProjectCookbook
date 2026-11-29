package com.mowmaster.projectcookbook.Nutrition;

import com.mojang.serialization.Codec;
import com.mowmaster.projectcookbook.PCReferences;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;

/** The food groups the nutrition system (phase 2) tracks. */
public enum FoodGroup implements StringRepresentable {
    //                    text color               graph color (RGB)
    GRAIN("grain",         ChatFormatting.GOLD,         0xD9A441),
    PROTEIN("protein",     ChatFormatting.RED,          0xC0443A),
    VEGETABLE("vegetable", ChatFormatting.GREEN,        0x5DAA3C),
    FRUIT("fruit",         ChatFormatting.LIGHT_PURPLE, 0xC85FB4),
    DAIRY("dairy",         ChatFormatting.WHITE,        0xEDEAE0),
    SUGAR("sugar",         ChatFormatting.YELLOW,       0xF2D64B);

    public static final Codec<FoodGroup> CODEC = StringRepresentable.fromEnum(FoodGroup::values);

    private final String name;
    private final ChatFormatting color;
    private final int graphColor;

    FoodGroup(String name, ChatFormatting color, int graphColor) {
        this.name = name;
        this.color = color;
        this.graphColor = graphColor;
    }

    /** Opaque ARGB color for the nutrition graph. */
    public int graphColor() {
        return 0xFF000000 | graphColor;
    }

    public Component displayName() {
        return Component.translatable("food_group." + PCReferences.MODID + "." + name).withStyle(color);
    }

    @Override
    public String getSerializedName() {
        return name;
    }
}
