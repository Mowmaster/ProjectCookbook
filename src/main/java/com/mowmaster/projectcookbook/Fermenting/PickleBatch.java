package com.mowmaster.projectcookbook.Fermenting;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Quality.QualityHelper;
import com.mowmaster.projectcookbook.Quality.QualityTier;
import com.mowmaster.projectcookbook.Registry.PCDataMaps;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Vegetables (and eggs, mushrooms...) pickling in a fermenting or clay jar (stage PICKLE), by what the
 * projectcookbook:pickling data map says they become (Pickling):
 * <ul>
 * <li>Pickled: in vinegar (bottles of it poured into an empty jar; PER_SERVING things for each bottle). Quick:
 *     VINEGAR_DAYS. The vinegar's quality counts.</li>
 * <li>Fermented: in salted water (a salt for every bucket of plain water, before anything goes in; PER_SERVING things
 *     for each 250 ml). Slower: BRINE_DAYS.</li>
 * </ul>
 * It's ready that long after the last thing went in; then they're taken out by hand, one at a time.
 */
public final class PickleBatch {
    public static final int SERVING = 250;
    public static final int BUCKET = 1000;
    public static final int PER_SERVING = 4;
    public static final int MAX_ITEMS = 16;
    public static final int MAX_VINEGAR = 4;
    public static final float VINEGAR_DAYS = 2.0F;
    public static final float BRINE_DAYS = 5.0F;
    private static final float TICKS_PER_DAY = 24000.0F;

