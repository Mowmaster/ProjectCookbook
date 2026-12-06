package com.mowmaster.projectcookbook.Fermenting;

import com.mojang.serialization.Codec;
import com.mowmaster.projectcookbook.Brewing.BrewKind;
import com.mowmaster.projectcookbook.PCReferences;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;
import org.jspecify.annotations.Nullable;

/**
 * What a vinegar is, from the brew it soured from (VinegarBatch): red and white wine vinegar, cider vinegar, malt
 * vinegar (beer), honey vinegar (mead) and fruit vinegar (fruit wine). Balsamic is red wine vinegar left to rest in a
 * clay jar until it's thick, dark and sweet.
 */
public enum VinegarKind implements StringRepresentable {
    RED_WINE("red_wine", 0x8C2A2E),
    WHITE_WINE("white_wine", 0xE4D9A0),
    CIDER("cider", 0xD9B45A),
    MALT("malt", 0x8A5A2B),
    HONEY("honey", 0xE0A83C),
    FRUIT("fruit", 0xB0405E),
    BALSAMIC("balsamic", 0x3B1A12);

    public static final Codec<VinegarKind> CODEC = StringRepresentable.fromEnum(VinegarKind::values);

    private final String name;
    private final int color;

    VinegarKind(String name, int color) {
        this.name = name;
        this.color = color;
    }

    /** The vinegar a brew sours into, or null for one that can't (spirits are too strong for it). */
    public static @Nullable VinegarKind from(BrewKind brew) {
        return switch (brew) {
            case RED_WINE -> RED_WINE;
            case WHITE_WINE -> WHITE_WINE;
            case CIDER -> CIDER;
            case BEER -> MALT;
            case MEAD -> HONEY;
            case FRUIT_WINE -> FRUIT;
            default -> null;
        };
    }

    public int color() {
        return color;
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    public Component displayName() {
        return Component.translatable("vinegar." + PCReferences.MODID + "." + name);
    }
}
