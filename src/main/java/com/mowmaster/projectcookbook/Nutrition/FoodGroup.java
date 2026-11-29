package com.mowmaster.projectcookbook.Nutrition;

import com.mojang.serialization.Codec;
import com.mowmaster.projectcookbook.PCReferences;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;

/** The food groups the nutrition system (phase 2) tracks. */
public enum FoodGroup implements StringRepresentable {
    GRAIN("grain", ChatFormatting.GOLD),
    PROTEIN("protein", ChatFormatting.RED),
    VEGETABLE("vegetable", ChatFormatting.GREEN),
    FRUIT("fruit", ChatFormatting.LIGHT_PURPLE),
    DAIRY("dairy", ChatFormatting.WHITE),
    SUGAR("sugar", ChatFormatting.YELLOW);

    public static final Codec<FoodGroup> CODEC = StringRepresentable.fromEnum(FoodGroup::values);

    private final String name;
    private final ChatFormatting color;

    FoodGroup(String name, ChatFormatting color) {
        this.name = name;
        this.color = color;
    }

    public Component displayName() {
        return Component.translatable("food_group." + PCReferences.MODID + "." + name).withStyle(color);
    }

    @Override
    public String getSerializedName() {
        return name;
    }
}
