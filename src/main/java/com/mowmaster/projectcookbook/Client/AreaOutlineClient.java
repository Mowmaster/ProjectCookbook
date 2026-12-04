package com.mowmaster.projectcookbook.Client;

import com.mowmaster.mowlib.client.TimedOutlines;
import com.mowmaster.projectcookbook.Farming.CompostItem;
import com.mowmaster.projectcookbook.Farming.CookbookHoeItem;
import com.mowmaster.projectcookbook.Farming.SoilReadings;
import com.mowmaster.projectcookbook.Farming.WateringCanItem;
import com.mowmaster.projectcookbook.PCReferences;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * Outlines the farmland a watering can (blue), or a Cookbook hoe with compost in the off hand (brown), would affect
 * around the farmland being looked at (MowLib's TimedOutlines).
 */
@EventBusSubscriber(modid = PCReferences.MODID, value = Dist.CLIENT)
public final class AreaOutlineClient {
    private AreaOutlineClient() {}

    private static final Identifier GROUP = Identifier.fromNamespaceAndPath(PCReferences.MODID, "farming_area");
    private static final int WATER_COLOR = 0xFF3F76E4;
    private static final int COMPOST_COLOR = 0xFF8B5A2B;

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        Player player = minecraft.player;
        if (player == null || minecraft.level == null) return;
        ItemStack held = player.getMainHandItem();
        int radius;
        int color;
        if (held.getItem() instanceof WateringCanItem can) {
            radius = can.radius();
            color = WATER_COLOR;
        } else if (held.getItem() instanceof CookbookHoeItem hoe && (player.getOffhandItem().getItem() instanceof CompostItem || player.getOffhandItem().getItem() instanceof com.mowmaster.projectcookbook.Farming.CompostBagItem)) {
            radius = hoe.radius();
            color = COMPOST_COLOR;
        } else {
            TimedOutlines.clear(GROUP);
            return;
        }
        BlockPos center = SoilReadings.lookedAtFarmland(player);
        if (center == null) {
            TimedOutlines.clear(GROUP);
            return;
        }
        TimedOutlines.show(GROUP, minecraft.level, WateringCanItem.area(minecraft.level, center, radius), color, 2);
    }
}
