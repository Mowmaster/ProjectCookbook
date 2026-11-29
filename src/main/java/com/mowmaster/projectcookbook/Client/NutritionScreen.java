package com.mowmaster.projectcookbook.Client;

import com.mowmaster.projectcookbook.Nutrition.FoodGroup;
import com.mowmaster.projectcookbook.Nutrition.NutritionData;
import com.mowmaster.projectcookbook.Nutrition.NutritionRules;
import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Registry.PCAttachments;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

/**
 * The Nutrition tab: a bar per food group showing its share of the diet over the last few days,
 * with a line for the target share and a darker line for the minimum (sugar: a red limit line instead),
 * then the diet status, bonus health, streak and bulking perk.
 */
public class NutritionScreen extends Screen {
    private static final String KEY = "nutrition." + PCReferences.MODID + ".";

    private static final int WIDTH = 176;
    private static final int HEIGHT = 166;

    private static final int CHART_X = 12;
    private static final int CHART_Y = 20;
    private static final int CHART_HEIGHT = 64;
    private static final int BAR_WIDTH = 16;
    private static final int BAR_STEP = 26;
    /** The share at the top of the chart; bars above it are cut off. */
    private static final float CHART_MAX_SHARE = 0.5F;

    private static final int PANEL = 0xFFC6C6C6;
    private static final int CHART_BACKGROUND = 0xFF8B8B8B;
    private static final int TEXT = 0xFF404040;
    private static final int TARGET_LINE = 0xFFFFFFFF;
    private static final int MIN_LINE = 0xFF373737;
    private static final int LIMIT_LINE = 0xFFE03030;
    private static final int GOOD = 0xFF2E8B2E;
    private static final int BAD = 0xFFB02020;

    private int left;
    private int top;

    public NutritionScreen() {
        super(Component.translatable(KEY + "title"));
    }

