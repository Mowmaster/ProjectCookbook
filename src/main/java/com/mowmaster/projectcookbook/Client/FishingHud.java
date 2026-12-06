package com.mowmaster.projectcookbook.Client;

import com.mowmaster.projectcookbook.Aquaculture.Fishing.FishFight;
import com.mowmaster.projectcookbook.Config;
import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Registry.PCAttachments;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;

/**
 * The reeling minigame on screen (Aquaculture/Fishing/FishFight), beside the crosshair (left or right: Config
 * fishingHudSide): a tall bar with the fish (its icon) sliding up and down it and the catch zone the player moves (it
 * reddens as the line strains), and the catch meter beside it. Positions ease toward the server's each frame, so
 * everything slides rather than jumps.
 */
@EventBusSubscriber(modid = PCReferences.MODID, value = Dist.CLIENT)
public final class FishingHud {
    private FishingHud() {}

    private static final int BAR_WIDTH = 14;
    private static final int BAR_HEIGHT = 110;
    private static final int METER_WIDTH = 4;
    private static final int GAP = 28;
    private static final String KEY = "fishing." + PCReferences.MODID + ".";

    // What's drawn, easing toward what the server says
    private static float shownFish = 0.5F, shownZone = 0.4F, shownProgress = 0.3F;
    private static long lastFrame;

    @SubscribeEvent
    public static void onRegisterLayers(RegisterGuiLayersEvent event) {
        event.registerAboveAll(Identifier.fromNamespaceAndPath(PCReferences.MODID, "fishing_fight"), (graphics, delta) -> draw(graphics));
    }

    private static float ease(float shown, float target, float amount) {
        return shown + (target - shown) * amount;
    }

    private static void draw(GuiGraphicsExtractor graphics) {
        Minecraft minecraft = Minecraft.getInstance();
        Player player = minecraft.player;
        if (player == null) return;
        FishFight fight = player.getExistingDataOrNull(PCAttachments.FISH_FIGHT);
        if (fight == null || !fight.active()) {
            shownFish = 0.5F;
            shownZone = 0.4F;
            shownProgress = FishFight.START_PROGRESS;
            return;
        }
        // Ease by real time so it's smooth at any frame rate
        long now = System.nanoTime();
        float seconds = lastFrame == 0 ? 0.05F : Math.min(0.1F, (now - lastFrame) / 1.0E9F);
        lastFrame = now;
        float amount = Math.min(1.0F, seconds * 14.0F);
        shownFish = ease(shownFish, fight.fishPos(), amount);
        shownZone = ease(shownZone, fight.zonePos(), amount);
        shownProgress = ease(shownProgress, fight.progress(), amount);

        boolean right = Config.FISHING_HUD_SIDE.get() == Config.HudSide.RIGHT;
        int centerX = graphics.guiWidth() / 2, centerY = graphics.guiHeight() / 2;
        int barX = right ? centerX + GAP : centerX - GAP - BAR_WIDTH;
        int top = centerY - BAR_HEIGHT / 2, bottom = top + BAR_HEIGHT;
        int meterX = right ? barX + BAR_WIDTH + 3 : barX - 3 - METER_WIDTH;

        // The bar: water
        graphics.fill(barX - 1, top - 1, barX + BAR_WIDTH + 1, bottom + 1, 0xFF1C1C1C);
        graphics.fill(barX, top, barX + BAR_WIDTH, bottom, 0xFF2A5470);
        // The catch zone: green, reddening as the line strains
        int zoneTop = bottom - Math.round((shownZone + fight.zoneSize()) * BAR_HEIGHT);
        int zoneBottom = bottom - Math.round(shownZone * BAR_HEIGHT);
        float strain = Math.min(1.0F, fight.strain());
        int red = (int) (0x50 + strain * 0xA0), green = (int) (0xD0 - strain * 0x90);
        int zoneColor = 0xB0000000 | red << 16 | green << 8 | 0x40;
        graphics.fill(barX + 1, zoneTop, barX + BAR_WIDTH - 1, zoneBottom, zoneColor);
        // The fish: its icon, sliding up and down
        int fishY = bottom - Math.round(shownFish * BAR_HEIGHT);
        ItemStack icon = new ItemStack(BuiltInRegistries.ITEM.getValue(fight.fish()));
        graphics.pose().pushMatrix();
        graphics.pose().translate(barX + BAR_WIDTH / 2.0F - 6.0F, fishY - 6.0F);
        graphics.pose().scale(0.75F, 0.75F);
        graphics.item(icon, 0, 0);
        graphics.pose().popMatrix();

        // The catch meter: fills from the bottom
        graphics.fill(meterX - 1, top - 1, meterX + METER_WIDTH + 1, bottom + 1, 0xFF1C1C1C);
        graphics.fill(meterX, top, meterX + METER_WIDTH, bottom, 0xFF3A3A3A);
        float progress = Math.max(0.0F, Math.min(1.0F, shownProgress));
        int meterColor = progress < 0.25F ? 0xFFE0352B : progress < 0.6F ? 0xFFE0B02B : 0xFF4CC23B;
        graphics.fill(meterX, bottom - Math.round(progress * BAR_HEIGHT), meterX + METER_WIDTH, bottom, meterColor);

        // A word on what to do
        String label = Component.translatable(KEY + (strain > 0.5F ? "strain" : fight.fishInZone() ? "reel" : "chase")).getString();
        int labelColor = strain > 0.5F ? 0xFFFF5040 : fight.fishInZone() ? 0xFFFFFFFF : 0xFFFFE040;
        graphics.centeredText(minecraft.font, label, barX + BAR_WIDTH / 2, bottom + 5, labelColor);
    }
}
