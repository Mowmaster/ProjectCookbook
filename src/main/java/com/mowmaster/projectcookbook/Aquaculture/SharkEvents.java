package com.mowmaster.projectcookbook.Aquaculture;

import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Registry.PCEntities;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.animal.AgeableWaterCreature;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;

/**
 * The shark's attributes, and where it may spawn (in water, as dolphins). Which biomes it spawns in is data: the biome
 * modifier data/projectcookbook/neoforge/biome_modifier/shark_spawns.json (oceans).
 */
@EventBusSubscriber(modid = PCReferences.MODID)
public final class SharkEvents {
    private SharkEvents() {}

    @SubscribeEvent
    public static void onAttributes(EntityAttributeCreationEvent event) {
        event.put(PCEntities.SHARK.get(), Shark.createAttributes().build());
    }

    @SubscribeEvent
    public static void onSpawnPlacements(RegisterSpawnPlacementsEvent event) {
        event.register(PCEntities.SHARK.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                (type, level, reason, pos, random) -> AgeableWaterCreature.checkSurfaceAgeableWaterCreatureSpawnRules(type, level, reason, pos, random),
                RegisterSpawnPlacementsEvent.Operation.REPLACE);
    }
}
