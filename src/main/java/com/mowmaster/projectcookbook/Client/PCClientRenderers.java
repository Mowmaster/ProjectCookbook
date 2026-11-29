package com.mowmaster.projectcookbook.Client;

import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Registry.PCBlockEntities;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid = PCReferences.MODID, value = Dist.CLIENT)
public class PCClientRenderers {
    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(PCBlockEntities.PLATE.get(), PlateRenderer::new);
        event.registerBlockEntityRenderer(PCBlockEntities.SERVING_DISH.get(), ServingDishRenderer::new);
    }
}
