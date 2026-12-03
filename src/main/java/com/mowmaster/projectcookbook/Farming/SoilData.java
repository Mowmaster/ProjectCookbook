package com.mowmaster.projectcookbook.Farming;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

import java.util.Optional;

/**
 * One block of farmland's soil: nitrogen, phosphorus and potassium (0 to 100), the best crop quality its tilling
 * allows (the hoe's quality cap when it was tilled), the last crop harvested from it, and the day that was.
 */
public record SoilData(int nitrogen, int phosphorus, int potassium, int tilth, Optional<Identifier> lastCrop, long lastHarvest) {
    public static final int MAX = 100;
    /** Where untouched soil sits, and what fallow soil recovers to. */
    public static final int NATURAL = 40;
    /** Tilth of farmland tilled before this was tracked, or by anything but a hoe: Poor 3 stars. */
    public static final int DEFAULT_TILTH = 2;

    public static final SoilData FRESH = new SoilData(NATURAL, NATURAL, NATURAL, DEFAULT_TILTH, Optional.empty(), -1L);

    public static final Codec<SoilData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.optionalFieldOf("n", NATURAL).forGetter(SoilData::nitrogen),
            Codec.INT.optionalFieldOf("p", NATURAL).forGetter(SoilData::phosphorus),
            Codec.INT.optionalFieldOf("k", NATURAL).forGetter(SoilData::potassium),
            Codec.INT.optionalFieldOf("tilth", DEFAULT_TILTH).forGetter(SoilData::tilth),
            Identifier.CODEC.optionalFieldOf("last_crop").forGetter(SoilData::lastCrop),
            Codec.LONG.optionalFieldOf("last_harvest", -1L).forGetter(SoilData::lastHarvest)
    ).apply(instance, SoilData::new));

    public SoilData {
        nitrogen = Mth.clamp(nitrogen, 0, MAX);
        phosphorus = Mth.clamp(phosphorus, 0, MAX);
        potassium = Mth.clamp(potassium, 0, MAX);
    }

    public SoilData withNutrients(int n, int p, int k) {
        return new SoilData(n, p, k, tilth, lastCrop, lastHarvest);
    }

    public SoilData add(int n, int p, int k) {
        return withNutrients(nitrogen + n, phosphorus + p, potassium + k);
    }

    public SoilData withTilth(int tilth) {
        return new SoilData(nitrogen, phosphorus, potassium, tilth, lastCrop, lastHarvest);
    }

    public SoilData harvested(Identifier crop, long day) {
        return new SoilData(nitrogen, phosphorus, potassium, tilth, Optional.of(crop), day);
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
