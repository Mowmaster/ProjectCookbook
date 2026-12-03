package com.mowmaster.projectcookbook.Client;

import com.mowmaster.projectcookbook.Farming.SoilReadings;
import com.mowmaster.projectcookbook.PCReferences;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

import java.util.Objects;

/** While holding the Guide to Farming or a Cookbook hoe, asks the server about the soil being looked at (SoilReadings). */
@EventBusSubscriber(modid = PCReferences.MODID, value = Dist.CLIENT)
public final class SoilReadingClient {
    private SoilReadingClient() {}

    private static final int ASK_EVERY = 10;
    private static BlockPos lastAsked;
    private static int ticks;

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.level == null || !SoilReadings.readsSoil(minecraft.player)) {
            lastAsked = null;
            return;
        }
        ticks++;
        BlockPos farmland = SoilReadings.lookedAtFarmland(minecraft.player);
        if (farmland == null) {
            lastAsked = null;
            return;
        }
        // Straight away for a new spot, then twice a second
        if (!Objects.equals(farmland, lastAsked) || ticks % ASK_EVERY == 0) {
            lastAsked = farmland;
            ClientPacketDistributor.sendToServer(new SoilReadings.Request(farmland));
        }
    }
}
