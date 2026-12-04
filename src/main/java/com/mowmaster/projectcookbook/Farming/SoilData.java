package com.mowmaster.projectcookbook.Farming;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

import java.util.Optional;

/**
 * One block of advanced farmland's soil (tilled with a Cookbook hoe): nitrogen, phosphorus and potassium (0 to 100),
 * the best crop quality its tilling allows (the hoe's quality cap), the last crop harvested from it, how many times in
 * a row that crop has been grown here, and the day of the last harvest.
 */
public record SoilData(int nitrogen, int phosphorus, int potassium, int water, int tilth, Optional<Identifier> lastCrop, int repeats, long lastHarvest) {
    public static final int MAX = 100;
    /** Where untouched soil sits, and what fallow soil recovers to. */
    public static final int NATURAL = 40;
    /** Tilth of farmland tilled before this was tracked, or by anything but a hoe: Poor 3 stars. */
    public static final int DEFAULT_TILTH = 2;

    /** Water in freshly tilled soil (out of 100). */
    public static final int FRESH_WATER = 50;

    public static SoilData fresh(int tilth) {
        return new SoilData(NATURAL, NATURAL, NATURAL, FRESH_WATER, tilth, Optional.empty(), 0, -1L);
    }

    public static final Codec<SoilData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.optionalFieldOf("n", NATURAL).forGetter(SoilData::nitrogen),
            Codec.INT.optionalFieldOf("p", NATURAL).forGetter(SoilData::phosphorus),
            Codec.INT.optionalFieldOf("k", NATURAL).forGetter(SoilData::potassium),
            Codec.INT.optionalFieldOf("water", FRESH_WATER).forGetter(SoilData::water),
            Codec.INT.optionalFieldOf("tilth", DEFAULT_TILTH).forGetter(SoilData::tilth),
            Identifier.CODEC.optionalFieldOf("last_crop").forGetter(SoilData::lastCrop),
            Codec.INT.optionalFieldOf("repeats", 0).forGetter(SoilData::repeats),
            Codec.LONG.optionalFieldOf("last_harvest", -1L).forGetter(SoilData::lastHarvest)
    ).apply(instance, SoilData::new));

    public SoilData {
        nitrogen = Mth.clamp(nitrogen, 0, MAX);
        phosphorus = Mth.clamp(phosphorus, 0, MAX);
        potassium = Mth.clamp(potassium, 0, MAX);
        water = Mth.clamp(water, 0, MAX);
    }

    public SoilData withNutrients(int n, int p, int k) {
        return new SoilData(n, p, k, water, tilth, lastCrop, repeats, lastHarvest);
    }

    public SoilData add(int n, int p, int k) {
        return withNutrients(nitrogen + n, phosphorus + p, potassium + k);
    }

    public SoilData withTilth(int tilth) {
        return new SoilData(nitrogen, phosphorus, potassium, water, tilth, lastCrop, repeats, lastHarvest);
    }

    /** After a harvest: the crop is remembered, and counted if it's the same as last time. */
    public SoilData harvested(Identifier crop, long day) {
        int again = lastCrop.map(crop::equals).orElse(false) ? repeats + 1 : 0;
        return new SoilData(nitrogen, phosphorus, potassium, water, tilth, Optional.of(crop), again, day);
    }

    public SoilData addWater(int amount) {
        return new SoilData(nitrogen, phosphorus, potassium, water + amount, tilth, lastCrop, repeats, lastHarvest);
    }

    /** Whether the soil is already full of every nutrient this would add (nothing to gain). */
    public boolean isFullFor(int n, int p, int k) {
        return (n <= 0 || nitrogen >= MAX) && (p <= 0 || phosphorus >= MAX) && (k <= 0 || potassium >= MAX);
    }

    /** Soil left fallow since its last harvest creeps back toward NATURAL (3 a day for each nutrient below it). */
    public SoilData recovered(long today) {
        if (lastHarvest < 0 || today <= lastHarvest) return this;
        int gain = (int) Math.min(MAX, (today - lastHarvest) * 3);
        return withNutrients(recover(nitrogen, gain), recover(phosphorus, gain), recover(potassium, gain));
    }

    private static int recover(int value, int gain) {
        return value >= NATURAL ? value : Math.min(NATURAL, value + gain);
    }
}
