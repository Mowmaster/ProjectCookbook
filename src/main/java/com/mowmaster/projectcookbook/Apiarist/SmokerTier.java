package com.mowmaster.projectcookbook.Apiarist;

/** Smoker tiers: how many puffs of smoke it holds, and how long a puff keeps a hive calm. */
public enum SmokerTier {
    WOODEN("wooden", 8, 20 * 30),
    STONE("stone", 16, 20 * 45),
    COPPER("copper", 24, 20 * 60),
    IRON("iron", 32, 20 * 90),
    GOLD("gold", 24, 20 * 150),
    NETHERITE("netherite", 64, 20 * 180);

    private final String name;
    private final int capacity;
    private final int smokeTicks;

    SmokerTier(String name, int capacity, int smokeTicks) {
        this.name = name;
        this.capacity = capacity;
        this.smokeTicks = smokeTicks;
    }

    public String getName() {
        return name;
    }

    public int capacity() {
        return capacity;
    }

    public int smokeTicks() {
        return smokeTicks;
    }
}
