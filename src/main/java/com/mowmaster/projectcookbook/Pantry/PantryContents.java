package com.mowmaster.projectcookbook.Pantry;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.mowmaster.projectcookbook.Quality.QualityHelper;
import com.mowmaster.projectcookbook.Quality.QualityTier;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * What a kitchen container or measuring tool holds (projectcookbook:pantry_contents): one ingredient, and how many
 * units (a unit is one item) of it there are at each quality level. Ingredients of any quality go in together. What
 * comes out has the average quality of everything in it, but uses up the lowest qualities first.
 */
public record PantryContents(Optional<Item> item, List<Integer> counts) {
    private static final int LEVELS = QualityTier.MAX_LEVEL + 1;
    public static final PantryContents EMPTY = new PantryContents(Optional.empty(), List.of());

    public static final Codec<PantryContents> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            BuiltInRegistries.ITEM.byNameCodec().optionalFieldOf("item").forGetter(PantryContents::item),
            Codec.INT.listOf().optionalFieldOf("counts", List.of()).forGetter(PantryContents::counts),
            // Saved before qualities were kept apart: every unit at one quality
            Codec.INT.optionalFieldOf("units", 0).forGetter(contents -> 0),
            Codec.INT.optionalFieldOf("quality", 0).forGetter(contents -> 0)
    ).apply(instance, (item, counts, units, quality) -> units > 0 && counts.isEmpty() ? of(item.orElse(null), units, quality) : new PantryContents(item, counts)));

    public static final StreamCodec<ByteBuf, PantryContents> STREAM_CODEC = ByteBufCodecs.fromCodec(CODEC);

    /** Some units of an ingredient, all of one quality. */
    public static PantryContents of(Item item, int units, int quality) {
        if (item == null || units <= 0) return EMPTY;
        List<Integer> counts = new ArrayList<>(java.util.Collections.nCopies(LEVELS, 0));
        counts.set(QualityTier.clampLevel(quality), units);
        return new PantryContents(Optional.of(item), List.copyOf(counts));
    }

    private int count(int level) {
        return level < counts.size() ? counts.get(level) : 0;
    }

    public int units() {
        int total = 0;
        for (int count : counts) total += count;
        return total;
    }

    /** The average quality of everything in it. */
    public int quality() {
        int total = 0, weighted = 0;
        for (int level = 0; level < counts.size(); level++) {
            total += counts.get(level);
            weighted += counts.get(level) * level;
        }
        return total <= 0 ? 0 : Math.round((float) weighted / total);
    }

    public boolean isEmpty() {
        return item.isEmpty() || units() <= 0;
    }

    /** Whether this can join it: nothing in yet, or the same ingredient. */
    public boolean canMix(Item other) {
        return isEmpty() || item.get() == other;
    }

    /** With some more of an ingredient, at its quality. */
    public PantryContents plus(Item other, int count, int otherQuality) {
        if (count <= 0) return this;
        if (isEmpty()) return of(other, count, otherQuality);
        List<Integer> next = new ArrayList<>();
        for (int level = 0; level < LEVELS; level++) next.add(count(level));
        int level = QualityTier.clampLevel(otherQuality);
        next.set(level, next.get(level) + count);
        return new PantryContents(item, List.copyOf(next));
    }

    /** With some taken out: the lowest qualities go first (empty when none are left). */
    public PantryContents minus(int count) {
        if (count >= units()) return EMPTY;
        List<Integer> next = new ArrayList<>();
        for (int level = 0; level < LEVELS; level++) next.add(count(level));
        int left = count;
        for (int level = 0; level < LEVELS && left > 0; level++) {
            int used = Math.min(left, next.get(level));
            next.set(level, next.get(level) - used);
            left -= used;
        }
        return new PantryContents(item, List.copyOf(next));
    }

    /** Some units of it, as they come out: at its average quality. */
    public PantryContents portion(int count) {
        return isEmpty() ? EMPTY : of(item.get(), Math.min(count, units()), quality());
    }

    /** Some units as items (up to a stack), at its average quality. */
    public ItemStack asStack(int count) {
        if (isEmpty() || count <= 0) return ItemStack.EMPTY;
        return QualityHelper.withLevel(new ItemStack(item.get(), Math.min(count, units())), quality());
    }

    public int color() {
        if (isEmpty()) return 0xFFFFFF;
        PantryIngredient ingredient = PantryIngredient.of(item.get());
        return ingredient != null ? ingredient.color() : 0xFFFFFF;
    }
}
