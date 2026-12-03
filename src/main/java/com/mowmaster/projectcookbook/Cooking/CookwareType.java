package com.mowmaster.projectcookbook.Cooking;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;

/**
 * What's on a burner: a frying pan (up to 4 items, each on its own timer), a cooking pot (a dish from several
 * ingredients) or a stock pot (the same dishes in batches of up to 4: four times the ingredients and liquid for four
 * times the servings, and it holds heat twice as long).
 */
public enum CookwareType implements StringRepresentable {
    PAN("pan", 1, 1, 1.6F, 1.25F),
    POT("pot", 1, 1, 4.5F, 1.5F),
    STOCK_POT("stock_pot", 4, 2, 11.0F, 1.9F);

    public static final Codec<CookwareType> CODEC = StringRepresentable.fromEnum(CookwareType::values);
    public static final int PAN_SLOTS = 4;

    private final String name;
    private final int maxBatch;
    private final int retentionMultiplier;
    private final float foodHeight;
    private final float progressHeight;

    CookwareType(String name, int maxBatch, int retentionMultiplier, float foodHeight, float progressHeight) {
        this.name = name;
        this.maxBatch = maxBatch;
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

    /** How many copies of a pot recipe fit at once. */
    public int maxBatch() {
        return maxBatch;
    }

    public int retentionMultiplier() {
        return retentionMultiplier;
    }

    public int maxIngredients() {
        return PotRecipe.MAX_INGREDIENTS * maxBatch;
    }

    public int maxLiquid() {
        return PotRecipe.MAX_LIQUID * maxBatch;
    }

    /** Height of the food inside, in pixels above the burner (for drawing). */
    public float foodHeight() {
        return foodHeight;
    }

    /** Height of the progress bar above the burner, in blocks. */
    public float progressHeight() {
        return progressHeight;
    }
}
