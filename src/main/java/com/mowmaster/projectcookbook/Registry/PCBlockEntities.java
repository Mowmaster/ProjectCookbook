package com.mowmaster.projectcookbook.Registry;

import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Plating.PlateBlockEntity;
import com.mowmaster.projectcookbook.Plating.ServingDishBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.Set;
import java.util.stream.Collectors;

public class PCBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, PCReferences.MODID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PlateBlockEntity>> PLATE = BLOCK_ENTITIES.register("plate",
            () -> new BlockEntityType<>(PlateBlockEntity::new, PCBlocks.plates().stream().map(DeferredBlock::get).collect(Collectors.<Block>toSet())));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ServingDishBlockEntity>> SERVING_DISH = BLOCK_ENTITIES.register("serving_dish",
            () -> new BlockEntityType<>(ServingDishBlockEntity::new, Set.of(PCBlocks.SERVING_DISH.get())));

    public static void register(IEventBus eventBus) {
        BLOCK_ENTITIES.register(eventBus);
    }
}
