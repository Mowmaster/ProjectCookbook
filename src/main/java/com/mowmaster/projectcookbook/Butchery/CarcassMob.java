package com.mowmaster.projectcookbook.Butchery;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.mowmaster.projectcookbook.Registry.PCDataMaps;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.storage.TagValueOutput;
import org.jspecify.annotations.Nullable;

/**
 * Item component (projectcookbook:carcass): which mob a carcass is, and its saved data, so carcasses look like the
 * mob that died (its variant, colour...) wherever they're drawn.
 */
public record CarcassMob(Identifier type, CompoundTag data) {
    public static final Codec<CarcassMob> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Identifier.CODEC.fieldOf("type").forGetter(CarcassMob::type),
            CompoundTag.CODEC.optionalFieldOf("data", new CompoundTag()).forGetter(CarcassMob::data)
    ).apply(instance, CarcassMob::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, CarcassMob> STREAM_CODEC = StreamCodec.composite(
            Identifier.STREAM_CODEC, CarcassMob::type,
            ByteBufCodecs.COMPOUND_TAG, CarcassMob::data,
            CarcassMob::new);

    /** Saves a dead mob's look: its data, without what only matters to a living mob in the world. */
    public static CarcassMob of(Entity mob) {
        TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, mob.level().registryAccess());
        mob.saveWithoutId(output);
        CompoundTag data = output.buildResult();
        for (String key : new String[] {"Pos", "Motion", "Rotation", "UUID", "Brain", "Attributes", "active_effects", "Leash", "Passengers", "equipment", "ArmorItems", "HandItems"}) {
            data.remove(key);
        }
        return new CarcassMob(BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()), data);
    }

    public @Nullable EntityType<?> entityType() {
        return BuiltInRegistries.ENTITY_TYPE.getOptional(type).orElse(null);
    }

    public @Nullable CarcassData butchering() {
        EntityType<?> entityType = entityType();
        return entityType == null ? null : entityType.builtInRegistryHolder().getData(PCDataMaps.CARCASSES);
    }
}
