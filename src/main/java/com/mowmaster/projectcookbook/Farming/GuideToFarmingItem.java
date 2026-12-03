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
 * Guide to Farming. Held (either hand), it shows MowLib's reading HUD: looking at farmland or a crop, the label lists
 * the soil (nutrients, moisture, tilling, last crop, the quality a grown crop there would have; Soil.describe, from the
 * server); the paper on the left explains how soil works.
 */
public class GuideToFarmingItem extends Item implements IReadableItem {
    private static final String KEY = "soil." + PCReferences.MODID + ".guide.";

    public GuideToFarmingItem(Properties properties) {
        super(properties);
    }

    public static boolean isHeld(Player player) {
        return player.getMainHandItem().is(PCFarming.GUIDE_TO_FARMING.get()) || player.getOffhandItem().is(PCFarming.GUIDE_TO_FARMING.get());
    }

    @Override
    public @Nullable ReadingPaper read(ItemStack stack, Level level, Player player) {
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable("item." + PCReferences.MODID + ".guide_to_farming").withStyle(ChatFormatting.BOLD));
        lines.add(Component.translatable(KEY + "look").withStyle(ChatFormatting.GRAY));
        for (String topic : new String[] {"nutrients", "crops", "rotation", "water", "tilling", "fertilizer", "fallow", "skill"}) {
            lines.add(Component.translatable(KEY + topic));
        }
        return ReadingPaper.of(lines);
    }
}
