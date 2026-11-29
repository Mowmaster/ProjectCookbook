package com.mowmaster.projectcookbook.Client;

import com.mowmaster.projectcookbook.Nutrition.FoodGroup;
import com.mowmaster.projectcookbook.Nutrition.FoodGroups;
import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Quality.QualityTier;
import com.mowmaster.projectcookbook.Quality.QualityTool;
import com.mowmaster.projectcookbook.Registry.PCDataComponents;
import com.mowmaster.projectcookbook.Registry.PCDataMaps;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Quality, food group and tool lines, right under the item name. */
@EventBusSubscriber(modid = PCReferences.MODID, value = Dist.CLIENT)
public class PCTooltipEvents {
    private static final String PREFIX = "tooltip." + PCReferences.MODID + ".";

    @SubscribeEvent
    public static void onItemTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        if (stack.isEmpty()) return;
        List<Component> lines = new ArrayList<>();

        // Only stacks that have a quality; plain vanilla items (Poor by default) don't get the line.
        Integer quality = stack.get(PCDataComponents.QUALITY.get());
        if (quality != null) {
            lines.add(Component.translatable(PREFIX + "quality", QualityTier.describe(quality)).withStyle(ChatFormatting.GRAY));
        }

        FoodGroups groups = stack.typeHolder().getData(PCDataMaps.FOOD_GROUPS);
        if (groups != null && !groups.values().isEmpty()) {
            MutableComponent list = Component.empty();
            boolean first = true;
            for (Map.Entry<FoodGroup, Float> entry : groups.values().entrySet()) {
                if (!first) list.append(Component.literal(", ").withStyle(ChatFormatting.GRAY));
                list.append(entry.getKey().displayName());
                first = false;
            }
            lines.add(Component.translatable(PREFIX + "food_groups", list).withStyle(ChatFormatting.GRAY));
        }

        QualityTool tool = stack.typeHolder().getData(PCDataMaps.QUALITY_TOOLS);
        if (tool != null) {
            lines.add(Component.translatable(PREFIX + "tool_max_quality", QualityTier.describe(tool.maxLevel())).withStyle(ChatFormatting.GRAY));
            if (tool.bonus() > 0) {
                lines.add(Component.translatable(PREFIX + "tool_bonus", tool.bonus()).withStyle(ChatFormatting.GRAY));
            }
        }

        if (!lines.isEmpty()) {
            List<Component> tooltip = event.getToolTip();
            tooltip.addAll(Math.min(1, tooltip.size()), lines);
        }
    }
}
