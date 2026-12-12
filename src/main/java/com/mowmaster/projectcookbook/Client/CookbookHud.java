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
 * while you cook. Where and how big: client config (cookbookPosition, cookbookX/Y, cookbookScale; by default the middle of
 * the left edge, at 90%), placed with MowLib's HudAnchor. It has the left side to itself: while it's held, the tools'
 * papers go to the compact top HUD instead (Hud/ToolHud, Client/CompactHud). Hidden while the cookbook screen is open.
 */
@EventBusSubscriber(modid = PCReferences.MODID, value = Dist.CLIENT)
public final class CookbookHud {
    private CookbookHud() {}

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
        float scale = com.mowmaster.projectcookbook.Config.COOKBOOK_SCALE.get() / 100.0F;
        HudAnchor anchor = com.mowmaster.projectcookbook.Config.COOKBOOK_ANCHOR.get();
        int width = Math.round(CookbookBook.WIDTH * scale);
        int height = Math.round(CookbookBook.TOTAL_HEIGHT * scale);
        int x = HudAnchor.keepOnScreen(anchor.x(graphics.guiWidth(), width) + com.mowmaster.projectcookbook.Config.COOKBOOK_X.get(), width, graphics.guiWidth());
        int y = HudAnchor.keepOnScreen(anchor.y(graphics.guiHeight(), height) + com.mowmaster.projectcookbook.Config.COOKBOOK_Y.get(), height, graphics.guiHeight());
        graphics.pose().pushMatrix();
        graphics.pose().translate(x, y);
        graphics.pose().scale(scale, scale);
        CookbookBook.draw(graphics, minecraft.font, -1, -1, CookbookItem.selected(book));
        graphics.pose().popMatrix();
    }
}
