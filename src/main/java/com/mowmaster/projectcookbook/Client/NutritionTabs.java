package com.mowmaster.projectcookbook.Client;

import com.mowmaster.projectcookbook.Items.FirstDraftItemRegistry;
import com.mowmaster.projectcookbook.PCReferences;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ScreenEvent;
import org.jspecify.annotations.Nullable;

/**
 * Two tabs above the survival inventory: Inventory and Nutrition. They're real widgets, added to InventoryScreen
 * when it opens and to NutritionScreen in its init, so clicks go through the screen's normal widget handling.
 * InventoryScreen's leftPos/topPos come from the access transformer; the recipe book moves the inventory sideways,
 * so the tabs are moved to match before every frame.
 */
@EventBusSubscriber(modid = PCReferences.MODID, value = Dist.CLIENT)
public final class NutritionTabs {
    public static final int INVENTORY = 0;
    public static final int NUTRITION = 1;

    static final int TAB_WIDTH = 28;
    /** Height above the panel; the selected tab reaches 2px further down to join the panel. */
    static final int TAB_HEIGHT = 24;
    private static final int TAB_SPACING = 29;

    private static final int BORDER = 0xFF000000;
    private static final int LIGHT_EDGE = 0xFFFFFFFF;
    private static final int SHADOW_EDGE = 0xFF555555;
    private static final int SELECTED = 0xFFC6C6C6;
    private static final int UNSELECTED = 0xFF9A9A9A;

    private NutritionTabs() {}

    static int tabX(int panelLeft, int tab) {
        return panelLeft + tab * TAB_SPACING;
    }

    static int tabY(int panelTop) {
        return panelTop - TAB_HEIGHT;
    }

    private static ItemStack icon(int tab) {
        return tab == INVENTORY ? new ItemStack(Items.CRAFTING_TABLE) : new ItemStack(FirstDraftItemRegistry.FIRSTDRAFT_BREAD_SOURDOUGH.get());
    }

    private static Component label(int tab) {
        return Component.translatable("nutrition." + PCReferences.MODID + (tab == INVENTORY ? ".tab.inventory" : ".tab.nutrition"));
    }

    /** Both tabs for a panel at (panelLeft, panelTop); the selected one does nothing when clicked. */
    static TabWidget[] create(int panelLeft, int panelTop, int selected, Runnable openInventory, Runnable openNutrition) {
        return new TabWidget[] {
                new TabWidget(tabX(panelLeft, INVENTORY), tabY(panelTop), INVENTORY, selected == INVENTORY, selected == INVENTORY ? null : openInventory),
                new TabWidget(tabX(panelLeft, NUTRITION), tabY(panelTop), NUTRITION, selected == NUTRITION, selected == NUTRITION ? null : openNutrition)
        };
    }

    static void openNutrition() {
        Minecraft.getInstance().gui.setScreen(new NutritionScreen());
    }

    static void openInventory() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null) minecraft.gui.setScreen(new InventoryScreen(minecraft.player));
    }

    // ---- On the survival inventory ----

    @SubscribeEvent
    public static void onScreenInit(ScreenEvent.Init.Post event) {
        if (event.getScreen() instanceof InventoryScreen inventory) {
            for (TabWidget tab : create(inventory.leftPos, inventory.topPos, INVENTORY, NutritionTabs::openInventory, NutritionTabs::openNutrition)) {
                event.addListener(tab);
            }
        }
    }

    /** Opening or closing the recipe book moves the inventory without re-initialising the screen. */
    @SubscribeEvent
    public static void onRenderPre(ScreenEvent.Render.Pre event) {
        if (event.getScreen() instanceof InventoryScreen inventory) {
            for (GuiEventListener child : inventory.children()) {
                if (child instanceof TabWidget tab) {
                    tab.setX(tabX(inventory.leftPos, tab.tab));
                    tab.setY(tabY(inventory.topPos));
                }
            }
        }
    }

    // ---- The tab widget ----

    static class TabWidget extends AbstractWidget {
        final int tab;
        private final boolean selected;
        private final @Nullable Runnable action;

        TabWidget(int x, int y, int tab, boolean selected, @Nullable Runnable action) {
            super(x, y, TAB_WIDTH, TAB_HEIGHT, label(tab));
            this.tab = tab;
            this.selected = selected;
            this.action = action;
        }

        @Override
        protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
            int x = getX();
            int y = getY();
            int bottom = y + TAB_HEIGHT + (selected ? 2 : 0);
            graphics.fill(x, y, x + TAB_WIDTH, bottom, BORDER);
            graphics.fill(x + 1, y + 1, x + TAB_WIDTH - 1, bottom, selected ? SELECTED : UNSELECTED);
            graphics.fill(x + 1, y + 1, x + TAB_WIDTH - 1, y + 2, LIGHT_EDGE);
            graphics.fill(x + 1, y + 1, x + 2, bottom, LIGHT_EDGE);
            graphics.fill(x + TAB_WIDTH - 2, y + 2, x + TAB_WIDTH - 1, bottom, SHADOW_EDGE);
            graphics.item(icon(tab), x + 6, y + 5);
            if (isHovered()) {
                graphics.setTooltipForNextFrame(Minecraft.getInstance().font, getMessage(), mouseX, mouseY);
            }
        }

        @Override
        public void onClick(MouseButtonEvent event, boolean doubleClick) {
            if (action != null) action.run();
        }

        @Override
        public void playDownSound(SoundManager soundManager) {
            if (action != null) super.playDownSound(soundManager);
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            defaultButtonNarrationText(output);
        }
    }
}
