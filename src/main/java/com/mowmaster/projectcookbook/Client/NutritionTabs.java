package com.mowmaster.projectcookbook.Client;

import com.mowmaster.projectcookbook.Items.FirstDraftItemRegistry;
import com.mowmaster.projectcookbook.PCReferences;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ScreenEvent;

/**
 * Two tabs above the survival inventory: Inventory and Nutrition. Drawn on InventoryScreen (whose leftPos/topPos the
 * access transformer makes public) and on NutritionScreen, at the same place so switching looks like changing tabs.
 */
@EventBusSubscriber(modid = PCReferences.MODID, value = Dist.CLIENT)
public final class NutritionTabs {
    public static final int INVENTORY = 0;
    public static final int NUTRITION = 1;

    static final int TAB_WIDTH = 28;
    static final int TAB_HEIGHT = 28;
    private static final int TAB_SPACING = 29;

    private static final int BORDER = 0xFF000000;
    private static final int LIGHT_EDGE = 0xFFFFFFFF;
    private static final int SHADOW_EDGE = 0xFF555555;
    private static final int SELECTED = 0xFFC6C6C6;
    private static final int UNSELECTED = 0xFF9A9A9A;

    private NutritionTabs() {}

    private static ItemStack icon(int tab) {
        return tab == INVENTORY ? new ItemStack(Items.CRAFTING_TABLE) : new ItemStack(FirstDraftItemRegistry.FIRSTDRAFT_BREAD_SOURDOUGH.get());
    }

    private static Component label(int tab) {
        return Component.translatable(tab == INVENTORY ? "nutrition." + PCReferences.MODID + ".tab.inventory" : "nutrition." + PCReferences.MODID + ".tab.nutrition");
    }

    private static int tabX(int panelLeft, int tab) {
        return panelLeft + tab * TAB_SPACING;
    }

    private static int tabY(int panelTop) {
        return panelTop - TAB_HEIGHT + 4;
    }

    /** The tab under the mouse, or -1. */
    public static int tabAt(int panelLeft, int panelTop, double mouseX, double mouseY) {
        int y = tabY(panelTop);
        if (mouseY < y || mouseY >= panelTop) return -1;
        for (int tab = INVENTORY; tab <= NUTRITION; tab++) {
            int x = tabX(panelLeft, tab);
            if (mouseX >= x && mouseX < x + TAB_WIDTH) return tab;
        }
        return -1;
    }

    public static void draw(GuiGraphicsExtractor graphics, int panelLeft, int panelTop, int selected, int mouseX, int mouseY) {
        int y = tabY(panelTop);
        for (int tab = INVENTORY; tab <= NUTRITION; tab++) {
            int x = tabX(panelLeft, tab);
            boolean isSelected = tab == selected;
            // The selected tab reaches 2px into the panel, covering its top border so the two look joined.
            int bottom = isSelected ? panelTop + 2 : panelTop;
            graphics.fill(x, y, x + TAB_WIDTH, bottom, BORDER);
            graphics.fill(x + 1, y + 1, x + TAB_WIDTH - 1, bottom, isSelected ? SELECTED : UNSELECTED);
            graphics.fill(x + 1, y + 1, x + TAB_WIDTH - 1, y + 2, LIGHT_EDGE);
            graphics.fill(x + 1, y + 1, x + 2, bottom, LIGHT_EDGE);
            graphics.fill(x + TAB_WIDTH - 2, y + 2, x + TAB_WIDTH - 1, bottom, SHADOW_EDGE);
            graphics.item(icon(tab), x + 6, y + 6);
        }
        int hovered = tabAt(panelLeft, panelTop, mouseX, mouseY);
        if (hovered >= 0) {
            graphics.setTooltipForNextFrame(Minecraft.getInstance().font, label(hovered), mouseX, mouseY);
        }
    }

    static void playClick() {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
    }

    // ---- On the survival inventory ----

    @SubscribeEvent
    public static void onRenderPost(ScreenEvent.Render.Post event) {
        if (event.getScreen() instanceof InventoryScreen inventory) {
            draw(event.getGuiGraphics(), inventory.leftPos, inventory.topPos, INVENTORY, event.getMouseX(), event.getMouseY());
        }
    }

    @SubscribeEvent
    public static void onMousePressed(ScreenEvent.MouseButtonPressed.Pre event) {
        if (event.getButton() != 0 || !(event.getScreen() instanceof InventoryScreen inventory)) return;
        if (tabAt(inventory.leftPos, inventory.topPos, event.getMouseX(), event.getMouseY()) == NUTRITION) {
            playClick();
            Minecraft.getInstance().gui.setScreen(new NutritionScreen());
            event.setCanceled(true);
        }
    }
}
