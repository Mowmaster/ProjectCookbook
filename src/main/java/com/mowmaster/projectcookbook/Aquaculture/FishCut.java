package com.mowmaster.projectcookbook.Aquaculture;

/**
 * The cuts a fish gives on the meat hook (Butchery: projectcookbook:carcasses): two bellies, two backs (fillets) and
 * two tails, a head and caviar. Bellies, fillets and tails cook; heads go in soup; caviar is eaten as it is.
 */
public enum FishCut {
    BELLY("belly", 2, 0.2F, 6, 0.8F),
    FILLET("fillet", 2, 0.2F, 6, 0.8F),
    TAIL("tail", 1, 0.1F, 4, 0.6F),
    HEAD("head", 1, 0.1F, 0, 0.0F),
    CAVIAR("caviar", 2, 0.5F, 0, 0.0F);

    private final String name;
    private final int nutrition;
    private final float saturation;
    private final int cookedNutrition;
    private final float cookedSaturation;

    FishCut(String name, int nutrition, float saturation, int cookedNutrition, float cookedSaturation) {
        this.name = name;
        this.nutrition = nutrition;
        this.saturation = saturation;
        this.cookedNutrition = cookedNutrition;
        this.cookedSaturation = cookedSaturation;
    }

    public String getName() {
        return name;
    }

    public int nutrition() {
        return nutrition;
    }

    public float saturation() {
        return saturation;
    }

    /** Whether it cooks (bellies, fillets, tails). */
    public boolean cooks() {
        return cookedNutrition > 0;
    }

    public int cookedNutrition() {
        return cookedNutrition;
    }

    public float cookedSaturation() {
        return cookedSaturation;
    }
}
