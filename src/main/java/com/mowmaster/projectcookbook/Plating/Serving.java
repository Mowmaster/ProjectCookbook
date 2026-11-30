package com.mowmaster.projectcookbook.Plating;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;

/**
 * One food on a plate.
 *
 * @param portion    a portion served from a serving dish: eaten with the dish's portion values (DishData)
 * @param bitesTaken bites eaten so far; the serving is finished at PlateEating.totalBites
 */
public record Serving(ItemStackTemplate food, boolean portion, int bitesTaken) {
    public static final Codec<Serving> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ItemStackTemplate.CODEC.fieldOf("food").forGetter(Serving::food),
            Codec.BOOL.optionalFieldOf("portion", false).forGetter(Serving::portion),
            Codec.intRange(0, 64).optionalFieldOf("bites_taken", 0).forGetter(Serving::bitesTaken)
    ).apply(instance, Serving::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, Serving> STREAM_CODEC = StreamCodec.composite(
            ItemStackTemplate.STREAM_CODEC, Serving::food,
            ByteBufCodecs.BOOL, Serving::portion,
            ByteBufCodecs.VAR_INT, Serving::bitesTaken,
            Serving::new);

    public static Serving of(ItemStack food, boolean portion) {
        return new Serving(ItemStackTemplate.fromNonEmptyStack(food, 1), portion, 0);
    }

    public ItemStack foodStack() {
        return food.create();
    }

    public boolean isFinished() {
        return bitesTaken >= PlateEating.totalBites(this);
    }

    public Serving withBiteTaken() {
        return new Serving(food, portion, bitesTaken + 1);
    }
}
