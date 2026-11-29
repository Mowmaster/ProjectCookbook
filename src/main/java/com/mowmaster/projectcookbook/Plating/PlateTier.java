package com.mowmaster.projectcookbook.Plating;

/**
 * Plate materials, worst to best. Presentation points decide how strong and long the comfort effects
 * (Satiated, Hearty, bonus saturation) from a meal eaten off the plate are. A trencher is a slab of stale bread:
 * no comfort effects, but it can be eaten once the meal is finished.
 */
public enum PlateTier {
    TRENCHER("trencher", 0),
    WOOD("wood", 1),
    TERRACOTTA("terracotta", 2),
    PORCELAIN("porcelain", 3),
    COPPER("copper", 4),
    IRON("iron", 5),
    GOLD("gold", 6),
    NETHERITE("netherite", 7);

    private final String name;
    private final int presentation;

    PlateTier(String name, int presentation) {
        this.name = name;
        this.presentation = presentation;
    }

    public String getName() {
        return name;
    }

    public int presentation() {
        return presentation;
    }

    public boolean isEdible() {
        return this == TRENCHER;
    }
}
