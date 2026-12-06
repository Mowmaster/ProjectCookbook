package com.mowmaster.projectcookbook.Brewing;

/** Drinking glasses: how much each holds (mB), and whether it can be iced (snow in it: just for looks). */
public enum GlassType {
    WINE_WHITE("glass_wine_white", 50, false),
    WINE_RED("glass_wine_red", 50, false),
    ROCKS("glass_rocks", 50, true),
    HIGHBALL("glass_highball", 100, true);

    private final String name;
    private final int capacity;
    private final boolean iceable;

    GlassType(String name, int capacity, boolean iceable) {
        this.name = name;
        this.capacity = capacity;
        this.iceable = iceable;
    }

    public String getName() {
        return name;
    }

    public int capacity() {
        return capacity;
    }

    public boolean iceable() {
        return iceable;
    }
}
