package com.mowmaster.projectcookbook.Client;

import com.mowmaster.projectcookbook.Aquaculture.Fishing.FishFight;
import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Registry.PCAttachments;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;

/**
 * The fishing fight on screen (Aquaculture/Fishing/FishFight), above the hotbar: the line's tension (snaps at the
 * right end; red as it nears it), how far the fish has been brought in, how hard it's pulling, and a warning when the
 * line's gone slack.
 */
@EventBusSubscriber(modid = PCReferences.MODID, value = Dist.CLIENT)
public final class FishingHud {
    private FishingHud() {}

    private static final int WIDTH = 120;
    private static final String KEY = "fishing." + PCReferences.MODID + ".";

    @SubscribeEvent
    public static void onRegisterLayers(RegisterGuiLayersEvent event) {
        event.registerAboveAll(Identifier.fromNamespaceAndPath(PCReferences.MODID, "fishing_fight"), (graphics, delta) -> draw(graphics));
    }

    private static void draw(GuiGraphicsExtractor graphics) {
        Minecraft minecraft = Minecraft.getInstance();
        Player player = minecraft.player;
        if (player == null) return;
        FishFight fight = player.getExistingDataOrNull(PCAttachments.FISH_FIGHT);
        if (fight == null || !fight.active()) return;
        int x = (graphics.guiWidth() - WIDTH) / 2;
        int y = graphics.guiHeight() - 72;

        // Tension: green, then yellow, then red as it nears snapping
        float tension = Math.min(1.0F, fight.tension());
        int tensionColor = tension > 0.8F ? 0xFFE0352B : tension > 0.55F ? 0xFFE0B02B : 0xFF4CC23B;
        bar(graphics, x, y, tension, tensionColor);
        // The fish's pull, a marker riding on the tension bar
        int pullX = x + Math.round(fight.pull() * (WIDTH - 2));
        graphics.fill(pullX, y - 2, pullX + 2, y + 7, 0xFFFFFFFF);
        // Progress: how far it's been reeled in
        bar(graphics, x, y + 10, Math.min(1.0F, fight.progress()), 0xFF3B8CE0);

        var font = minecraft.font;
        boolean slack = fight.slack() > FishFight.SLACK_LIMIT / 3;
        String label = Component.translatable(KEY + (slack ? "slack" : tension > 0.8F ? "strain" : "reel")).getString();
        int labelColor = slack ? 0xFFFFE040 : tension > 0.8F ? 0xFFFF5040 : 0xFFFFFFFF;
        graphics.centeredText(font, label, graphics.guiWidth() / 2, y - 12, labelColor);
    }

    private static void bar(GuiGraphicsExtractor graphics, int x, int y, float fill, int color) {
        graphics.fill(x - 1, y - 1, x + WIDTH + 1, y + 6, 0xFF000000);
        graphics.fill(x, y, x + WIDTH, y + 5, 0xFF3A3A3A);
        graphics.fill(x, y, x + Math.round(fill * WIDTH), y + 5, color);
    }
}
