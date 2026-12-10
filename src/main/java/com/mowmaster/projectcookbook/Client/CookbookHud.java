package com.mowmaster.projectcookbook.Client;

import com.mowmaster.mowlib.client.HudAnchor;
import com.mowmaster.projectcookbook.Cookbook.CookbookItem;
import com.mowmaster.projectcookbook.PCReferences;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/**
 * The cookbook drawn at the side of the screen while held in either hand (main hand first), so you can read a recipe
 * while you cook: the middle of the right edge (the reading HUD has the left), at SCALE. Hidden while the cookbook screen is open.
 */
@EventBusSubscriber(modid = PCReferences.MODID, value = Dist.CLIENT)
public final class CookbookHud {
    private CookbookHud() {}

    private static final float SCALE = 0.45F;

    @SubscribeEvent
    public static void registerLayer(RegisterGuiLayersEvent event) {
        event.registerBelow(VanillaGuiLayers.CHAT, Identifier.fromNamespaceAndPath(PCReferences.MODID, "cookbook"), (graphics, delta) -> draw(graphics));
    }

    private static void draw(GuiGraphicsExtractor graphics) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.gui.screen() instanceof CookbookScreen) return;
        ItemStack book = player.getMainHandItem().getItem() instanceof CookbookItem ? player.getMainHandItem() : player.getOffhandItem();
        if (!(book.getItem() instanceof CookbookItem)) return;
        int width = Math.round(CookbookBook.WIDTH * SCALE);
        int height = Math.round(CookbookBook.TOTAL_HEIGHT * SCALE);
        int x = HudAnchor.keepOnScreen(HudAnchor.MIDDLE_RIGHT.x(graphics.guiWidth(), width), width, graphics.guiWidth());
        int y = HudAnchor.keepOnScreen(HudAnchor.MIDDLE_RIGHT.y(graphics.guiHeight(), height), height, graphics.guiHeight());
        graphics.pose().pushMatrix();
        graphics.pose().translate(x, y);
        graphics.pose().scale(SCALE, SCALE);
        CookbookBook.draw(graphics, minecraft.font, -1, -1, CookbookItem.selected(book));
        graphics.pose().popMatrix();
    }
}
