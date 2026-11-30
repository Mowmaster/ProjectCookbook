package com.mowmaster.projectcookbook.Plating;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * A meal on a plate: up to MAX_SERVINGS foods, eaten in the order they were added, and an optional garnish.
 * Finished servings stay in the list (not drawn) so the whole meal is known when it's done.
 * Stored on placed plates (PlateBlockEntity) and as a component on plate items, so a meal can be carried.
 */
public record PlateContents(List<Serving> servings, Optional<ItemStackTemplate> garnish) {
    public static final int MAX_SERVINGS = 4;

    public static final Codec<PlateContents> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Serving.CODEC.listOf().fieldOf("servings").forGetter(PlateContents::servings),
            ItemStackTemplate.CODEC.optionalFieldOf("garnish").forGetter(PlateContents::garnish)
    ).apply(instance, PlateContents::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, PlateContents> STREAM_CODEC = StreamCodec.composite(
            Serving.STREAM_CODEC.apply(ByteBufCodecs.list(MAX_SERVINGS)), PlateContents::servings,
            ByteBufCodecs.optional(ItemStackTemplate.STREAM_CODEC), PlateContents::garnish,
            PlateContents::new);

    public PlateContents {
        servings = List.copyOf(servings);
    }

    public static PlateContents of(ItemStack food, boolean portion) {
        return new PlateContents(List.of(Serving.of(food, portion)), Optional.empty());
    }

    /** Adds a food to a plate that may be empty (null). */
    public static PlateContents add(@Nullable PlateContents contents, ItemStack food, boolean portion) {
        if (contents == null) return of(food, portion);
        List<Serving> list = new ArrayList<>(contents.servings);
        list.add(Serving.of(food, portion));
        return new PlateContents(list, contents.garnish);
    }

    public static boolean canAdd(@Nullable PlateContents contents) {
        return contents == null || (contents.servings.size() < MAX_SERVINGS && !contents.isStarted());
    }

    /** The serving being eaten: the first one not finished, or null when the meal is done. */
    public @Nullable Serving current() {
        for (Serving serving : servings) {
            if (!serving.isFinished()) return serving;
        }
        return null;
    }

    public boolean isFinished() {
        return current() == null;
    }

    /** Someone has started eating: no more food can be added. */
    public boolean isStarted() {
        return servings.stream().anyMatch(s -> s.bitesTaken() > 0);
    }

    public PlateContents withCurrentBiteTaken() {
        List<Serving> list = new ArrayList<>(servings);
        for (int i = 0; i < list.size(); i++) {
            if (!list.get(i).isFinished()) {
                list.set(i, list.get(i).withBiteTaken());
                break;
            }
        }
        return new PlateContents(list, garnish);
    }

    public PlateContents withGarnish(ItemStack garnishStack) {
        return new PlateContents(servings, Optional.of(ItemStackTemplate.fromNonEmptyStack(garnishStack, 1)));
    }
}
