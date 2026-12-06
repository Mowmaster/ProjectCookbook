package com.mowmaster.projectcookbook.Aquaculture;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import org.jspecify.annotations.Nullable;

/**
 * Item component (projectcookbook:netted_fish): a fish scooped up in a landing net, alive: its type, its saved data
 * (its look, and its care if it's tagged) and when it was caught (it gets more stressed the longer it's out of water).
 */
public record NettedFish(Identifier type, CompoundTag data, long caughtAt) {
    public static final Codec<NettedFish> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Identifier.CODEC.fieldOf("type").forGetter(NettedFish::type),
            CompoundTag.CODEC.optionalFieldOf("data", new CompoundTag()).forGetter(NettedFish::data),
            Codec.LONG.optionalFieldOf("caught_at", 0L).forGetter(NettedFish::caughtAt)
    ).apply(instance, NettedFish::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, NettedFish> STREAM_CODEC = StreamCodec.composite(
            Identifier.STREAM_CODEC, NettedFish::type,
            ByteBufCodecs.COMPOUND_TAG, NettedFish::data,
            ByteBufCodecs.VAR_LONG, NettedFish::caughtAt,
            NettedFish::new);

    /** Takes a living fish's data (what it is, how it looks, its care), leaving out where it was. */
    public static NettedFish of(Entity fish, long now) {
        TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, fish.level().registryAccess());
        fish.saveWithoutId(output);
        CompoundTag data = output.buildResult();
        for (String key : new String[] {"Pos", "Motion", "Rotation", "UUID", "Brain", "Leash", "Passengers"}) data.remove(key);
        return new NettedFish(BuiltInRegistries.ENTITY_TYPE.getKey(fish.getType()), data, now);
    }

    public @Nullable EntityType<?> entityType() {
        return BuiltInRegistries.ENTITY_TYPE.getOptional(type).orElse(null);
    }

    /** The fish again (not yet in the world). */
    public @Nullable Entity create(Level level) {
        EntityType<?> entityType = entityType();
        if (entityType == null) return null;
        return EntityType.create(entityType, TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), data), level, EntitySpawnReason.BUCKET).orElse(null);
    }

    /** Seconds it's been out of water. */
    public long secondsOut(long now) {
        return Math.max(0, (now - caughtAt) / 20);
    }
}
