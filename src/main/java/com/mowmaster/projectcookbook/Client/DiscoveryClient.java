package com.mowmaster.projectcookbook.Client;

import com.mowmaster.projectcookbook.Hud.Discovery;
import com.mowmaster.projectcookbook.PCReferences;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.CreativeModeTabs;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * Keeps Discovery.clientDiscovered in step with this player's discovery, and when it changes, has the creative tabs
 * rebuilt (ours are empty, so hidden, until the mod is found): building them with the operator-items setting each way
 * makes sure they rebuild; then the creative search is refilled to match.
 */
@EventBusSubscriber(modid = PCReferences.MODID, value = Dist.CLIENT)
public final class DiscoveryClient {
    private DiscoveryClient() {}

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        boolean found = player != null && Discovery.isDiscovered(player);
        if (found == Discovery.clientDiscovered) return;
        Discovery.clientDiscovered = found;
        if (player == null || minecraft.level == null) return;
        var features = player.connection.enabledFeatures();
        var registries = minecraft.level.registryAccess();
        CreativeModeTabs.tryRebuildTabContents(features, true, registries);
        CreativeModeTabs.tryRebuildTabContents(features, false, registries);

        // The creative screen only refills its search when it rebuilds the tabs itself, and they're up to date now, so
        // refill it here (as the screen does), or searching finds nothing
        var searchTrees = player.connection.searchTrees();
        if (searchTrees != null) {
            java.util.List<net.minecraft.world.item.ItemStack> items = java.util.List.copyOf(CreativeModeTabs.searchTab().getDisplayItems());
            searchTrees.updateCreativeTooltips(registries, items);
            searchTrees.updateCreativeTags(items);
        }
    }
}
