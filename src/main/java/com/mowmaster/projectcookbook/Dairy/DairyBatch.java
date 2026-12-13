package com.mowmaster.projectcookbook.Dairy;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Quality.QualityTier;
import com.mowmaster.projectcookbook.Registry.PCDairy;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Milk or cream in a fermenting jar or clay jar (FermentingJarBlockEntity), on its way to something cultured:
 * <ol>
 * <li>Pour in milk (buckets, all from one kind of animal) or cream (bottles). Fresh milk can be skimmed: a glass bottle
 *     takes a bottle of cream per bucket.</li>
 * <li>Add a culture (DairyCulture), or leave milk 2 days to sour on its own.</li>
 * <li>Once it's set (a day; rennet a few hours) it's served (DairyProduct): yogurt, kefir, soured milk (filmjölk in
 *     glass, amasi in clay), kumis (from mare's milk), sour cream (crème fraîche left a day longer), or curdled milk.</li>
 * <li>Salt it, and strain it (filter cloth) for something thicker: yogurt into skyr (salted: labneh), soured milk into
 *     quark (salted: cottage cheese), curdled milk into curds.</li>
 * </ol>
 */
public final class DairyBatch {
    public static final int SERVING = 250;
    public static final int BUCKET = 1000;
    private static final float TICKS_PER_DAY = 24000.0F;
    /** Days milk left with no culture takes to sour on its own. */
    public static final float NATURAL_DAYS = 2.0F;
    /** Chance soured milk grows kefir grains (natural), and kefir grains grow an extra one. */
    public static final float GRAINS_CHANCE = 0.15F;
    public static final float EXTRA_GRAIN_CHANCE = 0.25F;
    private static final int MILK_COLOR = 0xF5F2EA;
    private static final int CREAM_COLOR = 0xF7EDCF;

    public static final Codec<DairyBatch> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            MilkKind.CODEC.optionalFieldOf("kind", MilkKind.COW).forGetter(b -> b.kind),
            Codec.BOOL.optionalFieldOf("cream", false).forGetter(b -> b.cream),
            Codec.INT.optionalFieldOf("volume", 0).forGetter(b -> b.volume),
            Codec.INT.optionalFieldOf("quality_sum", 0).forGetter(b -> b.qualitySum),
            Codec.INT.optionalFieldOf("quality_count", 0).forGetter(b -> b.qualityCount),
            DairyCulture.CODEC.optionalFieldOf("culture").forGetter(b -> Optional.ofNullable(b.culture)),
            Codec.LONG.optionalFieldOf("poured_at", 0L).forGetter(b -> b.pouredAt),
            Codec.LONG.optionalFieldOf("set_at", 0L).forGetter(b -> b.setAt),
            Codec.BOOL.optionalFieldOf("salted", false).forGetter(b -> b.salted),
            DairyProduct.CODEC.optionalFieldOf("strained").forGetter(b -> Optional.ofNullable(b.strained)),
            Codec.INT.optionalFieldOf("buckets", 0).forGetter(b -> b.buckets),
            Codec.INT.optionalFieldOf("skimmed", 0).forGetter(b -> b.skimmed),
            Codec.BOOL.optionalFieldOf("first_served", false).forGetter(b -> b.firstServed)
    ).apply(instance, DairyBatch::new));

    private MilkKind kind;
    private boolean cream;
    private int volume;
    private int qualitySum;
    private int qualityCount;
    private @Nullable DairyCulture culture;
    private long pouredAt;
    private long setAt;
    private boolean salted;
    private @Nullable DairyProduct strained;
    private int buckets;
    private int skimmed;
    private boolean firstServed;

    private DairyBatch(MilkKind kind, boolean cream, int volume, int qualitySum, int qualityCount, Optional<DairyCulture> culture, long pouredAt,
                       long setAt, boolean salted, Optional<DairyProduct> strained, int buckets, int skimmed, boolean firstServed) {
        this.kind = kind;
        this.cream = cream;
        this.volume = volume;
        this.qualitySum = qualitySum;
        this.qualityCount = qualityCount;
        this.culture = culture.orElse(null);
        this.pouredAt = pouredAt;
        this.setAt = setAt;
        this.salted = salted;
        this.strained = strained.orElse(null);
        this.buckets = buckets;
        this.skimmed = skimmed;
        this.firstServed = firstServed;
    }

    /** A new batch of milk or cream. */
    public static DairyBatch of(MilkKind kind, boolean cream, long now) {
        return new DairyBatch(kind, cream, 0, 0, 0, Optional.empty(), now, 0L, false, Optional.empty(), 0, 0, false);
    }

    // ---- What goes in ----

    /** Whether an item starts (or adds to) a batch: a milk bucket or a bottle of cream. */
    public static boolean isBase(ItemStack stack) {
        return stack.is(Items.MILK_BUCKET) || stack.is(PCDairy.CREAM.get());
    }

    public static int amountOf(ItemStack stack) {
        return stack.is(Items.MILK_BUCKET) ? BUCKET : SERVING;
    }

    public boolean canAdd(ItemStack stack, int room) {
        if (!isBase(stack) || culture != null || strained != null || amountOf(stack) > room) return false;
        return stack.is(PCDairy.CREAM.get()) == cream && MilkKind.of(stack) == kind;
    }

    public void add(ItemStack stack, int quality) {
        volume += amountOf(stack);
        if (stack.is(Items.MILK_BUCKET)) buckets++;
        qualitySum += quality;
        qualityCount++;
    }

    public boolean canCulture(DairyCulture added, long now) {
        return culture == null && strained == null && volume > 0 && !isNaturallySet(now) && !(cream && added == DairyCulture.RENNET);
    }

    public void culture(DairyCulture added, long now) {
        culture = added;
        setAt = now;
    }

    public boolean canSalt() {
        return !salted && strained == null;
    }

    public void salt() {
        salted = true;
    }

    // ---- How it's going ----

    public int volume() {
        return volume;
    }

    public MilkKind kind() {
        return kind;
    }

    private boolean isNaturallySet(long now) {
        return culture == null && now - pouredAt >= NATURAL_DAYS * TICKS_PER_DAY;
    }

    /** The culture setting it: the one added, or natural souring once milk has stood long enough. */
    public @Nullable DairyCulture culture(long now) {
        if (culture != null) return culture;
        return isNaturallySet(now) ? DairyCulture.NATURAL : null;
    }

    /** Days since it started setting. */
    public float daysSetting(long now) {
        long from = culture != null ? setAt : pouredAt;
        return Math.max(0.0F, (now - from) / TICKS_PER_DAY);
    }

    public boolean isSet(long now) {
        if (strained != null) return true;
        DairyCulture setting = culture(now);
        return setting != null && (setting == DairyCulture.NATURAL || daysSetting(now) >= setting.days());
    }

    /** What it is now it's set (glass jar or clay), or null while it's still setting. */
    public @Nullable DairyProduct product(long now, boolean clay) {
        if (strained != null) return strained;
        if (!isSet(now)) return null;
        DairyCulture setting = culture(now);
        if (setting == DairyCulture.RENNET) return DairyProduct.CURDLED;
        if (kind == MilkKind.MARE) return DairyProduct.KUMIS;
        if (cream) return daysSetting(now) >= setting.days() + 1.0F ? DairyProduct.CREME_FRAICHE : DairyProduct.SOUR_CREAM;
        return switch (setting) {
            case YOGURT -> DairyProduct.YOGURT;
            case KEFIR -> DairyProduct.KEFIR;
            default -> clay ? DairyProduct.AMASI : DairyProduct.FILMJOLK;
        };
    }

    public int quality(long now) {
        int base = qualityCount > 0 ? Math.round((float) qualitySum / qualityCount) : 0;
        DairyCulture setting = culture(now);
        return QualityTier.clampLevel(base + (setting != null ? setting.qualityChange() : 0));
    }

    public int color(long now, boolean clay) {
        DairyProduct product = product(now, clay);
        return product != null ? product.color() : cream ? CREAM_COLOR : MILK_COLOR;
    }

    // ---- Taking from it ----

    /** Fresh milk can be skimmed: a bottle of cream for each bucket that went in. */
    public boolean canSkim(long now) {
        return !cream && culture(now) == null && strained == null && skimmed < buckets && volume >= SERVING;
    }

    public ItemStack skim() {
        volume -= SERVING;
        skimmed++;
        ItemStack bottle = new ItemStack(PCDairy.CREAM.get());
        if (kind != MilkKind.COW) bottle.set(com.mowmaster.projectcookbook.Registry.PCDataComponents.MILK_KIND.get(), kind);
        return bottle;
    }

    /** Whether it can be strained: set, and something that strains (or curdled milk). */
    public boolean canStrain(long now, boolean clay) {
        DairyProduct product = strained == null ? product(now, clay) : null;
        return product != null && (product == DairyProduct.CURDLED || product.strained(salted) != null);
    }

    /**
     * Strains it. Curdled milk gives up its curds (returned; the batch is used up); anything else thickens, losing half
     * its volume as whey.
     */
    public int strain(long now, boolean clay) {
        DairyProduct product = product(now, clay);
        if (product == DairyProduct.CURDLED) {
            int curds = Math.max(1, volume / SERVING);
            volume = 0;
            return curds;
        }
        if (product == null) return 0;
        strained = product.strained(salted);
        volume = Math.max(SERVING, volume / 2 / SERVING * SERVING);
        return 0;
    }

    /** Whether a serving can be taken in this container (a bowl or glass bottle, whichever the product needs). */
    public boolean canServe(ItemStack container, long now, boolean clay) {
        DairyProduct product = product(now, clay);
        return product != null && product != DairyProduct.CURDLED && container.is(product.container()) && volume >= SERVING;
    }

    /** Takes a serving. The first serving of a naturally soured batch may turn up kefir grains, and of kefir its grains back (extras). */
    public ItemStack serve(long now, boolean clay) {
        DairyProduct product = product(now, clay);
        volume -= SERVING;
        return product == null ? ItemStack.EMPTY : new ItemStack(product.item());
    }

    /** Kefir grains found on the first serving (grains back from kefir, maybe more; sometimes from natural souring). */
    public int grainsOnFirstServing(long now, net.minecraft.util.RandomSource random) {
        if (firstServed) return 0;
        firstServed = true;
        DairyCulture setting = culture(now);
        if (setting == DairyCulture.KEFIR) return 1 + (random.nextFloat() < EXTRA_GRAIN_CHANCE ? 1 : 0);
        if (setting == DairyCulture.NATURAL) return random.nextFloat() < GRAINS_CHANCE ? 1 : 0;
        return 0;
    }

    /** Curds carry their milk's kind (for cheese) and quality. */
    public ItemStack curds(int count, long now) {
        ItemStack curds = new ItemStack(PCDairy.CURDS.get(), count);
        if (kind != MilkKind.COW) curds.set(com.mowmaster.projectcookbook.Registry.PCDataComponents.MILK_KIND.get(), kind);
        return com.mowmaster.projectcookbook.Food.Prepared.mark(com.mowmaster.projectcookbook.Quality.QualityHelper.withLevel(curds, quality(now)));
    }

    // ---- The dairy thermometer's reading ----

    public List<Component> readings(long now, boolean clay) {
        String key = "dairy." + PCReferences.MODID + ".";
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable(key + (cream ? "cream" : "milk"), kind.displayName(), volume, com.mowmaster.projectcookbook.Brewing.FermentingJarBlockEntity.CAPACITY).withStyle(ChatFormatting.GOLD));
        DairyProduct product = product(now, clay);
        DairyCulture setting = culture(now);
        if (product != null) {
            lines.add(Component.translatable(key + "ready", new ItemStack(product.item()).getHoverName()).withStyle(ChatFormatting.GREEN));
            if (canStrain(now, clay)) lines.add(Component.translatable(key + "can_strain").withStyle(ChatFormatting.GRAY));
            if (cream && product == DairyProduct.SOUR_CREAM) lines.add(Component.translatable(key + "creme_fraiche_soon").withStyle(ChatFormatting.DARK_GRAY));
        } else if (setting != null) {
            lines.add(Component.translatable(key + "setting", setting.displayName(), String.format("%.1f", daysSetting(now)), String.format("%.1f", setting.days())).withStyle(ChatFormatting.YELLOW));
        } else {
            lines.add(Component.translatable(key + "fresh", String.format("%.1f", daysSetting(now)), String.format("%.0f", NATURAL_DAYS)).withStyle(ChatFormatting.GRAY));
            if (canSkim(now)) lines.add(Component.translatable(key + "can_skim").withStyle(ChatFormatting.GRAY));
        }
        if (salted) lines.add(Component.translatable(key + "salted").withStyle(ChatFormatting.GRAY));
        lines.add(QualityTier.describe(quality(now)));
        return lines;
    }
}
