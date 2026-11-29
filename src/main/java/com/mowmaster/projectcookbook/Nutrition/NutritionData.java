package com.mowmaster.projectcookbook.Nutrition;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * A player's nutrition, stored as a player attachment (PCAttachments.NUTRITION), kept through death and synced
 * to that player for the nutrition screen. Change it on the server, then call player.syncData(...).
 */
public class NutritionData {
    public static final int GROUPS = FoodGroup.values().length;

    public static final Codec<float[]> POINTS_CODEC = Codec.FLOAT.listOf().xmap(NutritionData::toArray, NutritionData::toList);

    public static final MapCodec<NutritionData> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            POINTS_CODEC.optionalFieldOf("today", new float[GROUPS]).forGetter(d -> d.today),
            POINTS_CODEC.listOf().optionalFieldOf("history", List.of()).forGetter(d -> d.history),
            Codec.LONG.optionalFieldOf("day", -1L).forGetter(d -> d.day),
            Codec.INT.optionalFieldOf("progress", 0).forGetter(d -> d.progress),
            Codec.INT.optionalFieldOf("streak", 0).forGetter(d -> d.streak),
            Codec.INT.optionalFieldOf("perk", -1).forGetter(d -> d.perk),
            Codec.INT.optionalFieldOf("last_result", DayResult.NONE.ordinal()).forGetter(d -> d.lastResult.ordinal())
    ).apply(instance, NutritionData::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, NutritionData> STREAM_CODEC = ByteBufCodecs.fromCodecWithRegistries(CODEC.codec());

    public enum DayResult { NONE, BALANCED, UNBALANCED, SKIPPED }

    /** Points per group eaten today. */
    private float[] today;
    /** Points per group for previous days, newest first, at most WINDOW_DAYS - 1. */
    private final List<float[]> history;
    /** The day "today" belongs to (overworld clock days); -1 before the first check. */
    private long day;
    /** Bonus health progress in half-days; see NutritionRules. */
    private int progress;
    /** Balanced days in a row. */
    private int streak;
    /** Ordinal of the bulking perk's food group, or -1. */
    private int perk;
    private DayResult lastResult;

    public NutritionData() {
        this(new float[GROUPS], List.of(), -1L, 0, 0, -1, DayResult.NONE.ordinal());
    }

    private NutritionData(float[] today, List<float[]> history, long day, int progress, int streak, int perk, int lastResult) {
        this.today = today.length == GROUPS ? today.clone() : resize(today);
        this.history = new ArrayList<>();
        for (float[] past : history) {
            if (this.history.size() < NutritionRules.WINDOW_DAYS - 1) this.history.add(past.length == GROUPS ? past.clone() : resize(past));
        }
        this.day = day;
        this.progress = progress;
        this.streak = streak;
        this.perk = perk;
        DayResult[] results = DayResult.values();
        this.lastResult = lastResult >= 0 && lastResult < results.length ? results[lastResult] : DayResult.NONE;
    }

    // ---- Reading ----

    public float[] today() { return today.clone(); }
    public long day() { return day; }
    public int progress() { return progress; }
    public int streak() { return streak; }
    public DayResult lastResult() { return lastResult; }

    public int bonusHearts() {
        return progress / NutritionRules.PROGRESS_PER_HEART;
    }

    /** Balanced days still needed for the next heart (0 at the cap). */
    public int daysToNextHeart() {
        if (bonusHearts() >= NutritionRules.MAX_BONUS_HEARTS) return 0;
        int missing = NutritionRules.PROGRESS_PER_HEART - progress % NutritionRules.PROGRESS_PER_HEART;
        return (missing + NutritionRules.PROGRESS_PER_BALANCED_DAY - 1) / NutritionRules.PROGRESS_PER_BALANCED_DAY;
    }

    public @Nullable FoodGroup perk() {
        return perk >= 0 && perk < GROUPS ? FoodGroup.values()[perk] : null;
    }

    /** Points per group over the whole window: today plus the stored previous days. */
    public float[] window() {
        float[] sum = today.clone();
        for (float[] past : history) {
            for (int i = 0; i < GROUPS; i++) sum[i] += past[i];
        }
        return sum;
    }

    // ---- Changing (server) ----

    public void eat(FoodGroups groups, float points) {
        for (var entry : groups.values().entrySet()) {
            today[entry.getKey().ordinal()] += points * entry.getValue();
        }
    }

    public void setDay(long day) {
        this.day = day;
    }

    /**
     * Ends the current day and judges the diet over the window (the finished day plus the stored ones).
     * A day with too little eaten (asleep, away) is skipped: the bonus stays as it is.
     */
    public void endDay(long newDay) {
        float[] finished = today;
        boolean ateEnough = NutritionRules.total(finished) >= NutritionRules.MIN_POINTS_PER_DAY;
        float[] judged = window();

        if (!ateEnough) {
            lastResult = DayResult.SKIPPED;
        } else if (NutritionRules.isBalanced(judged)) {
            lastResult = DayResult.BALANCED;
            streak++;
            progress = Math.min(progress + NutritionRules.PROGRESS_PER_BALANCED_DAY, NutritionRules.MAX_PROGRESS);
        } else {
            lastResult = DayResult.UNBALANCED;
            streak = 0;
            progress = Math.max(progress + NutritionRules.PROGRESS_PER_UNBALANCED_DAY, 0);
        }

        // The perk follows the latest judged diet; a skipped day keeps the current one.
        if (ateEnough) {
            FoodGroup bulk = NutritionRules.bulkGroup(judged);
            perk = bulk == null ? -1 : bulk.ordinal();
        }

        if (ateEnough) {
            history.addFirst(finished);
            while (history.size() > NutritionRules.WINDOW_DAYS - 1) history.removeLast();
        }
        today = new float[GROUPS];
        day = newDay;
    }

    // ---- Helpers ----

    private static float[] resize(float[] points) {
        float[] fixed = new float[GROUPS];
        System.arraycopy(points, 0, fixed, 0, Math.min(points.length, GROUPS));
        return fixed;
    }

    private static float[] toArray(List<Float> list) {
        float[] array = new float[GROUPS];
        for (int i = 0; i < Math.min(list.size(), GROUPS); i++) array[i] = list.get(i);
        return array;
    }

    private static List<Float> toList(float[] array) {
        List<Float> list = new ArrayList<>(array.length);
        for (float f : array) list.add(f);
        return list;
    }
}
