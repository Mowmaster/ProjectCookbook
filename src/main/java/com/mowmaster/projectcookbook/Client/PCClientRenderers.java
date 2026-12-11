package com.mowmaster.projectcookbook.Client;

import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Registry.PCBlockEntities;
import com.mowmaster.projectcookbook.Registry.PCEntities;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid = PCReferences.MODID, value = Dist.CLIENT)
public class PCClientRenderers {
    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(PCEntities.PLATE.get(), PlateEntityRenderer::new);
        event.registerEntityRenderer(PCEntities.BOTTLE.get(), BottleEntityRenderer::new);
        event.registerEntityRenderer(PCEntities.PANTRY_ITEM.get(), PantryItemEntityRenderer::new);
        event.registerEntityRenderer(PCEntities.CHEESE_WHEEL.get(), CheeseWheelEntityRenderer::new);
        event.registerEntityRenderer(PCEntities.SHARK.get(), SharkRenderer::new);
        event.registerBlockEntityRenderer(PCBlockEntities.SERVING_DISH.get(), ServingDishRenderer::new);
        event.registerBlockEntityRenderer(PCBlockEntities.STOVE.get(), CooktopRenderer::new);
        event.registerBlockEntityRenderer(PCBlockEntities.OVEN_WARMER.get(), OvenWarmerRenderer::new);
        event.registerBlockEntityRenderer(PCBlockEntities.CUTTING_BOARD.get(), CuttingBoardRenderer::new);
        event.registerBlockEntityRenderer(PCBlockEntities.MIXING_BOWL.get(), MixingBowlRenderer::new);
        event.registerBlockEntityRenderer(PCBlockEntities.BUTTER_CHURN.get(), ButterChurnRenderer::new);
        event.registerBlockEntityRenderer(PCBlockEntities.SMOKER_BOX.get(), SmokerBoxRenderer::new);
        event.registerBlockEntityRenderer(PCBlockEntities.PANTRY_STORAGE.get(), PantryStorageRenderer::new);
        event.registerBlockEntityRenderer(PCBlockEntities.SPICE_RACK.get(), SpiceRackRenderer::new);
        event.registerBlockEntityRenderer(PCBlockEntities.KITCHEN_FURNITURE.get(), KitchenFurnitureRenderer::new);
        event.registerBlockEntityRenderer(PCBlockEntities.QUERN.get(), QuernRenderer::new);
        event.registerBlockEntityRenderer(PCBlockEntities.SMOKING_HOOK.get(), SmokingHookRenderer::new);
        event.registerEntityRenderer(PCEntities.CARCASS.get(), CarcassRenderer::new);
        event.registerEntityRenderer(PCEntities.HANGING_CARCASS.get(), CarcassRenderer::new);
        event.registerBlockEntityRenderer(PCBlockEntities.CURING_RACK.get(), CuringRackRenderer::new);
        event.registerBlockEntityRenderer(PCBlockEntities.GUIDE_ANIMAL.get(), GuideAnimalRenderer::new);
        event.registerBlockEntityRenderer(PCBlockEntities.COMPOST_BIN.get(), CompostBinRenderer::new);
        event.registerBlockEntityRenderer(PCBlockEntities.CROP_STICKS.get(), CropSticksRenderer::new);
        event.registerBlockEntityRenderer(PCBlockEntities.CHOPPING_BLOCK.get(), ChoppingBlockRenderer::new);
        event.registerBlockEntityRenderer(PCBlockEntities.CRUSHING_TUB.get(), CrushingTubRenderer::new);
        event.registerBlockEntityRenderer(PCBlockEntities.FRUIT_PRESS.get(), FruitPressRenderer::new);
        event.registerBlockEntityRenderer(PCBlockEntities.FERMENTING_JAR.get(), FermentingJarRenderer::new);
    }
}
