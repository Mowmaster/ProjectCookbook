package com.mowmaster.projectcookbook.Plating;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;

import java.util.Optional;

/**
 * What's on a plate: one food (or one portion of a dish), how many bites have been taken, and an optional garnish.
 * Stored on placed plates (PlateBlockEntity) and as a component on plate items, so a served plate can be carried.
 *
 * @param portion true for a portion served from a serving dish: it's eaten with the dish's portion values (DishData)
 */
public record PlateContents(ItemStackTemplate food, int bitesTaken, boolean portion, Optional<ItemStackTemplate> garnish) {
    public static final Codec<PlateContents> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ItemStackTemplate.CODEC.fieldOf("food").forGetter(PlateContents::food),
            Codec.intRange(0, 64).optionalFieldOf("bites_taken", 0).forGetter(PlateContents::bitesTaken),
            Codec.BOOL.optionalFieldOf("portion", false).forGetter(PlateContents::portion),
            ItemStackTemplate.CODEC.optionalFieldOf("garnish").forGetter(PlateContents::garnish)
    ).apply(instance, PlateContents::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, PlateContents> STREAM_CODEC = StreamCodec.composite(
            ItemStackTemplate.STREAM_CODEC, PlateContents::food,
            ByteBufCodecs.VAR_INT, PlateContents::bitesTaken,
            ByteBufCodecs.BOOL, PlateContents::portion,
            ByteBufCodecs.optional(ItemStackTemplate.STREAM_CODEC), PlateContents::garnish,
            PlateContents::new);

    public static PlateContents of(ItemStack food, boolean portion) {
        return new PlateContents(ItemStackTemplate.fromNonEmptyStack(food, 1), 0, portion, Optional.empty());
    }

    public ItemStack foodStack() {
        return food.create();
    }

    public PlateContents withBiteTaken() {
        return new PlateContents(food, bitesTaken + 1, portion, garnish);
    }

    public PlateContents withGarnish(ItemStack garnishStack) {
        return new PlateContents(food, bitesTaken, portion, Optional.of(ItemStackTemplate.fromNonEmptyStack(garnishStack, 1)));
    }
}
