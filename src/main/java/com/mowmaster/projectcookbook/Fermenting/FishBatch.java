package com.mowmaster.projectcookbook.Fermenting;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Quality.QualityHelper;
import com.mowmaster.projectcookbook.Quality.QualityTier;
import com.mowmaster.projectcookbook.Registry.PCFermenting;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Fish fermenting in a fermenting or clay jar (stage FISH), with salt. Two ways:
 * <ul>
 * <li>Fish sauce: raw fish (cod, salmon, tropical fish, mixed as you like) packed into an empty jar with a salt for
 *     every SAUCE_FISH_PER_SALT of them. It ferments SAUCE_DAYS, the fish giving itself up into the liquid; then glass
 *     bottles draw the sauce off (a bottle for every two fish).</li>
 * <li>Brined fish: raw cod or salmon (one kind) in a jar of plain water with a salt for every BRINE_FISH_PER_SALT. It
 *     ferments BRINE_DAYS; then they're taken out by hand: rakfisk from salmon, surströmming from cod.</li>
 * </ul>
 * It starts fermenting once there's enough salt for the fish; no more fish go in after that. Fish left in the jar
 * unsalted for ROT_DAYS rots, and has to be poured away.
 */
public final class FishBatch {
    public static final int FISH_VOLUME = 125;
    public static final int BOTTLE = 250;
    public static final int MAX_SAUCE_FISH = 16;
    public static final int SAUCE_FISH_PER_SALT = 3;
    public static final int BRINE_FISH_PER_SALT = 4;
    public static final float SAUCE_DAYS = 14.0F;
    public static final float BRINE_DAYS = 7.0F;
    public static final float ROT_DAYS = 2.0F;
    private static final float TICKS_PER_DAY = 24000.0F;

