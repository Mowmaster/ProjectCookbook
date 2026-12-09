package com.mowmaster.projectcookbook.Pantry;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.mowmaster.projectcookbook.Quality.QualityHelper;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.Optional;

/**
 * What a kitchen container or measuring tool holds (projectcookbook:pantry_contents): one ingredient, how many units
 * of it (a unit is one item), and their quality (the average of what went in).
 */
public record PantryContents(Optional<Item> item, int units, int quality) {
    public static final PantryContents EMPTY = new PantryContents(Optional.empty(), 0, 0);

    public static final Codec<PantryContents> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            BuiltInRegistries.ITEM.byNameCodec().optionalFieldOf("item").forGetter(PantryContents::item),
            Codec.INT.optionalFieldOf("units", 0).forGetter(PantryContents::units),
            Codec.INT.optionalFieldOf("quality", 0).forGetter(PantryContents::quality)
    ).apply(instance, PantryContents::new));

    public static final StreamCodec<ByteBuf, PantryContents> STREAM_CODEC = ByteBufCodecs.fromCodec(CODEC);

    public boolean isEmpty() {
        return units <= 0 || item.isEmpty();
    }

    /** Whether this can join it: nothing in yet, or the same ingredient. */
    public boolean canMix(Item other) {
        return isEmpty() || item.get() == other;
    }

    /** With some more of an ingredient (its quality averaged in). */
    public PantryContents plus(Item other, int count, int otherQuality) {
        if (count <= 0) return this;
        if (isEmpty()) return new PantryContents(Optional.of(other), count, otherQuality);
        int total = units + count;
        int averaged = Math.round((float) (quality * units + otherQuality * count) / total);
        return new PantryContents(item, total, averaged);
    }

    /** With some taken out (empty when none are left). */
    public PantryContents minus(int count) {
        int left = units - count;
        return left <= 0 ? EMPTY : new PantryContents(item, left, quality);
    }

    /** These units as items (up to a stack), at their quality. */
    public ItemStack asStack(int count) {
        if (isEmpty() || count <= 0) return ItemStack.EMPTY;
        return QualityHelper.withLevel(new ItemStack(item.get(), Math.min(count, units)), quality);
    }

    public int color() {
        if (isEmpty()) return 0xFFFFFF;
        PantryIngredient ingredient = PantryIngredient.of(item.get());
        return ingredient != null ? ingredient.color() : 0xFFFFFF;
    }
}
