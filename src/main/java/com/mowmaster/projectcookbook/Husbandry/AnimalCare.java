package com.mowmaster.projectcookbook.Husbandry;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.mowmaster.projectcookbook.Quality.QualityTier;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.Mth;

/**
 * How well a farm animal is looked after (an attachment, PCAttachments.ANIMAL_CARE), from 0 to 100, and what's been
 * done for it today. Checked once a day: fed (more for better feed), brushed, and not crowded raise it; going hungry
 * and crowding lower it. Care sets the quality of what the animal gives: carcass, milk, eggs.
 */
public class AnimalCare {
    public static final int MAX = 100;
    public static final int START = 30;
    /** The best product quality care alone reaches (Fine 3 stars); other improvements can go further later. */
    public static final int MAX_QUALITY = QualityTier.FINE.lastLevel();

    public static final int FED = 10;
    public static final int PER_FEED_STAR = 2;
    public static final int BRUSHED = 5;
    public static final int HUNGRY = -15;
    public static final int CROWDED = -10;

    public static final MapCodec<AnimalCare> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.INT.optionalFieldOf("care", START).forGetter(c -> c.care),
            Codec.LONG.optionalFieldOf("day", -1L).forGetter(c -> c.day),
            Codec.BOOL.optionalFieldOf("fed", false).forGetter(c -> c.fed),
            Codec.INT.optionalFieldOf("feed_level", 0).forGetter(c -> c.feedLevel),
            Codec.BOOL.optionalFieldOf("brushed", false).forGetter(c -> c.brushed),
            Codec.BOOL.optionalFieldOf("crowded", false).forGetter(c -> c.crowded)
    ).apply(instance, AnimalCare::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, AnimalCare> STREAM_CODEC = ByteBufCodecs.fromCodecWithRegistries(CODEC.codec());

    private int care;
    private long day;
    private boolean fed;
    private int feedLevel;
    private boolean brushed;
    private boolean crowded;

    public AnimalCare() {
        this(START, -1L, false, 0, false, false);
    }

    private AnimalCare(int care, long day, boolean fed, int feedLevel, boolean brushed, boolean crowded) {
        this.care = Mth.clamp(care, 0, MAX);
        this.day = day;
        this.fed = fed;
        this.feedLevel = feedLevel;
        this.brushed = brushed;
        this.crowded = crowded;
    }

    public int care() { return care; }
    public long day() { return day; }
    public boolean fedToday() { return fed; }
    public boolean brushedToday() { return brushed; }
    public boolean crowded() { return crowded; }

    /** Product quality level from care: 0 (Poor 1 star) at no care up to MAX_QUALITY at full care. */
    public int qualityLevel() {
        return Math.round((float) care * MAX_QUALITY / MAX);
    }

    public void setCare(int care) {
        this.care = Mth.clamp(care, 0, MAX);
    }

    public void setDay(long day) {
        this.day = day;
    }

    public void setCrowded(boolean crowded) {
        this.crowded = crowded;
    }

    public void feed(int qualityLevel) {
        fed = true;
        feedLevel = Math.max(feedLevel, qualityLevel);
    }

    public void brush() {
        brushed = true;
    }

    /** Ends the day: care goes up or down for what happened, then today starts fresh. */
    public void endDay(long newDay) {
        int change = fed ? FED + PER_FEED_STAR * feedLevel : HUNGRY;
        if (brushed) change += BRUSHED;
        if (crowded) change += CROWDED;
        setCare(care + change);
        fed = false;
        feedLevel = 0;
        brushed = false;
        day = newDay;
    }
}
