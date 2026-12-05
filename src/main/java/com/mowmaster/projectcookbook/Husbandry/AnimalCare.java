package com.mowmaster.projectcookbook.Husbandry;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.mowmaster.projectcookbook.Quality.QualityTier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * How well a farm animal is looked after (an attachment, PCAttachments.ANIMAL_CARE), from 0 to 100, and what's
 * happened to it today. Checked once a day:
 * <ul>
 * <li>Fed (more for better feed) and brushed raise care; going hungry lowers it.</li>
 * <li>Stress lowers it: crowding, being out in rain, snow or storms with no roof, and predators or monsters close
 *     by or in sight. A calm day raises it a little.</li>
 * <li>Pasture: how far it wandered from where it was at the last check. Kept in a tiny pen lowers care; free range
 *     raises it.</li>
 * <li>Fattening: a fattening feed (FatteningFeed) given to a grown animal with care of at least FATTEN_MIN_CARE, on
 *     days in a row, alongside its normal feed, makes it fatter (more cuts of meat). Fattening feed without normal
 *     feed (an unbalanced diet), or once it's as fat as it gets, is bad for it.</li>
 * <li>Genetics, 0 to 100, set at birth from its parents: inbreeding lowers it, crossbreeding different breeds raises
 *     it. Good genes add quality, bad genes take it away.</li>
 * </ul>
 * Care (and genetics) set the quality of what the animal gives: carcass, milk, eggs.
 *
 * Only tagged animals (an Animal Tag on the ear, or born to two tagged parents) are looked after this way; animals
 * in the wild, and farm animals a player leaves untagged, behave as in vanilla.
 */
public class AnimalCare {
    public static final int MAX = 100;
    public static final int START = 30;
    /** The best product quality care alone reaches (Fine 3 stars); good genes and a clean kill go further. */
    public static final int MAX_QUALITY = QualityTier.FINE.lastLevel();

    public static final int FED = 10;
    public static final int PER_FEED_STAR = 2;
    public static final int BRUSHED = 5;
    public static final int HUNGRY = -15;
    public static final int CROWDED = -10;

    // Fattening
    public static final int FATTEN_MIN_CARE = 50;
    public static final int MAX_FATNESS = 3;
    public static final int FATTEN_DAYS = 3;
    public static final int UNBALANCED = -5;
    public static final int OVERFED = -8;

    // Stress, counted at every check (HusbandryEvents.CHECK_INTERVAL) through the day
    public static final int STRESS_UNEASY = 20;
    public static final int STRESS_HIGH = 60;
    public static final int UNEASY = -5;
    public static final int STRESSED = -10;
    public static final int CALM_DAY = 2;

    // Pasture: the farthest it wandered (blocks) from where it was at the last daily check
    public static final int CRAMPED_ROAM = 3;
    public static final int FREE_RANGE_ROAM = 10;
    public static final int CRAMPED = -5;
    public static final int FREE_RANGE = 3;
    /**
     * Bees: free range once they've flown this far from their hive (counting height), or made a nectar trip. They're
     * never cramped: a bee working the flowers by its hive is still a busy bee.
     */
    public static final int BEE_FREE_RANGE_ROAM = 5;

    // What's happening right now (flags), for players looking at it
    public static final int NOW_CROWDED = 1;
    public static final int NOW_EXPOSED = 2;
    public static final int NOW_THREATENED = 4;

    /** Genetics not rolled yet (rolled at the first check for animals not born on a farm). */
    public static final int GENES_UNSET = -1;
    public static final int GENES_GOOD = 70;
    public static final int GENES_GREAT = 90;
    public static final int GENES_POOR = 30;

    // Perfect days (everything done, nothing wrong) in a row earn a free pass; a pass turns a day that wasn't perfect
    // into one (no penalties at all). Being hurt is the exception: a day it was hurt is at best HURT, pass or not.
    public static final int DAYS_PER_PASS = 5;
    public static final int MAX_PASSES = 3;
    public static final int PASS_DAY = FED + BRUSHED + CALM_DAY;
    public static final int HURT = -10;
    /** Ticks a day a baby at full care grows twice as fast (2 minutes). */
    public static final int GROWTH_BOOST_TICKS = 20 * 60 * 2;

