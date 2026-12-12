package com.mowmaster.projectcookbook.Farming;

import com.mowmaster.mowlib.reading.IReadableItem;
import com.mowmaster.mowlib.reading.ReadingPaper;
import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Registry.PCFarming;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Guide to Farming. Held (either hand), it shows MowLib's reading HUD: the paper on the left shows the soil of the
 * farmland or crop being looked at (nutrients, moisture, tilling, last crop, the quality a grown crop there would have;
 * Soil.describe, from the server through SoilReadings), or how advanced farming works when looking at anything else.
 */
public class GuideToFarmingItem extends Item implements IReadableItem, com.mowmaster.projectcookbook.Hud.IToolHud {
    private static final String KEY = "soil." + PCReferences.MODID + ".guide.";

    public GuideToFarmingItem(Properties properties) {
        super(properties);
    }

    public static boolean isHeld(Player player) {
        return player.getMainHandItem().is(PCFarming.GUIDE_TO_FARMING.get()) || player.getOffhandItem().is(PCFarming.GUIDE_TO_FARMING.get());
    }

    @Override
    public boolean readWhenHeld(ItemStack stack) {
        // Not in compact mode: then nothing of it on the left (not even its tooltip)
        return com.mowmaster.projectcookbook.Hud.ToolHud.paperShown(HUD_KEY);
    }

    @Override
    public @Nullable ReadingPaper read(ItemStack stack, Level level, Player player) {
        if (com.mowmaster.projectcookbook.Hud.ToolHud.compact(player, HUD_KEY)) return null;
        List<Component> soil = SoilReadings.lookedAtLines(player);
        // Not looking at soil: nothing (how farming works is in the cookbook's Tools)
        return soil.isEmpty() ? null : ReadingPaper.of(soil);
    }

    /** How farming works (the cookbook's Tools tab). */
    public static List<Component> howTo() {
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable("item." + PCReferences.MODID + ".guide_to_farming").withStyle(ChatFormatting.BOLD));
        lines.add(Component.translatable(KEY + "look").withStyle(ChatFormatting.GRAY));
        for (String topic : new String[] {"hoe", "nutrients", "crops", "rotation", "water", "compost", "spread", "fallow", "fertilizer", "sticks", "breeding", "skill"}) {
            lines.add(Component.translatable(KEY + topic));
        }
        return lines;
    }

    // ---- Compact HUD (Hud/ToolHud: MowLib's activate key flips this kind of tool between the paper and the top HUD) ----

    public static final String HUD_KEY = "farming";

    @Override
    public String hudKey() {
        return HUD_KEY;
    }

    @Override
    public @Nullable List<com.mowmaster.projectcookbook.Hud.HudLine> compact(ItemStack stack, Level level, Player player) {
        var soil = SoilReadings.lookedAtCompactLines(player);
        return soil.isEmpty() ? null : soil;
    }
}
