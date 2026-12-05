package com.mowmaster.projectcookbook.Husbandry;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;

import java.util.List;

/**
 * Data map value (projectcookbook:fattening_feeds) on items: a rich feed that fattens up the listed animals for more
 * cuts of meat (AnimalCare fatness). Given once a day to grown, happy animals, several days in a row.
 */
public record FatteningFeed(List<EntityType<?>> animals) {
    public static final Codec<FatteningFeed> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            BuiltInRegistries.ENTITY_TYPE.byNameCodec().listOf().fieldOf("animals").forGetter(FatteningFeed::animals)
    ).apply(instance, FatteningFeed::new));

    public boolean feeds(EntityType<?> type) {
        return animals.contains(type);
    }

    /** Whether any feed fattens this kind of animal (bees, kept for honey, have none: no fatness for them). */
    public static boolean anyFor(EntityType<?> type) {
        for (FatteningFeed feed : BuiltInRegistries.ITEM.getDataMap(com.mowmaster.projectcookbook.Registry.PCDataMaps.FATTENING_FEEDS).values()) {
            if (feed.feeds(type)) return true;
        }
        return false;
    }
}
