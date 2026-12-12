package com.mowmaster.projectcookbook.Farming;

import com.mojang.serialization.Codec;
import com.mowmaster.projectcookbook.PCReferences;
import net.minecraft.resources.Identifier;
import net.minecraft.util.StringRepresentable;

/** What a compost bin layer mostly gives the soil, and the texture its layer shows. */
public enum CompostElement implements StringRepresentable {
    NITROGEN("nitrogen"),
    PHOSPHORUS("phosphorus"),
    POTASSIUM("potassium");

    public static final Codec<CompostElement> CODEC = StringRepresentable.fromEnum(CompostElement::values);

    private final String name;

    CompostElement(String name) {
        this.name = name;
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    /** Its colour wherever it's named or shown as a number: nitrogen blue, phosphorus gold, potassium purple. */
    public net.minecraft.ChatFormatting color() {
        return switch (this) {
            case NITROGEN -> net.minecraft.ChatFormatting.BLUE;
            case PHOSPHORUS -> net.minecraft.ChatFormatting.GOLD;
            case POTASSIUM -> net.minecraft.ChatFormatting.LIGHT_PURPLE;
        };
    }

    /** The texture of a layer of this (also used as entity textures by the bin's renderer). */
    public Identifier texture() {
        return Identifier.fromNamespaceAndPath(PCReferences.MODID, "textures/block/compost_" + name + ".png");
    }

    public static Identifier mixedTexture() {
        return Identifier.fromNamespaceAndPath(PCReferences.MODID, "textures/block/compost_mixed.png");
    }
}