    @Override
    protected void init() {
        left = (width - WIDTH) / 2;
        top = (height - HEIGHT) / 2;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private static ItemStack groupIcon(FoodGroup group) {
        return new ItemStack(switch (group) {
            case GRAIN -> Items.WHEAT;
            case PROTEIN -> Items.BEEF;
            case VEGETABLE -> Items.CARROT;
            case FRUIT -> Items.APPLE;
            case DAIRY -> Items.MILK_BUCKET;
            case SUGAR -> Items.SUGAR;
        });
    }

    private static int barX(int left, FoodGroup group) {
        return left + CHART_X + group.ordinal() * BAR_STEP;
    }

    private int shareToY(float share) {
        float clamped = Math.min(share, CHART_MAX_SHARE) / CHART_MAX_SHARE;
        return top + CHART_Y + CHART_HEIGHT - Math.round(clamped * CHART_HEIGHT);
    }

    private static int percent(float share) {
        return Math.round(share * 100);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        if (minecraft.player == null) return;
        NutritionData data = minecraft.player.getData(PCAttachments.NUTRITION);
        float[] window = data.window();
        float total = NutritionRules.total(window);

        // Panel
        graphics.fill(left, top, left + WIDTH, top + HEIGHT, 0xFF000000);
        graphics.fill(left + 1, top + 1, left + WIDTH - 1, top + HEIGHT - 1, PANEL);
        graphics.fill(left + 1, top + 1, left + WIDTH - 1, top + 3, 0xFFFFFFFF);
        graphics.fill(left + 1, top + 1, left + 3, top + HEIGHT - 1, 0xFFFFFFFF);
        graphics.fill(left + WIDTH - 3, top + 3, left + WIDTH - 1, top + HEIGHT - 1, 0xFF555555);
        graphics.fill(left + 3, top + HEIGHT - 3, left + WIDTH - 1, top + HEIGHT - 1, 0xFF555555);
        NutritionTabs.draw(graphics, left, top, NutritionTabs.NUTRITION, mouseX, mouseY);

        graphics.text(font, Component.translatable(KEY + "chart_title", NutritionRules.WINDOW_DAYS), left + 8, top + 7, TEXT, false);

        // Chart
        int chartTop = top + CHART_Y;
        int chartBottom = chartTop + CHART_HEIGHT;
        graphics.fill(left + CHART_X - 4, chartTop - 2, left + CHART_X + 5 * BAR_STEP + BAR_WIDTH + 4, chartBottom + 1, CHART_BACKGROUND);

        FoodGroup hovered = null;
        for (FoodGroup group : FoodGroup.values()) {
            int x = barX(left, group);
            float share = NutritionRules.share(window, group);
            boolean ok = total > 0 && NutritionRules.isGroupOk(window, group);

            if (total > 0) {
                int barTop = shareToY(share);
                graphics.fill(x, barTop, x + BAR_WIDTH, chartBottom, group.graphColor());
                graphics.outline(x, barTop, BAR_WIDTH, chartBottom - barTop, ok ? 0xFF1E1E1E : BAD);
            }

            if (NutritionRules.isLimitGroup(group)) {
                int limitY = shareToY(NutritionRules.MAX_SUGAR_SHARE);
                graphics.fill(x - 2, limitY, x + BAR_WIDTH + 2, limitY + 1, LIMIT_LINE);
            } else {
                int minY = shareToY(NutritionRules.minShare(group));
                graphics.fill(x - 1, minY, x + BAR_WIDTH + 1, minY + 1, MIN_LINE);
                int targetY = shareToY(NutritionRules.targetShare(group));
                graphics.fill(x - 3, targetY, x + BAR_WIDTH + 3, targetY + 1, TARGET_LINE);
            }

            graphics.item(groupIcon(group), x, chartBottom + 3);

            if (mouseX >= x - 3 && mouseX < x + BAR_WIDTH + 3 && mouseY >= chartTop - 2 && mouseY < chartBottom + 19) {
                hovered = group;
            }
        }

        // Status
        int textX = left + 8;
        int textY = chartBottom + 23;
        Component status;
        if (total < NutritionRules.MIN_POINTS_PER_DAY) {
            status = Component.translatable(KEY + "status.not_enough").withStyle(ChatFormatting.DARK_GRAY);
        } else if (NutritionRules.isBalanced(window)) {
            status = Component.translatable(KEY + "status.balanced");
        } else {
            status = Component.translatable(KEY + "status.unbalanced");
        }
        int statusColor = total < NutritionRules.MIN_POINTS_PER_DAY ? TEXT : NutritionRules.isBalanced(window) ? GOOD : BAD;
        graphics.text(font, Component.translatable(KEY + "status", status), textX, textY, statusColor, false);

        graphics.text(font, Component.translatable(KEY + "bonus_health", data.bonusHearts(), NutritionRules.MAX_BONUS_HEARTS), textX, textY + 11, TEXT, false);

        Component streak = data.bonusHearts() >= NutritionRules.MAX_BONUS_HEARTS
                ? Component.translatable(KEY + "streak_max", data.streak())
                : Component.translatable(KEY + "streak", data.streak(), data.daysToNextHeart());
        graphics.text(font, streak, textX, textY + 22, TEXT, false);

        FoodGroup perk = data.perk();
        Component perkLine = perk == null
                ? Component.translatable(KEY + "perk.none")
                : Component.translatable(KEY + "perk", NutritionRules.perkName(perk));
        graphics.text(font, perkLine, textX, textY + 33, TEXT, false);
        if (perk != null && mouseX >= textX && mouseX < left + WIDTH - 8 && mouseY >= textY + 33 && mouseY < textY + 42) {
            graphics.setTooltipForNextFrame(font, NutritionRules.perkDescription(perk), mouseX, mouseY);
        }

        if (hovered != null) {
            graphics.setComponentTooltipForNextFrame(font, barTooltip(hovered, window, total), mouseX, mouseY);
        }
    }

    private static List<Component> barTooltip(FoodGroup group, float[] window, float total) {
        List<Component> lines = new ArrayList<>();
        lines.add(group.displayName());
        lines.add(Component.translatable(KEY + "tooltip.share", percent(NutritionRules.share(window, group))).withStyle(ChatFormatting.GRAY));
        if (NutritionRules.isLimitGroup(group)) {
            lines.add(Component.translatable(KEY + "tooltip.limit", percent(NutritionRules.MAX_SUGAR_SHARE)).withStyle(ChatFormatting.GRAY));
        } else {
            lines.add(Component.translatable(KEY + "tooltip.target", percent(NutritionRules.targetShare(group))).withStyle(ChatFormatting.GRAY));
            lines.add(Component.translatable(KEY + "tooltip.minimum", percent(NutritionRules.minShare(group))).withStyle(ChatFormatting.GRAY));
            lines.add(Component.translatable(KEY + "tooltip.bulk", percent(NutritionRules.targetShare(group) * NutritionRules.BULK_SHARE_OF_TARGET), NutritionRules.perkName(group)).withStyle(ChatFormatting.DARK_GRAY));
        }
        lines.add(Component.translatable(KEY + "tooltip.points", String.format("%.1f", window[group.ordinal()]), String.format("%.1f", total)).withStyle(ChatFormatting.DARK_GRAY));
        return lines;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == 0 && NutritionTabs.tabAt(left, top, event.x(), event.y()) == NutritionTabs.INVENTORY && minecraft.player != null) {
            NutritionTabs.playClick();
            minecraft.gui.setScreen(new InventoryScreen(minecraft.player));
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        // The inventory key closes this screen, like it closes the inventory.
        if (minecraft.options.keyInventory.matches(event)) {
            onClose();
            return true;
        }
        return super.keyPressed(event);
    }
}