    public static final Codec<FishBatch> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.optionalFieldOf("water", 0).forGetter(b -> b.water),
            Codec.unboundedMap(Identifier.CODEC, Codec.INT).optionalFieldOf("fish", Map.of()).forGetter(b -> b.fish),
            Codec.INT.optionalFieldOf("quality_sum", 0).forGetter(b -> b.qualitySum),
            Codec.INT.optionalFieldOf("salt", 0).forGetter(b -> b.salt),
            Codec.LONG.optionalFieldOf("first_fish_at", 0L).forGetter(b -> b.firstFishAt),
            Codec.LONG.optionalFieldOf("started_at", -1L).forGetter(b -> b.startedAt),
            Codec.INT.optionalFieldOf("drawn", 0).forGetter(b -> b.drawn)
    ).apply(instance, FishBatch::new));

    /** Plain water it's brining in (0 for fish sauce). */
    private final int water;
    private final Map<Identifier, Integer> fish;
    private int qualitySum;
    private int salt;
    private final long firstFishAt;
    private long startedAt;
    /** Bottles of sauce drawn, or brined fish taken out. */
    private int drawn;

    private FishBatch(int water, Map<Identifier, Integer> fish, int qualitySum, int salt, long firstFishAt, long startedAt, int drawn) {
        this.water = water;
        this.fish = new HashMap<>(fish);
        this.qualitySum = qualitySum;
        this.salt = salt;
        this.firstFishAt = firstFishAt;
        this.startedAt = startedAt;
        this.drawn = drawn;
    }

    /** A new batch: fish sauce (no water), or brined fish in this much water. */
    public static FishBatch start(int water, long now) {
        return new FishBatch(water, Map.of(), 0, 0, now, -1L, 0);
    }

    // ---- What goes in ----

    /** Fish for sauce (any of them), or for brining (cod and salmon). */
    public static boolean isSauceFish(ItemStack stack) {
        return stack.is(Items.COD) || stack.is(Items.SALMON) || stack.is(Items.TROPICAL_FISH);
    }

    public static boolean isBrineFish(ItemStack stack) {
        return stack.is(Items.COD) || stack.is(Items.SALMON);
    }

    public boolean brine() {
        return water > 0;
    }

    public int fishCount() {
        int count = 0;
        for (int n : fish.values()) count += n;
        return count;
    }

    public Map<Identifier, Integer> fish() {
        return fish;
    }

    public boolean started() {
        return startedAt >= 0;
    }

    public boolean rotten(long now) {
        return !started() && fishCount() > 0 && (now - firstFishAt) / TICKS_PER_DAY >= ROT_DAYS;
    }

    /** Room for this fish: not started or rotten, the right kind (one kind for brining), and space in the jar. */
    public boolean canAddFish(ItemStack stack, int room, long now) {
        if (started() || rotten(now) || room < FISH_VOLUME) return false;
        Identifier id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (brine()) return isBrineFish(stack) && (fish.isEmpty() || fish.containsKey(id));
        return isSauceFish(stack) && fishCount() < MAX_SAUCE_FISH;
    }

    public void addFish(ItemStack stack, int quality) {
        fish.merge(BuiltInRegistries.ITEM.getKey(stack.getItem()), 1, Integer::sum);
        qualitySum += quality;
    }

    /** Salt can go in once there's fish (sauce needs at least two: a bottle's worth), until it's started. */
    public boolean canSalt(long now) {
        return fishCount() >= (brine() ? 1 : 2) && !started() && !rotten(now);
    }

    /** Salt: once there's enough for the fish, it starts fermenting. */
    public void salt(long now) {
        salt++;
        int perSalt = brine() ? BRINE_FISH_PER_SALT : SAUCE_FISH_PER_SALT;
        if (salt * perSalt >= fishCount()) startedAt = now;
    }

    /** Salt still needed before it starts. */
    public int saltNeeded() {
        int perSalt = brine() ? BRINE_FISH_PER_SALT : SAUCE_FISH_PER_SALT;
        return Math.max(0, (fishCount() + perSalt - 1) / perSalt - salt);
    }

    // ---- How it's going ----

    public float days() {
        return brine() ? BRINE_DAYS : SAUCE_DAYS;
    }

    public float daysFermenting(long now) {
        return started() ? Math.max(0.0F, (now - startedAt) / TICKS_PER_DAY) : 0.0F;
    }

    public boolean isDone(long now) {
        return started() && daysFermenting(now) >= days();
    }

    public int quality() {
        int count = fishCount();
        return QualityTier.clampLevel(count > 0 ? Math.round((float) qualitySum / count) : 0);
    }

    /** What it holds, for the jar's fill: the water and fish, or the sauce left. */
    public int volume() {
        if (brine()) return water + (fishCount() - drawn) * FISH_VOLUME;
        return fishCount() * FISH_VOLUME - drawn * BOTTLE;
    }

    /** How much of the fish is left whole (brine: those not yet taken out; sauce: it gives itself up as it ferments). */
    public float fishLeft(long now) {
        if (brine()) return fishCount() > 0 ? (float) (fishCount() - drawn) / fishCount() : 0.0F;
        return 1.0F - Math.min(1.0F, daysFermenting(now) / days());
    }

    public int color(long now) {
        if (rotten(now)) return 0x6B6A3A;
        if (brine()) return 0xC9CFC4;
        float done = Math.min(1.0F, daysFermenting(now) / days());
        int r = (int) (0xC8 + (0x9A - 0xC8) * done), g = (int) (0xB8 + (0x5A - 0xB8) * done), b = (int) (0x9A + (0x1E - 0x9A) * done);
        return r << 16 | g << 8 | b;
    }

    // ---- Taking from it ----

    public boolean canDrawSauce(long now) {
        return !brine() && isDone(now) && volume() >= BOTTLE;
    }

    public ItemStack drawSauce() {
        drawn++;
        return com.mowmaster.projectcookbook.Food.Prepared.mark(QualityHelper.withLevel(new ItemStack(PCFermenting.FISH_SAUCE.get()), quality()));
    }

    public boolean canTakeFish(long now) {
        return brine() && isDone(now) && drawn < fishCount();
    }

    /** The next brined fish: rakfisk from salmon, surströmming from cod. */
    public ItemStack takeFish() {
        drawn++;
        Item made = fish.containsKey(BuiltInRegistries.ITEM.getKey(Items.SALMON)) ? PCFermenting.RAKFISK.get() : PCFermenting.SURSTROMMING.get();
        return com.mowmaster.projectcookbook.Food.Prepared.mark(QualityHelper.withLevel(new ItemStack(made), quality()));
    }

    /** Whether it's all been taken. */
    public boolean finished() {
        return drawn > 0 && (brine() ? drawn >= fishCount() : volume() < BOTTLE);
    }

    // ---- The hydrometer's reading ----

    public List<Component> readings(long now) {
        String key = "fish." + PCReferences.MODID + ".";
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable(key + (brine() ? "brine" : "sauce"), fishCount()).withStyle(ChatFormatting.GOLD));
        if (rotten(now)) {
            lines.add(Component.translatable(key + "rotten").withStyle(ChatFormatting.RED));
            return lines;
        }
        if (!started()) {
            lines.add(Component.translatable(key + "needs_salt", saltNeeded(), String.format("%.1f", ROT_DAYS - (now - firstFishAt) / TICKS_PER_DAY)).withStyle(ChatFormatting.YELLOW));
        } else if (!isDone(now)) {
            lines.add(Component.translatable(key + "fermenting", String.format("%.1f", daysFermenting(now)), String.format("%.0f", days())).withStyle(ChatFormatting.YELLOW));
        } else {
            lines.add(Component.translatable(key + (brine() ? "ready_brine" : "ready_sauce")).withStyle(ChatFormatting.GREEN));
        }
        lines.add(QualityTier.describe(quality()));
        return lines;
    }

    /** The first fish's item, for the jar's renderer. */
    public @Nullable Item firstFish() {
        for (Identifier id : fish.keySet()) return BuiltInRegistries.ITEM.getValue(id);
        return null;
    }
}
