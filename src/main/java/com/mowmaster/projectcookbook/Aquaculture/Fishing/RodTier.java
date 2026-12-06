package com.mowmaster.projectcookbook.Aquaculture.Fishing;

/**
 * Our fishing rods (TieredRodItem), from bamboo up: a better rod has a bigger catch zone in the reeling minigame
 * (FishFight), fills the catch meter faster while the fish is in it, lures fish sooner and brings up better catches.
 */
public enum RodTier {
    BAMBOO("bamboo", 96, 0.00F, 1.00F, 0, 0),
    COPPER("copper", 160, 0.02F, 1.10F, 20, 0),
    IRON("iron", 256, 0.04F, 1.20F, 40, 1),
    GOLD("gold", 200, 0.06F, 1.30F, 60, 2),
    NETHERITE("netherite", 512, 0.08F, 1.45F, 80, 2);

    private final String name;
    private final int durability;
    private final float zoneBonus;
    private final float catchRate;
    private final int lureTicks;
    private final int luck;

    RodTier(String name, int durability, float zoneBonus, float catchRate, int lureTicks, int luck) {
        this.name = name;
        this.durability = durability;
        this.zoneBonus = zoneBonus;
        this.catchRate = catchRate;
        this.lureTicks = lureTicks;
        this.luck = luck;
    }

    public String getName() { return name; }
    public int durability() { return durability; }
    /** How much bigger the catch zone is (a share of the bar). */
    public float zoneBonus() { return zoneBonus; }
    /** How fast the catch meter fills while the fish is in the zone. */
    public float catchRate() { return catchRate; }
    /** Ticks sooner a fish bites. */
    public int lureTicks() { return lureTicks; }
    public int luck() { return luck; }
}
