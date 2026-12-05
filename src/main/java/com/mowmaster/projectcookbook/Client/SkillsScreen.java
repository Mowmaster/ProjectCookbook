package com.mowmaster.projectcookbook.Client;

import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Quality.QualityTier;
import com.mowmaster.projectcookbook.Skills.Skill;
import com.mowmaster.projectcookbook.Skills.SkillData;
import com.mowmaster.projectcookbook.Skills.Skills;
import com.mowmaster.projectcookbook.Registry.PCAttachments;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * The Skills tab: each skill's mastery tier (Novice to Master, 1 to 3 stars) and a bar for the way to the next level.
 * Hover a skill for its experience and the best quality it makes.
 */
public class SkillsScreen extends Screen {
    private static final String KEY = "skill." + PCReferences.MODID + ".";

    private static final int WIDTH = 176;
    private static final int HEIGHT = Math.max(166, 26 + Skill.values().length * 20);
    private static final int ROW_Y = 20;
    private static final int ROW_HEIGHT = 20;
    private static final int BAR_X = 96;
    private static final int BAR_WIDTH = 70;
    private static final int BAR_HEIGHT = 5;

    private static final int PANEL = 0xFFC6C6C6;
    private static final int TEXT = 0xFF404040;
    private static final int BAR_BACK = 0xFF555555;
    private static final int BAR_FILL = 0xFF3FA34D;
    private static final int BAR_FULL = 0xFFE0B020;

    private int left;
    private int top;

    public SkillsScreen() {
        super(Component.translatable(KEY + "title"));
    }

    @Override
    protected void init() {
        left = (width - WIDTH) / 2;
        top = (height - HEIGHT) / 2;
        for (NutritionTabs.TabWidget tab : NutritionTabs.create(left, top, NutritionTabs.SKILLS)) {
            addRenderableWidget(tab);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        if (minecraft.player == null) return;
        SkillData data = minecraft.player.getData(PCAttachments.SKILLS);

        // Panel
        graphics.fill(left, top, left + WIDTH, top + HEIGHT, 0xFF000000);
        graphics.fill(left + 1, top + 1, left + WIDTH - 1, top + HEIGHT - 1, PANEL);
        graphics.fill(left + 1, top + 1, left + WIDTH - 1, top + 3, 0xFFFFFFFF);
        graphics.fill(left + 1, top + 1, left + 3, top + HEIGHT - 1, 0xFFFFFFFF);
        graphics.fill(left + WIDTH - 3, top + 3, left + WIDTH - 1, top + HEIGHT - 1, 0xFF555555);
        graphics.fill(left + 3, top + HEIGHT - 3, left + WIDTH - 1, top + HEIGHT - 1, 0xFF555555);
        // The tabs after the panel, so the selected tab covers the panel's top edge
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);

        graphics.text(font, title, left + 8, top + 7, TEXT, false);

        Skill hovered = null;
        Skill[] skills = Skill.values();
        for (int i = 0; i < skills.length; i++) {
            Skill skill = skills[i];
            int y = top + ROW_Y + i * ROW_HEIGHT;
            int xp = data.xp(skill);
            int level = Skills.levelFor(xp);
            graphics.item(skill.icon(), left + 8, y);
            graphics.text(font, skill.displayName(), left + 28, y, TEXT, false);
            graphics.text(font, Skills.tierName(level), left + 28, y + 9, 0xFF6A4A10, false);

            int barY = y + 6;
            float progress = Skills.progress(xp);
            graphics.fill(left + BAR_X, barY, left + BAR_X + BAR_WIDTH, barY + BAR_HEIGHT, BAR_BACK);
            graphics.fill(left + BAR_X + 1, barY + 1, left + BAR_X + 1 + Math.round((BAR_WIDTH - 2) * progress), barY + BAR_HEIGHT - 1,
                    level >= Skills.MAX_LEVEL ? BAR_FULL : BAR_FILL);

            if (mouseX >= left + 6 && mouseX < left + WIDTH - 6 && mouseY >= y - 1 && mouseY < y + ROW_HEIGHT - 2) hovered = skill;
        }

        if (hovered != null) graphics.setComponentTooltipForNextFrame(font, tooltip(hovered, data), mouseX, mouseY);
    }

    private List<Component> tooltip(Skill skill, SkillData data) {
        int xp = data.xp(skill);
        int level = Skills.levelFor(xp);
        List<Component> lines = new ArrayList<>();
        lines.add(skill.displayName().copy().append(" - ").append(Skills.tierName(level)));
        if (level < Skills.MAX_LEVEL) {
            lines.add(Component.translatable(KEY + "progress", xp - Skills.xpToReach(level), Skills.xpForNext(level)).withStyle(ChatFormatting.GRAY));
        } else {
            lines.add(Component.translatable(KEY + "mastered").withStyle(ChatFormatting.GOLD));
        }
        lines.add(Component.translatable(KEY + "quality_cap", QualityTier.describe(Math.min(QualityTier.MAX_LEVEL, level + Skills.CAP_HEAD_START))).withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable(KEY + "how." + skill.getSerializedName()).withStyle(ChatFormatting.DARK_GRAY));
        return lines;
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
