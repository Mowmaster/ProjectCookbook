package com.mowmaster.projectcookbook.Client;

import com.mowmaster.mowlib.client.TimedOutlines;
import com.mowmaster.projectcookbook.PCReferences;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.util.List;

/** Client side of the cookbook's "Find ingredients": outlines the containers the server found them in, for a while. */
public final class CookbookClient {
    private CookbookClient() {}

    private static final Identifier GROUP = Identifier.fromNamespaceAndPath(PCReferences.MODID, "cookbook_found");
    private static final int COLOR = 0xFFFFD84A;
    private static final int TICKS = 20 * 15;

    public static void showFound(List<BlockPos> places) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player == null) return;
        TimedOutlines.show(GROUP, minecraft.level, places, COLOR, TICKS);
        String key = "cookbook." + PCReferences.MODID + ".";
        minecraft.player.sendOverlayMessage(places.isEmpty() ? Component.translatable(key + "found_none")
                : Component.translatable(key + "found", places.size()));
    }
}
