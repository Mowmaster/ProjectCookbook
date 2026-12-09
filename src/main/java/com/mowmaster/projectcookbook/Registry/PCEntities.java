package com.mowmaster.projectcookbook.Registry;

import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Butchery.CarcassEntity;
import com.mowmaster.projectcookbook.Butchery.HangingCarcassEntity;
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

    /** Bottles set down in the world (Brewing/BottleEntity), like plates. */
    public static final DeferredHolder<EntityType<?>, EntityType<com.mowmaster.projectcookbook.Brewing.BottleEntity>> BOTTLE = ENTITIES.registerEntityType("bottle", com.mowmaster.projectcookbook.Brewing.BottleEntity::new, MobCategory.MISC,
            builder -> builder.sized(0.35F, 0.6F).clientTrackingRange(10).updateInterval(Integer.MAX_VALUE).noLootTable().noSummon());

    /** A spice jar or measuring tool set down on a block (Pantry/PantryItemEntity). */
    public static final DeferredHolder<EntityType<?>, EntityType<com.mowmaster.projectcookbook.Pantry.PantryItemEntity>> PANTRY_ITEM = ENTITIES.registerEntityType("pantry_item", com.mowmaster.projectcookbook.Pantry.PantryItemEntity::new, MobCategory.MISC,
            builder -> builder.sized(0.4F, 0.5F).clientTrackingRange(10).updateInterval(Integer.MAX_VALUE).noLootTable().noSummon());

    /** Sharks: ocean hunters (Aquaculture/Shark), on the dolphin's body. */
    public static final DeferredHolder<EntityType<?>, EntityType<com.mowmaster.projectcookbook.Aquaculture.Shark>> SHARK = ENTITIES.registerEntityType("shark", com.mowmaster.projectcookbook.Aquaculture.Shark::new, MobCategory.WATER_CREATURE,
            builder -> builder.sized(1.2F, 0.7F).clientTrackingRange(10));

    /** Cheese wheels set down in the world (Dairy/CheeseWheelEntity), like bottles: cake-sized. */
    public static final DeferredHolder<EntityType<?>, EntityType<com.mowmaster.projectcookbook.Dairy.CheeseWheelEntity>> CHEESE_WHEEL = ENTITIES.registerEntityType("cheese_wheel", com.mowmaster.projectcookbook.Dairy.CheeseWheelEntity::new, MobCategory.MISC,
            builder -> builder.sized(0.875F, 0.5F).clientTrackingRange(10).updateInterval(Integer.MAX_VALUE).noLootTable().noSummon());

    /** A butchered mob's body on the ground; picked up as a carcass. */
    public static final DeferredHolder<EntityType<?>, EntityType<CarcassEntity>> CARCASS = ENTITIES.registerEntityType("carcass", CarcassEntity::new, MobCategory.MISC,
            builder -> builder.sized(1.0F, 0.6F).clientTrackingRange(10).noLootTable().noSummon());

    /** A carcass on a meat hook. */
    public static final DeferredHolder<EntityType<?>, EntityType<HangingCarcassEntity>> HANGING_CARCASS = ENTITIES.registerEntityType("hanging_carcass", HangingCarcassEntity::new, MobCategory.MISC,
            builder -> builder.sized(0.8F, 1.0F).clientTrackingRange(10).updateInterval(Integer.MAX_VALUE).noLootTable().noSummon());

    public static void register(IEventBus eventBus) {
        ENTITIES.register(eventBus);
    }
}
