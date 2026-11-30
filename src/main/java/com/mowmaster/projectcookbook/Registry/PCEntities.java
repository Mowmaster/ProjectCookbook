package com.mowmaster.projectcookbook.Registry;

import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Plating.PlateEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class PCEntities {
    public static final DeferredRegister.Entities ENTITIES = DeferredRegister.createEntities(PCReferences.MODID);

    /** Plates set down in the world. Like item frames, they only send updates when something changes. */
    public static final DeferredHolder<EntityType<?>, EntityType<PlateEntity>> PLATE = ENTITIES.registerEntityType("plate", PlateEntity::new, MobCategory.MISC,
            builder -> builder.sized(0.75F, 0.125F).clientTrackingRange(10).updateInterval(Integer.MAX_VALUE).noLootTable().noSummon());

    public static void register(IEventBus eventBus) {
        ENTITIES.register(eventBus);
    }
}
