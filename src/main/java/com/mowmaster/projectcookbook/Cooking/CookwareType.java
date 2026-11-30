package com.mowmaster.projectcookbook.Cooking;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;

/** What's on a stove: a frying pan (up to 4 items, each on its own timer) or a cooking pot (a stew from several ingredients). */
public enum CookwareType implements StringRepresentable {
    PAN("pan"),
    POT("pot");

    public static final Codec<CookwareType> CODEC = StringRepresentable.fromEnum(CookwareType::values);
    public static final int PAN_SLOTS = 4;

    private final String name;

    CookwareType(String name) {
        this.name = name;
    }

    @Override
    public String getSerializedName() {
        return name;
    }
}
