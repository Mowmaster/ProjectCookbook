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
 * Frying pans only - sticking and oil (Cooktop):
 * <ul>
 * <li>Food in a pan without oil may stick: a star worse, it burns faster, and it may not come out on the first try.
 *     A bottle of cooking oil lasts this many batches (a batch: from the first food in until the pan is empty):
 *     stone 1, copper 2, iron and netherite 1; gold is non-stick and never needs it.</li>
 * <li>Oil can leave food greasy (a star worse): always from stone, half the time from copper; iron and netherite
 *     start at half the time and get 15% better with each seasoning level.</li>
 * <li>Iron and netherite take seasoning (0 to 5, kept on the pan): a batch cooked with oil seasons it a level, a
 *     batch without takes one away. Seasoning makes food stick less without oil, and oil leave it less greasy. Well
 *     seasoned pans sparkle.</li>
 * </ul>
 */
public enum CookwareMaterial implements StringRepresentable {
    //          heat up  retention  overcook  burn
    STONE(      4,       8,         1.5F,     1.5F),
    COPPER(     5,       20,        1.0F,     0.75F),
    IRON(       12,      30,        0.75F,    0.75F),
    GOLD(       18,      60,        0.5F,     0.5F),
    NETHERITE(  30,      120,       0.25F,    0.25F);

    public static final Codec<CookwareMaterial> CODEC = StringRepresentable.fromEnum(CookwareMaterial::values);
    public static final int MAX_SEASONING = 5;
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

    /** Batches of food one bottle of oil lasts in a pan; 0 for a pan that never needs it. */
    public int oilBatches() {
        return switch (this) {
            case STONE, IRON, NETHERITE -> 1;
            case COPPER -> 2;
            case GOLD -> 0;
        };
    }

    public boolean takesSeasoning() {
        return this == IRON || this == NETHERITE;
    }

    /** Chance food added to an unoiled pan sticks. */
    public float stickChance(int seasoning) {
        return switch (this) {
            case STONE -> 0.75F;
            case COPPER -> 0.5F;
            case IRON, NETHERITE -> Math.max(0.0F, 0.6F - 0.12F * seasoning);
            case GOLD -> 0.0F;
        };
    }

    /** Chance food cooked in oil comes out greasy. */
    public float greasyChance(int seasoning) {
        return switch (this) {
            case STONE -> 1.0F;
            case COPPER -> 0.5F;
            case IRON, NETHERITE -> Math.max(0.0F, 0.5F - 0.15F * seasoning);
            case GOLD -> 0.0F;
        };
    }

    /** Off the burner, food stays as it is (warm, but no more cooking). */
    public boolean holdsFoodOffHeat() {
        return this == NETHERITE;
    }
}