    public static final Codec<PickleBatch> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.BOOL.fieldOf("vinegar").forGetter(b -> b.vinegar),
            Codec.INT.optionalFieldOf("liquid", 0).forGetter(b -> b.liquid),
            Codec.INT.optionalFieldOf("liquid_quality", 0).forGetter(b -> b.liquidQuality),
            Codec.INT.optionalFieldOf("salt", 0).forGetter(b -> b.salt),
            Identifier.CODEC.listOf().optionalFieldOf("items", List.of()).forGetter(b -> b.items),
            Codec.INT.optionalFieldOf("quality_sum", 0).forGetter(b -> b.qualitySum),
            Codec.LONG.optionalFieldOf("last_added", 0L).forGetter(b -> b.lastAdded),
            Codec.INT.optionalFieldOf("taken", 0).forGetter(b -> b.taken)
    ).apply(instance, PickleBatch::new));

    /** Pickled in vinegar (true), or fermented in salted water. */
    private final boolean vinegar;
    private int liquid;
    /** The vinegar's quality, summed over its bottles. */
    private int liquidQuality;
    private int salt;
    private final List<Identifier> items;
    private int qualitySum;
    private long lastAdded;
    private int taken;

    private PickleBatch(boolean vinegar, int liquid, int liquidQuality, int salt, List<Identifier> items, int qualitySum, long lastAdded, int taken) {
        this.vinegar = vinegar;
        this.liquid = liquid;
        this.liquidQuality = liquidQuality;
        this.salt = salt;
        this.items = new ArrayList<>(items);
        this.qualitySum = qualitySum;
        this.lastAdded = lastAdded;
        this.taken = taken;
    }

    /** Vinegar poured into an empty jar. */
    public static PickleBatch vinegar() {
        return new PickleBatch(true, 0, 0, 0, List.of(), 0, 0L, 0);
    }

    /** Salt into a jar of plain water. */
    public static PickleBatch brine(int water) {
        return new PickleBatch(false, water, 0, 0, List.of(), 0, 0L, 0);
    }

    public boolean isVinegar() {
        return vinegar;
    }

    // ---- What goes in ----

    public boolean canAddVinegar() {
        return vinegar && items.isEmpty() && liquid / SERVING < MAX_VINEGAR;
    }

    public void addVinegar(int quality) {
        liquid += SERVING;
        liquidQuality += quality;
    }

    public int saltNeeded() {
        return vinegar ? 0 : Math.max(0, (liquid + BUCKET - 1) / BUCKET - salt);
    }

    public boolean canSalt() {
        return !vinegar && items.isEmpty() && saltNeeded() > 0;
    }

    public void salt() {
        salt++;
    }

    /** What this item would become here, if anything. */
    public static Optional<Holder<Item>> resultFor(ItemStack stack, boolean vinegar) {
        Pickling pickling = stack.typeHolder().getData(PCDataMaps.PICKLING);
        return pickling == null ? Optional.empty() : pickling.result(vinegar);
    }

    /** How many things the liquid can take. */
    public int room() {
        return Math.min(MAX_ITEMS, liquid / SERVING * PER_SERVING);
    }

    public boolean canAdd(ItemStack stack) {
        return taken == 0 && saltNeeded() == 0 && items.size() < room() && resultFor(stack, vinegar).isPresent();
    }

    public void add(ItemStack stack, int quality, long now) {
        items.add(BuiltInRegistries.ITEM.getKey(stack.getItem()));
        qualitySum += quality;
        lastAdded = now;
    }

    public List<Identifier> items() {
        return items;
    }

    // ---- How it's going ----

    public float days() {
        return vinegar ? VINEGAR_DAYS : BRINE_DAYS;
    }

    public float daysSince(long now) {
        return items.isEmpty() ? 0.0F : Math.max(0.0F, (now - lastAdded) / TICKS_PER_DAY);
    }

    public boolean isDone(long now) {
        return !items.isEmpty() && daysSince(now) >= days();
    }

    /** The things' quality averaged, with the vinegar's (pickles); brine adds nothing. */
    public int quality() {
        if (items.isEmpty()) return 0;
        float things = (float) qualitySum / items.size();
        int bottles = liquid / SERVING;
        float q = vinegar && bottles > 0 ? (things + (float) liquidQuality / bottles) / 2.0F : things;
        return QualityTier.clampLevel(Math.round(q));
    }

    public int volume() {
        return liquid;
    }

    public int color() {
        return vinegar ? 0xD9C27A : 0xC9D2C0;
    }

    // ---- Taking them out ----

    public boolean canTake(long now) {
        return isDone(now) && taken < items.size();
    }

    /** The next one out, pickled or fermented. */
    public ItemStack take() {
        Identifier id = items.get(taken++);
        Item input = BuiltInRegistries.ITEM.getValue(id);
        ItemStack result = resultFor(new ItemStack(input), vinegar).map(holder -> new ItemStack(holder.value())).orElse(new ItemStack(input));
        return com.mowmaster.projectcookbook.Food.Prepared.mark(QualityHelper.withLevel(result, quality()));
    }

    public boolean finished() {
        return !items.isEmpty() && taken >= items.size();
    }

    /** Those not yet taken out, for the jar's renderer. */
    public List<Identifier> left() {
        return items.subList(Math.min(taken, items.size()), items.size());
    }

    // ---- The hydrometer's reading ----

    public List<Component> readings(long now) {
        String key = "pickle." + PCReferences.MODID + ".";
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable(key + (vinegar ? "vinegar" : "brine"), liquid).withStyle(ChatFormatting.GOLD));
        if (saltNeeded() > 0) {
            lines.add(Component.translatable(key + "needs_salt", saltNeeded()).withStyle(ChatFormatting.YELLOW));
            return lines;
        }
        lines.add(Component.translatable(key + "items", items.size() - taken, room()).withStyle(ChatFormatting.GRAY));
        if (items.isEmpty()) {
            lines.add(Component.translatable(key + "add").withStyle(ChatFormatting.GRAY));
            return lines;
        }
        if (!isDone(now)) {
            lines.add(Component.translatable(key + "pickling", String.format("%.1f", daysSince(now)), String.format("%.0f", days())).withStyle(ChatFormatting.YELLOW));
        } else {
            lines.add(Component.translatable(key + "ready").withStyle(ChatFormatting.GREEN));
        }
        lines.add(QualityTier.describe(quality()));
        return lines;
    }
}
