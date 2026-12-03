package com.mowmaster.projectcookbook.Cooking;

import net.minecraft.util.StringRepresentable;

/**
 * The heat dial on fine and exquisite stoves. Pointing left is off (as placed), up is High, right Medium, down Low;
 * each click turns it a quarter clockwise.
 */
public enum StoveDial implements StringRepresentable {
    OFF("off", Heat.COLD),
    HIGH("high", Heat.HIGH),
    MEDIUM("medium", Heat.MEDIUM),
    LOW("low", Heat.LOW);

    private final String name;
    private final Heat heat;

    StoveDial(String name, Heat heat) {
        this.name = name;
        this.heat = heat;
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    public Heat heat() {
        return heat;
    }

    public StoveDial next() {
        return values()[(ordinal() + 1) % values().length];
    }
}
