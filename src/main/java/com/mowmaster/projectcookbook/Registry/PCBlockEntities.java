package com.mowmaster.projectcookbook.Registry;

import com.mowmaster.projectcookbook.Butchery.CuringRackBlockEntity;
import com.mowmaster.projectcookbook.Cooking.CuttingBoardBlockEntity;
import com.mowmaster.projectcookbook.Cooking.OvenWarmerBlockEntity;
import com.mowmaster.projectcookbook.Cooking.StoveBlockEntity;
import com.mowmaster.projectcookbook.Farming.CompostBinBlockEntity;
import com.mowmaster.projectcookbook.Husbandry.GuideAnimalBlockEntity;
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

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<StoveBlockEntity>> STOVE = BLOCK_ENTITIES.register("stove",
            () -> new BlockEntityType<>(StoveBlockEntity::new, Set.of(PCCooking.STOVE_POOR.get(), PCCooking.STOVE_COMMON.get(), PCCooking.STOVE_FINE.get(), PCCooking.STOVE_EXQUISITE.get())));

    /** Ovens and range oven/warmers, any tier. */
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<OvenWarmerBlockEntity>> OVEN_WARMER = BLOCK_ENTITIES.register("oven_warmer",
            () -> new BlockEntityType<>(OvenWarmerBlockEntity::new, Set.of(PCCooking.OVEN_POOR.get(), PCCooking.OVEN_WARMER_COMMON.get(), PCCooking.OVEN_WARMER_FINE.get(), PCCooking.OVEN_WARMER_EXQUISITE.get())));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CuttingBoardBlockEntity>> CUTTING_BOARD = BLOCK_ENTITIES.register("cutting_board",
            () -> new BlockEntityType<>(CuttingBoardBlockEntity::new, Set.of(PCCooking.CUTTING_BOARD.get())));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.mowmaster.projectcookbook.Cooking.MixingBowlBlockEntity>> MIXING_BOWL = BLOCK_ENTITIES.register("mixing_bowl",
            () -> new BlockEntityType<>(com.mowmaster.projectcookbook.Cooking.MixingBowlBlockEntity::new, Set.of(PCCooking.MIXING_BOWL.get())));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CuringRackBlockEntity>> CURING_RACK = BLOCK_ENTITIES.register("curing_rack",
            () -> new BlockEntityType<>(CuringRackBlockEntity::new, Set.of(PCButchery.CURING_RACK.get())));

    /** Only for guide scenes (Husbandry/GuideAnimalBlock). */
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<GuideAnimalBlockEntity>> GUIDE_ANIMAL = BLOCK_ENTITIES.register("guide_animal",
            () -> new BlockEntityType<>(GuideAnimalBlockEntity::new, Set.of(PCHusbandry.GUIDE_ANIMAL.get())));

    /** The compost bin. */
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CompostBinBlockEntity>> COMPOST_BIN = BLOCK_ENTITIES.register("compost_bin",
            () -> new BlockEntityType<>(CompostBinBlockEntity::new, Set.of(PCFarming.COMPOST_BIN.get())));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.mowmaster.projectcookbook.Farming.CropSticksBlockEntity>> CROP_STICKS = BLOCK_ENTITIES.register("crop_sticks",
            () -> new BlockEntityType<>(com.mowmaster.projectcookbook.Farming.CropSticksBlockEntity::new, Set.of(PCFarming.CROP_STICKS.get(), PCFarming.CROP_BREEDER_STICKS.get())));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.mowmaster.projectcookbook.Farming.WateringCanBlockEntity>> WATERING_CAN = BLOCK_ENTITIES.register("watering_can",
            () -> new BlockEntityType<>(com.mowmaster.projectcookbook.Farming.WateringCanBlockEntity::new,
                    PCFarming.wateringCans().stream().map(can -> (net.minecraft.world.level.block.Block) can.get().getBlock()).collect(java.util.stream.Collectors.toSet())));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.mowmaster.projectcookbook.Arborist.ChoppingBlockBlockEntity>> CHOPPING_BLOCK = BLOCK_ENTITIES.register("chopping_block",
            () -> new BlockEntityType<>(com.mowmaster.projectcookbook.Arborist.ChoppingBlockBlockEntity::new, Set.of(PCArborist.CHOPPING_BLOCK.get())));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.mowmaster.projectcookbook.Arborist.CaskBlockEntity>> CASK = BLOCK_ENTITIES.register("cask",
            () -> new BlockEntityType<>(com.mowmaster.projectcookbook.Arborist.CaskBlockEntity::new, Set.of(PCArborist.CASK.get())));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.mowmaster.projectcookbook.Brewing.FermentingJarBlockEntity>> FERMENTING_JAR = BLOCK_ENTITIES.register("fermenting_jar",
            () -> new BlockEntityType<>(com.mowmaster.projectcookbook.Brewing.FermentingJarBlockEntity::new, Set.of(PCBrewing.FERMENTING_JAR.get(), PCBrewing.CLAY_JAR.get())));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.mowmaster.projectcookbook.Brewing.CrushingTubBlockEntity>> CRUSHING_TUB = BLOCK_ENTITIES.register("crushing_tub",
            () -> new BlockEntityType<>(com.mowmaster.projectcookbook.Brewing.CrushingTubBlockEntity::new, Set.of(PCBrewing.CRUSHING_TUB.get())));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.mowmaster.projectcookbook.Brewing.FruitPressBlockEntity>> FRUIT_PRESS = BLOCK_ENTITIES.register("fruit_press",
            () -> new BlockEntityType<>(com.mowmaster.projectcookbook.Brewing.FruitPressBlockEntity::new, Set.of(PCBrewing.FRUIT_PRESS.get())));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.mowmaster.projectcookbook.Brewing.AlcoholStillBlockEntity>> ALCOHOL_STILL = BLOCK_ENTITIES.register("alcohol_still",
            () -> new BlockEntityType<>(com.mowmaster.projectcookbook.Brewing.AlcoholStillBlockEntity::new, Set.of(PCBrewing.ALCOHOL_STILL.get())));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.mowmaster.projectcookbook.Apiarist.ExpandedHiveBlockEntity>> EXPANDED_HIVE = BLOCK_ENTITIES.register("expanded_hive",
            () -> new BlockEntityType<>(com.mowmaster.projectcookbook.Apiarist.ExpandedHiveBlockEntity::new, Set.of(PCApiarist.EXPANDED_HIVE.get())));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.mowmaster.projectcookbook.Pantry.PantryStorageBlockEntity>> PANTRY_STORAGE = BLOCK_ENTITIES.register("pantry_storage",
            () -> new BlockEntityType<>(com.mowmaster.projectcookbook.Pantry.PantryStorageBlockEntity::new,
                    Set.of(PCPantry.STORAGE_CANISTER_SM.get(), PCPantry.STORAGE_BAG_SM.get(), PCPantry.STORAGE_BAG_LG.get())));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.mowmaster.projectcookbook.Pantry.KitchenFurnitureBlockEntity>> KITCHEN_FURNITURE = BLOCK_ENTITIES.register("kitchen_furniture",
            () -> new BlockEntityType<>(com.mowmaster.projectcookbook.Pantry.KitchenFurnitureBlockEntity::new, Set.of(PCPantry.CABINET.get(), PCPantry.COUNTER.get())));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.mowmaster.projectcookbook.Milling.QuernBlockEntity>> QUERN = BLOCK_ENTITIES.register("quern",
            () -> new BlockEntityType<>(com.mowmaster.projectcookbook.Milling.QuernBlockEntity::new, Set.of(PCPantry.QUERN.get())));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.mowmaster.projectcookbook.Pantry.SpiceRackBlockEntity>> SPICE_RACK = BLOCK_ENTITIES.register("spice_rack",
            () -> new BlockEntityType<>(com.mowmaster.projectcookbook.Pantry.SpiceRackBlockEntity::new, Set.of(PCPantry.SPICE_RACK_SM.get(), PCPantry.SPICE_RACK_LG.get())));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.mowmaster.projectcookbook.Smoking.SmokerBoxBlockEntity>> SMOKER_BOX = BLOCK_ENTITIES.register("smoker_box",
            () -> new BlockEntityType<>(com.mowmaster.projectcookbook.Smoking.SmokerBoxBlockEntity::new, Set.of(PCSmoking.SMOKER_BOX.get())));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.mowmaster.projectcookbook.Smoking.SmokingHookBlockEntity>> SMOKING_HOOK = BLOCK_ENTITIES.register("smoking_hook",
            () -> new BlockEntityType<>(com.mowmaster.projectcookbook.Smoking.SmokingHookBlockEntity::new, Set.of(PCSmoking.SMOKING_HOOK.get())));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.mowmaster.projectcookbook.Smoking.SmokerFireboxBlockEntity>> SMOKER_FIREBOX = BLOCK_ENTITIES.register("smoker_firebox",
            () -> new BlockEntityType<>(com.mowmaster.projectcookbook.Smoking.SmokerFireboxBlockEntity::new, Set.of(PCSmoking.SMOKER_FIREBOX.get())));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.mowmaster.projectcookbook.Dairy.ButterChurnBlockEntity>> BUTTER_CHURN = BLOCK_ENTITIES.register("butter_churn",
            () -> new BlockEntityType<>(com.mowmaster.projectcookbook.Dairy.ButterChurnBlockEntity::new, Set.of(PCDairy.BUTTER_CHURN.get())));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.mowmaster.projectcookbook.Dairy.CheesePressBlockEntity>> CHEESE_PRESS = BLOCK_ENTITIES.register("cheese_press",
            () -> new BlockEntityType<>(com.mowmaster.projectcookbook.Dairy.CheesePressBlockEntity::new, Set.of(PCDairy.CHEESE_PRESS.get())));

    public static void register(IEventBus eventBus) {
        BLOCK_ENTITIES.register(eventBus);
    }
}
