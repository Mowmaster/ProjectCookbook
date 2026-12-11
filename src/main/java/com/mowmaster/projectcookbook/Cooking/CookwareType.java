package com.mowmaster.projectcookbook.Cooking;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;

/**
 * What's on a burner: a frying pan (an item to a slot, each on its own timer), a cooking pot (a dish from several
 * ingredients and a liquid) or a stock pot (the same dishes in bulk: four times the room in each slot and the liquid,
 * and it holds heat twice as long).
 *
 * Room by material (CookwareMaterial, stone to netherite): 4 slots, one more each tier up (8 for netherite). A slot holds
 * SLOT units (IngredientUnits: a whole ingredient fills it, pantry ingredients are 1 unit each); a stock pot's, four
 * times that. Liquid: a pot holds a bucket, one more from iron and another for netherite; a stock pot four buckets, four
 * more from iron and four more for netherite.
 */
public enum CookwareType implements StringRepresentable {
    PAN("pan", 1, 1, 1.6F, 1.25F),
    POT("pot", 1, 1, 4.5F, 1.5F),
    STOCK_POT("stock_pot", 4, 2, 11.0F, 1.9F);

    public static final Codec<CookwareType> CODEC = StringRepresentable.fromEnum(CookwareType::values);
    /** The most slots any pan or pot has (netherite). */
    public static final int MAX_SLOTS = 8;

    private final String name;
    /** How many times a pot's room it has (a stock pot four). */
    private final int bulk;
    private final int retentionMultiplier;
    private final float foodHeight;
    private final float progressHeight;

    CookwareType(String name, int bulk, int retentionMultiplier, float foodHeight, float progressHeight) {
        this.name = name;
        this.bulk = bulk;
        this.retentionMultiplier = retentionMultiplier;
        this.foodHeight = foodHeight;
        this.progressHeight = progressHeight;
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    public boolean isPot() {
        return this != PAN;
    }

    /** Ingredient slots for a pan or pot of this material: 4, one more each tier up. */
    public int slots(CookwareMaterial material) {
        return Math.min(MAX_SLOTS, 4 + material.ordinal());
    }

    /** Units one slot holds (com.mowmaster.projectcookbook.Cookbook.IngredientUnits). */
    public int slotUnits() {
        return com.mowmaster.projectcookbook.Cookbook.IngredientUnits.SLOT * bulk;
    }

    /** Units of liquid it holds (none in a pan): a bucket, more from iron and more for netherite; a stock pot four times. */
    public int liquidUnits(CookwareMaterial material) {
        if (this == PAN) return 0;
        int buckets = 1 + (material.ordinal() >= CookwareMaterial.IRON.ordinal() ? 1 : 0) + (material == CookwareMaterial.NETHERITE ? 1 : 0);
        return buckets * bulk * PotLiquidSource.BUCKET;
    }

    public int retentionMultiplier() {
        return retentionMultiplier;
    }

    /** Height of the food inside, in pixels above the burner (for drawing). */
    /** A pot's inside, in pixels: its floor, and the top of its walls. */
    public static final float POT_FLOOR = 1.0F;

    public float rimHeight() {
        return switch (this) {
            case PAN -> 1.6F;
            case POT -> 5.0F;
            case STOCK_POT -> 12.0F;
        };
    }

    public float foodHeight() {
        return foodHeight;
    }

    /** Height of the progress bar above the burner, in blocks. */
    public float progressHeight() {
        return progressHeight;
    }
}
