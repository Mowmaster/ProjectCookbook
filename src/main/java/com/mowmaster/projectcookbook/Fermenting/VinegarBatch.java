package com.mowmaster.projectcookbook.Fermenting;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Quality.QualityHelper;
import com.mowmaster.projectcookbook.Quality.QualityTier;
import com.mowmaster.projectcookbook.Registry.PCFermenting;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * A brew souring into vinegar in a fermenting or clay jar (stage VINEGAR). It starts from a finished, filtered brew
 * (not a spirit): with a mother of vinegar it takes MOTHER_DAYS; covered with paper and left to the air, NATURAL_DAYS
 * and a star worse. A drink that has turned (Ageing) poured into an empty jar starts souring on its own too.
 * <ul>
 * <li>Done, it's drawn off with glass bottles; the first bottle brings up a mother of vinegar to start the next batch.</li>
 * <li>Red wine vinegar left in a clay jar BALSAMIC_DAYS after it's done becomes balsamic: two stars better.</li>
 * </ul>
 */
public final class VinegarBatch {
    public static final int BOTTLE = 250;
    public static final float MOTHER_DAYS = 5.0F;
    public static final float NATURAL_DAYS = 10.0F;
    public static final float BALSAMIC_DAYS = 20.0F;
    private static final float TICKS_PER_DAY = 24000.0F;

    public static final Codec<VinegarBatch> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            VinegarKind.CODEC.fieldOf("kind").forGetter(b -> b.kind),
            Codec.INT.optionalFieldOf("volume", 0).forGetter(b -> b.volume),
            Codec.INT.optionalFieldOf("quality", 0).forGetter(b -> b.quality),
            Codec.LONG.optionalFieldOf("started_at", 0L).forGetter(b -> b.startedAt),
            Codec.BOOL.optionalFieldOf("mother", false).forGetter(b -> b.mother),
            Codec.BOOL.optionalFieldOf("mother_taken", false).forGetter(b -> b.motherTaken)
    ).apply(instance, VinegarBatch::new));

    private final VinegarKind kind;
    private int volume;
    private int quality;
    private final long startedAt;
    private final boolean mother;
    private boolean motherTaken;

    private VinegarBatch(VinegarKind kind, int volume, int quality, long startedAt, boolean mother, boolean motherTaken) {
        this.kind = kind;
        this.volume = volume;
        this.quality = quality;
        this.startedAt = startedAt;
        this.mother = mother;
        this.motherTaken = motherTaken;
    }

    public static VinegarBatch start(VinegarKind kind, int volume, int quality, long now, boolean mother) {
        return new VinegarBatch(kind, volume, quality, now, mother, false);
    }

    public int volume() {
        return volume;
    }

    public VinegarKind sourceKind() {
        return kind;
    }

    public float days() {
        return mother ? MOTHER_DAYS : NATURAL_DAYS;
    }

    public float daysSouring(long now) {
        return Math.max(0.0F, (now - startedAt) / TICKS_PER_DAY);
    }

    public boolean isDone(long now) {
        return daysSouring(now) >= days();
    }

    /** Days it has rested since it was done. */
    public float daysResting(long now) {
        return Math.max(0.0F, daysSouring(now) - days());
    }

    /** What it is now: balsamic once red wine vinegar has rested long enough in clay. */
    public VinegarKind kind(long now, boolean clay) {
        return kind == VinegarKind.RED_WINE && clay && daysResting(now) >= BALSAMIC_DAYS ? VinegarKind.BALSAMIC : kind;
    }

    public int quality(long now, boolean clay) {
        int q = quality + (mother ? 0 : -1) + (kind(now, clay) == VinegarKind.BALSAMIC ? 2 : 0);
        return QualityTier.clampLevel(q);
    }

    /** More of the same turned brew poured in before it's done (the quality averaged). */
    public boolean canAdd(VinegarKind added, long now) {
        return added == kind && !isDone(now);
    }

    public void add(int amount, int addedQuality) {
        quality = Math.round((float) (quality * volume + addedQuality * amount) / (volume + amount));
        volume += amount;
    }

    public int color(long now, boolean clay) {
        return kind(now, clay).color();
    }

    // ---- Drawing it off ----

    public boolean canDraw(long now) {
        return isDone(now) && volume >= BOTTLE;
    }

    /** A bottle of it (and, the first time, a mother of vinegar: see takeMother). */
    public ItemStack draw(long now, boolean clay) {
        volume -= BOTTLE;
        return VinegarItem.of(kind(now, clay), quality(now, clay));
    }

    /** The first bottle drawn brings up the mother that grew on it (once). */
    public boolean takeMother() {
        if (motherTaken) return false;
        motherTaken = true;
        return true;
    }

    public ItemStack mother(long now, boolean clay) {
        return QualityHelper.withLevel(new ItemStack(PCFermenting.MOTHER_OF_VINEGAR.get()), quality(now, clay));
    }

    // ---- The hydrometer's reading ----

    public List<Component> readings(long now, boolean clay) {
        String key = "vinegar." + PCReferences.MODID + ".";
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable(key + "batch", kind(now, clay).displayName(), volume).withStyle(ChatFormatting.GOLD));
        if (!isDone(now)) {
            lines.add(Component.translatable(key + (mother ? "souring_mother" : "souring_natural"), String.format("%.1f", daysSouring(now)), String.format("%.0f", days())).withStyle(ChatFormatting.YELLOW));
        } else {
            lines.add(Component.translatable(key + "ready").withStyle(ChatFormatting.GREEN));
            if (kind == VinegarKind.RED_WINE && clay && kind(now, clay) != VinegarKind.BALSAMIC) {
                lines.add(Component.translatable(key + "balsamic_in", String.format("%.1f", BALSAMIC_DAYS - daysResting(now))).withStyle(ChatFormatting.DARK_GRAY));
            } else if (kind == VinegarKind.RED_WINE && !clay) {
                lines.add(Component.translatable(key + "balsamic_clay").withStyle(ChatFormatting.DARK_GRAY));
            }
        }
        lines.add(QualityTier.describe(quality(now, clay)));
        return lines;
    }
}
