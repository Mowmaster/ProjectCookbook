package com.mowmaster.projectcookbook.Cooking;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;

/**
 * What a pan or pot is made of, and how it handles heat:
 * <ul>
 * <li>heat up: seconds on a Medium burner to go from cold to cooking heat (High heats twice as fast). Food barely
 *     cooks (1/10 speed) until the cookware is warm, and not at all below half warm.</li>
 * <li>retention: seconds to cool from cooking heat to cold off the burner (stock pots twice as long, and twice again
 *     while carried). Iron holds heat longer the longer it has been heated (up to twice).</li>
 * <li>overcook / burn: how fast food goes past done, and past overcooked toward burnt (1 = normal).</li>
 * </ul>
 * Copper overcooks quickly on High; gold and netherite are gentle; netherite can't burn food, and off the burner it
 * keeps food warm without overcooking it.
 *
 * Frying pans only - seasoning (Cooktop): a bottle of cooking oil seasons a pan to its most stars (stone 1, copper 3,
 * iron 5, netherite 9; gold is non-stick, always fully seasoned: infinity). Each batch of food (from the first food
 * into an empty pan until it's empty again) uses up a star. Food added to a pan with no stars may stick (a star worse,
 * it burns faster, and it may not come out on the first try): stone 75%, copper 50%, iron 30%, netherite 10%. Pans that
 * can't reach 4 stars (stone, copper) can leave food greasy (a star worse): stone always, copper half the time. Pans at
 * 4 stars or more, and gold, sparkle.
 */
public enum CookwareMaterial implements StringRepresentable {
    //          heat up  retention  overcook  burn
    STONE(      4,       8,         1.5F,     1.5F),
    COPPER(     5,       20,        1.0F,     0.75F),
    IRON(       12,      30,        0.75F,    0.75F),
    GOLD(       18,      60,        0.5F,     0.5F),
    NETHERITE(  30,      120,       0.25F,    0.25F);

    public static final Codec<CookwareMaterial> CODEC = StringRepresentable.fromEnum(CookwareMaterial::values);
    /** Most seasoning stars any pan holds (netherite). */
    public static final int MAX_SEASONING = 9;
    /** Seasoning from which a pan sparkles. */
    public static final int WELL_SEASONED = 4;

    private final int heatUpSeconds;
    private final int retentionSeconds;
    private final float overcookSpeed;
    private final float burnSpeed;

    CookwareMaterial(int heatUpSeconds, int retentionSeconds, float overcookSpeed, float burnSpeed) {
        this.heatUpSeconds = heatUpSeconds;
        this.retentionSeconds = retentionSeconds;
        this.overcookSpeed = overcookSpeed;
        this.burnSpeed = burnSpeed;
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase();
    }

    public int heatUpTicks() {
        return heatUpSeconds * 20;
    }

    /** Ticks to cool from cooking heat to cold. Iron: up to twice as long after a long time on the heat. */
    public int retentionTicks(int heatedTicks) {
        int ticks = retentionSeconds * 20;
        if (this == IRON) ticks += Math.min(heatedTicks, 20 * 60 * 5) * ticks / (20 * 60 * 5);
        return ticks;
    }

    /** Past done, before overcooked: copper on High overcooks fast. */
    public float overcookSpeed(Heat burner) {
        return this == COPPER && burner == Heat.HIGH ? 1.5F : overcookSpeed;
    }

    public float burnSpeed() {
        return burnSpeed;
    }

    public boolean canBurnFood() {
        return this != NETHERITE;
    }

    /** The most seasoning stars a pan of this can hold (0 for gold: non-stick, always fully seasoned). */
    public int maxSeasoning() {
        return switch (this) {
            case STONE -> 1;
            case COPPER -> 3;
            case IRON -> 5;
            case NETHERITE -> 9;
            case GOLD -> 0;
        };
    }

    public boolean isNonStick() {
        return this == GOLD;
    }

    /** Chance food added to a pan with no seasoning left sticks. */
    public float stickChance() {
        return switch (this) {
            case STONE -> 0.75F;
            case COPPER -> 0.5F;
            case IRON -> 0.3F;
            case NETHERITE -> 0.1F;
            case GOLD -> 0.0F;
        };
    }

    /** Chance seasoned food comes out greasy: only pans that can't reach 4 stars. */
    public float greasyChance() {
        return switch (this) {
            case STONE -> 1.0F;
            case COPPER -> 0.5F;
            default -> 0.0F;
        };
    }

    /** Off the burner, food stays as it is (warm, but no more cooking). */
    public boolean holdsFoodOffHeat() {
        return this == NETHERITE;
    }
}