    /** What's happened today (saved as its own value; reset at the daily check). */
    private record Today(boolean fed, int feedLevel, boolean brushed, boolean fattened, int stress, int roam, boolean hurt, int growthBoost, boolean passUsed) {
        static final Codec<Today> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.BOOL.optionalFieldOf("fed", false).forGetter(Today::fed),
                Codec.INT.optionalFieldOf("feed_level", 0).forGetter(Today::feedLevel),
                Codec.BOOL.optionalFieldOf("brushed", false).forGetter(Today::brushed),
                Codec.BOOL.optionalFieldOf("fattened", false).forGetter(Today::fattened),
                Codec.INT.optionalFieldOf("stress", 0).forGetter(Today::stress),
                Codec.INT.optionalFieldOf("roam", 0).forGetter(Today::roam),
                Codec.BOOL.optionalFieldOf("hurt", false).forGetter(Today::hurt),
                Codec.INT.optionalFieldOf("growth_boost", 0).forGetter(Today::growthBoost),
                Codec.BOOL.optionalFieldOf("pass_used", false).forGetter(Today::passUsed)
        ).apply(instance, Today::new));
        static final Today NONE = new Today(false, 0, false, false, 0, 0, false, 0, false);
    }

    public static final MapCodec<AnimalCare> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.INT.optionalFieldOf("care", START).forGetter(c -> c.care),
            Codec.LONG.optionalFieldOf("day", -1L).forGetter(c -> c.day),
            Codec.INT.optionalFieldOf("now", 0).forGetter(c -> c.now),
            Codec.INT.optionalFieldOf("fatness", 0).forGetter(c -> c.fatness),
            Codec.INT.optionalFieldOf("streak", 0).forGetter(c -> c.streak),
            BlockPos.CODEC.optionalFieldOf("anchor").forGetter(c -> Optional.ofNullable(c.anchor)),
            Codec.INT.optionalFieldOf("genetics", GENES_UNSET).forGetter(c -> c.genetics),
            UUIDUtil.CODEC.listOf().optionalFieldOf("lineage", List.of()).forGetter(c -> c.lineage),
            Codec.INT.optionalFieldOf("last_change", 0).forGetter(c -> c.lastChange),
            Codec.BOOL.optionalFieldOf("tagged", false).forGetter(c -> c.tagged),
            Codec.INT.optionalFieldOf("perfect_days", 0).forGetter(c -> c.perfectDays),
            Codec.INT.optionalFieldOf("passes", 0).forGetter(c -> c.passes),
            Today.CODEC.optionalFieldOf("today", Today.NONE).forGetter(AnimalCare::today)
    ).apply(instance, AnimalCare::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, AnimalCare> STREAM_CODEC = ByteBufCodecs.fromCodecWithRegistries(CODEC.codec());

    private int care;
    private long day;
    private boolean fed;
    private int feedLevel;
    private boolean brushed;
    private int now;
    private int fatness;
    private int streak;
    private boolean fattened;
    private int stress;
    private @Nullable BlockPos anchor;
    private int roam;
    private int genetics;
    /** Its parents (the first two) then grandparents, for spotting inbreeding. Empty for animals not bred on a farm. */
    private List<UUID> lineage;
    /** How much care changed at the last daily check, for players. */
    private int lastChange;
    private boolean tagged;
    /** Perfect days in a row. */
    private int perfectDays;
    /** Free passes saved up. */
    private int passes;
    private boolean hurt;
    /** Ticks of a baby's double growth used today. */
    private int growthBoost;
    /** Whether yesterday was saved by a free pass (for players). */
    private boolean passUsed;

    public AnimalCare() {
        this(START, -1L, 0, 0, 0, Optional.empty(), GENES_UNSET, List.of(), 0, false, 0, 0, Today.NONE);
    }

    private AnimalCare(int care, long day, int now, int fatness, int streak, Optional<BlockPos> anchor, int genetics, List<UUID> lineage,
                       int lastChange, boolean tagged, int perfectDays, int passes, Today today) {
        this.care = Mth.clamp(care, 0, MAX);
        this.day = day;
        this.now = now;
        this.fatness = Mth.clamp(fatness, 0, MAX_FATNESS);
        this.streak = streak;
        this.anchor = anchor.orElse(null);
        this.genetics = genetics;
        this.lineage = List.copyOf(lineage);
        this.lastChange = lastChange;
        this.tagged = tagged;
        this.perfectDays = perfectDays;
        this.passes = Mth.clamp(passes, 0, MAX_PASSES);
        this.fed = today.fed();
        this.feedLevel = today.feedLevel();
        this.brushed = today.brushed();
        this.fattened = today.fattened();
        this.stress = today.stress();
        this.roam = today.roam();
        this.hurt = today.hurt();
        this.growthBoost = today.growthBoost();
        this.passUsed = today.passUsed();
    }

    private Today today() {
        return new Today(fed, feedLevel, brushed, fattened, stress, roam, hurt, growthBoost, passUsed);
    }

    public int perfectDays() { return perfectDays; }
    public int passes() { return passes; }
    public boolean hurtToday() { return hurt; }
    public boolean passUsed() { return passUsed; }
    public int growthBoostLeft() { return Math.max(0, GROWTH_BOOST_TICKS - growthBoost); }

    /** Hurt today: the day can be no better than HURT. */
    public void hurt() {
        hurt = true;
    }

    /** Uses some of today's double growth (babies at full care). Returns false once it's used up. */
    public boolean useGrowthBoost(int ticks) {
        if (care < MAX || growthBoost >= GROWTH_BOOST_TICKS) return false;
        growthBoost += ticks;
        return true;
    }

    public int care() { return care; }
    public long day() { return day; }
    public boolean fedToday() { return fed; }
    public boolean brushedToday() { return brushed; }
    public int now() { return now; }
    public boolean crowded() { return (now & NOW_CROWDED) != 0; }
    public boolean exposed() { return (now & NOW_EXPOSED) != 0; }
    public boolean threatened() { return (now & NOW_THREATENED) != 0; }
    public int fatness() { return fatness; }
    public int fatteningStreak() { return streak; }
    public boolean fattenedToday() { return fattened; }
    public int stress() { return stress; }
    public int roam() { return roam; }
    public boolean hasAnchor() { return anchor != null; }
    public int genetics() { return genetics; }
    public List<UUID> lineage() { return lineage; }
    public int lastChange() { return lastChange; }
    public boolean tagged() { return tagged; }

    /** Tags it: from now on it's looked after (care, products' quality, fattening, genetics). */
    public void tag() {
        tagged = true;
    }

    public List<UUID> parents() {
        return lineage.subList(0, Math.min(2, lineage.size()));
    }

    /** Product quality: 0 (Poor 1 star) at no care up to MAX_QUALITY at full care, then up or down for genetics. */
    public int qualityLevel() {
        return Mth.clamp(Math.round((float) care * MAX_QUALITY / MAX) + geneticsBonus(), QualityTier.MIN_LEVEL, QualityTier.MAX_LEVEL);
    }

    public int geneticsBonus() {
        if (genetics == GENES_UNSET) return 0;
        if (genetics >= GENES_GREAT) return 2;
        if (genetics >= GENES_GOOD) return 1;
        if (genetics <= GENES_POOR) return -1;
        return 0;
    }

    /** Days of fattening in a row it takes to get one level fatter. */
    public static int fattenDays(AnimalTrait trait) {
        return trait == AnimalTrait.THRIFTY ? FATTEN_DAYS - 1 : FATTEN_DAYS;
    }

    public void setCare(int care) {
        this.care = Mth.clamp(care, 0, MAX);
    }

    public void setDay(long day) {
        this.day = day;
    }

    /** Sets what's happening right now; true if that changed. */
    public boolean setNow(int now) {
        if (this.now == now) return false;
        this.now = now;
        return true;
    }

    public void feed(int qualityLevel) {
        fed = true;
        feedLevel = Math.max(feedLevel, qualityLevel);
    }

    public void brush() {
        brushed = true;
    }

    /** A day's fattening feed. Counts at the end of the day if it was also fed normally. */
    public void fatten() {
        fattened = true;
    }

    /** Fattening feed when it's already as fat as it gets: bad for it, and it starts over. */
    public void overfeed() {
        fattened = true;
        streak = 0;
        setCare(care + OVERFED);
    }

    public void addStress(int amount) {
        stress += amount;
    }

    /** Notes how far it is from where it was at the last check; true if that's the farthest yet today. */
    public boolean wander(BlockPos pos) {
        if (anchor == null) {
            anchor = pos.immutable();
            return true;
        }
        int distance = (int) Math.sqrt(Mth.square(pos.getX() - anchor.getX()) + Mth.square(pos.getZ() - anchor.getZ()));
        if (distance <= roam) return false;
        roam = distance;
        return true;
    }

    /** A bee: how far it is from its hive (counting height); true if that's the farthest yet today. */
    public boolean wanderFrom(BlockPos pos, BlockPos home) {
        anchor = home.immutable();
        int distance = (int) Math.sqrt(pos.distSqr(home));
        if (distance <= roam) return false;
        roam = distance;
        return true;
    }

    /** Whether today counts as free range (bees: far enough from the hive, or a nectar trip made). */
    public boolean freeRange(boolean bee) {
        return bee ? roam >= BEE_FREE_RANGE_ROAM || fed : roam >= FREE_RANGE_ROAM;
    }

    /** Whether it's been kept in too small a pen today (never for bees). */
    public boolean cramped(boolean bee) {
        return !bee && anchor != null && roam < CRAMPED_ROAM;
    }

    /** Rolls genetics for an animal that wasn't bred on a farm: average, give or take. */
    public boolean rollGenetics(RandomSource random) {
        if (genetics != GENES_UNSET) return false;
        genetics = 40 + random.nextInt(21);
        return true;
    }

    public void setGenetics(int genetics) {
        this.genetics = Mth.clamp(genetics, 0, 100);
    }

    public void setLineage(List<UUID> lineage) {
        this.lineage = List.copyOf(lineage);
    }

    /** A baby's lineage: its parents, then theirs. */
    public static List<UUID> lineageOf(UUID parentA, AnimalCare careA, UUID parentB, AnimalCare careB) {
        List<UUID> lineage = new ArrayList<>(List.of(parentA, parentB));
        lineage.addAll(careA.parents());
        lineage.addAll(careB.parents());
        return lineage;
    }

    /** Ends the day: care goes up or down for what happened, then today starts fresh. */
    public void endDay(long newDay, AnimalTrait trait, BlockPos pos) {
        endDay(newDay, trait, pos, false);
    }

    /** As endDay, for a bee (its pasture judged from its hive: see BEE_FREE_RANGE_ROAM) or not. */
    public void endDay(long newDay, AnimalTrait trait, BlockPos pos, boolean bee) {
        int change = fed ? FED + PER_FEED_STAR * feedLevel : HUNGRY;
        if (brushed) change += BRUSHED;
        if (crowded()) change += CROWDED;

        // Fattening: days in a row, alongside normal feed
        boolean unbalanced = fattened && !fed;
        if (fattened && fed) {
            if (fatness < MAX_FATNESS && ++streak >= fattenDays(trait)) {
                fatness++;
                streak = 0;
            }
        } else {
            if (unbalanced) change += UNBALANCED;
            streak = 0;
        }

        // Stress through the day
        if (stress >= STRESS_HIGH) change += STRESSED;
        else if (stress >= STRESS_UNEASY) change += UNEASY;
        else if (stress == 0) change += CALM_DAY;

        // Pasture
        boolean cramped = cramped(bee);
        if (anchor != null) {
            if (cramped) change += CRAMPED;
            else if (freeRange(bee)) change += FREE_RANGE;
        }

        // A perfect day: everything done, nothing wrong. Five in a row earn a free pass, which saves a day that wasn't.
        // Hurt is the exception: at best HURT, and no pass is used on it.
        boolean perfect = fed && brushed && stress == 0 && !crowded() && !cramped && !unbalanced && !hurt;
        passUsed = false;
        if (hurt) {
            change = Math.min(change, HURT);
            perfectDays = 0;
        } else if (perfect) {
            if (++perfectDays % DAYS_PER_PASS == 0) passes = Math.min(MAX_PASSES, passes + 1);
        } else if (passes > 0) {
            passes--;
            passUsed = true;
            change = Math.max(change, PASS_DAY);
        } else {
            perfectDays = 0;
        }

        int before = care;
        setCare(care + change);
        lastChange = care - before;
        fed = false;
        feedLevel = 0;
        brushed = false;
        fattened = false;
        stress = 0;
        roam = 0;
        hurt = false;
        growthBoost = 0;
        anchor = pos.immutable();
        day = newDay;
    }
}
