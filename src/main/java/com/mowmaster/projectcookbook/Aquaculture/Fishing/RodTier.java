package com.mowmaster.projectcookbook.Aquaculture.Fishing;

/**
 * Our fishing rods (TieredRodItem), from bamboo up: a better rod reels a fish in faster, its line takes more strain
 * before it snaps (tension builds slower), lures fish sooner and brings up better catches (luck).
 */
public enum RodTier {
    BAMBOO("bamboo", 96, 0.0090F, 1.00F, 0, 0),
    COPPER("copper", 160, 0.0105F, 0.90F, 20, 0),
    IRON("iron", 256, 0.0120F, 0.80F, 40, 1),
    GOLD("gold", 200, 0.0135F, 0.75F, 60, 2),
    NETHERITE("netherite", 512, 0.0150F, 0.65F, 80, 2);

    private final String name;
    private final int durability;
    private final float reelSpeed;
    private final float tension;
    private final int lureTicks;
    private final int luck;

    RodTier(String name, int durability, float reelSpeed, float tension, int lureTicks, int luck) {
        this.name = name;
        this.durability = durability;
        this.reelSpeed = reelSpeed;
        this.tension = tension;
        this.lureTicks = lureTicks;
        this.luck = luck;
    }

    public String getName() { return name; }
    public int durability() { return durability; }
    /** How far a tick of reeling brings the fish in (progress, 0 to 1). */
    public float reelSpeed() { return reelSpeed; }
    /** How fast the line's tension builds while reeling (lower: a stronger line). */
    public float tension() { return tension; }
    /** Ticks sooner a fish bites. */
    public int lureTicks() { return lureTicks; }
    public int luck() { return luck; }
}
