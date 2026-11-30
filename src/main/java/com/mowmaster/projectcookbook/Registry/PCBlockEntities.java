package com.mowmaster.projectcookbook.Registry;

import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Plating.ServingDishBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.Set;

public class PCBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, PCReferences.MODID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ServingDishBlockEntity>> SERVING_DISH = BLOCK_ENTITIES.register("serving_dish",
            () -> new BlockEntityType<>(ServingDishBlockEntity::new, Set.of(PCBlocks.SERVING_DISH.get())));

    public static void register(IEventBus eventBus) {
        BLOCK_ENTITIES.register(eventBus);
    }
}
