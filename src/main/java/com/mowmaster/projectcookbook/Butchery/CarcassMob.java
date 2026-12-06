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
 * Item component (projectcookbook:carcass): which mob a carcass is, its saved data (so carcasses look like the mob that
 * died, its variant, colour, size... wherever they're drawn), and whether it was young: a calf or lamb is butchered
 * from projectcookbook:baby_carcasses instead (veal, lamb, rennet).
 */
public record CarcassMob(Identifier type, CompoundTag data, boolean baby) {
    public static final Codec<CarcassMob> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Identifier.CODEC.fieldOf("type").forGetter(CarcassMob::type),
            CompoundTag.CODEC.optionalFieldOf("data", new CompoundTag()).forGetter(CarcassMob::data),
            Codec.BOOL.optionalFieldOf("baby", false).forGetter(CarcassMob::baby)
    ).apply(instance, CarcassMob::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, CarcassMob> STREAM_CODEC = StreamCodec.composite(
            Identifier.STREAM_CODEC, CarcassMob::type,
            ByteBufCodecs.COMPOUND_TAG, CarcassMob::data,
            ByteBufCodecs.BOOL, CarcassMob::baby,
            CarcassMob::new);

    /** Saves a dead mob's look: its data, without what only matters to a living mob in the world. */
    public static CarcassMob of(Entity mob) {
        TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, mob.level().registryAccess());
        mob.saveWithoutId(output);
        CompoundTag data = output.buildResult();
        for (String key : new String[] {"Pos", "Motion", "Rotation", "UUID", "Brain", "Attributes", "active_effects", "Leash", "Passengers", "equipment", "ArmorItems", "HandItems"}) {
            data.remove(key);
        }
        boolean baby = mob instanceof net.minecraft.world.entity.LivingEntity living && living.isBaby();
        return new CarcassMob(BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()), data, baby);
    }

    public @Nullable EntityType<?> entityType() {
        return BuiltInRegistries.ENTITY_TYPE.getOptional(type).orElse(null);
    }

    /** How it's butchered: the young animal's data for a calf or lamb, the grown one's otherwise. */
    public @Nullable CarcassData butchering() {
        EntityType<?> entityType = entityType();
        return entityType == null ? null : butchering(entityType, baby);
    }

    public static @Nullable CarcassData butchering(EntityType<?> entityType, boolean baby) {
        return entityType.builtInRegistryHolder().getData(baby ? PCDataMaps.BABY_CARCASSES : PCDataMaps.CARCASSES);
    }
}
