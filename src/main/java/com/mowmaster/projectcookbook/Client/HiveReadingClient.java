package com.mowmaster.projectcookbook.Client;

import com.mowmaster.projectcookbook.Apiarist.HiveReadings;
import com.mowmaster.projectcookbook.PCReferences;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

import java.util.Objects;

/** While holding a smoker, asks the server about the hive (or apiary) being looked at (HiveReadings). */
@EventBusSubscriber(modid = PCReferences.MODID, value = Dist.CLIENT)
public final class HiveReadingClient {
    private HiveReadingClient() {}

    private static final int ASK_EVERY = 10;
    private static BlockPos lastAsked;
    private static int ticks;

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.level == null || !HiveReadings.isHeld(minecraft.player)) {
            lastAsked = null;
            return;
        }
        ticks++;
        BlockPos hive = HiveReadings.lookedAt(minecraft.player);
        if (hive == null) {
            lastAsked = null;
            return;
        }
        if (!Objects.equals(hive, lastAsked) || ticks % ASK_EVERY == 0) {
            lastAsked = hive;
            ClientPacketDistributor.sendToServer(new HiveReadings.Request(hive));
        }
    }
}
