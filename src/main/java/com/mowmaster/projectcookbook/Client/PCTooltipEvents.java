package com.mowmaster.projectcookbook.Client;

import com.mowmaster.projectcookbook.Food.FreshState;
import com.mowmaster.projectcookbook.Food.Freshness;
import com.mowmaster.projectcookbook.Food.Temperature;
import com.mowmaster.projectcookbook.Nutrition.FoodGroup;
import com.mowmaster.projectcookbook.Nutrition.FoodGroups;
import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Plating.DishData;
import com.mowmaster.projectcookbook.Plating.Garnish;
import com.mowmaster.projectcookbook.Plating.PlateBlock;
import com.mowmaster.projectcookbook.Plating.PlateContents;
import com.mowmaster.projectcookbook.Quality.QualityTier;
import com.mowmaster.projectcookbook.Quality.QualityTool;
import com.mowmaster.projectcookbook.Registry.PCDataComponents;
import com.mowmaster.projectcookbook.Registry.PCDataMaps;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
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

        // Warm or chilled
        FreshState fresh = stack.get(PCDataComponents.FRESH.get());
        if (fresh != null) {
            Level level = event.getEntity() != null ? event.getEntity().level() : null;
            long gameTime = level != null ? level.getGameTime() : 0;
            if (fresh.isActive(gameTime)) lines.add(freshLine(fresh, gameTime));
        }

        // A served plate: what's on it
        PlateContents plated = stack.get(PCDataComponents.PLATE_CONTENTS.get());
        if (plated != null) {
            ItemStack food = plated.foodStack();
            Component name = food.getHoverName().copy().withStyle(ChatFormatting.WHITE);
            Integer level = food.get(PCDataComponents.QUALITY.get());
            if (level != null) name = Component.empty().append(name).append(" ").append(QualityTier.describe(level));
            lines.add(Component.translatable(PREFIX + (plated.portion() ? "plate_portion" : "plate_food"), name).withStyle(ChatFormatting.GRAY));
            FreshState platedFresh = food.get(PCDataComponents.FRESH.get());
            Level world = event.getEntity() != null ? event.getEntity().level() : null;
            if (platedFresh != null && world != null && platedFresh.isActive(world.getGameTime())) lines.add(freshLine(platedFresh, world.getGameTime()));
            plated.garnish().ifPresent(g -> lines.add(Component.translatable(PREFIX + "plate_garnish", g.create().getHoverName()).withStyle(ChatFormatting.GRAY)));
        }

        // Plates: presentation
        if (stack.getItem() instanceof BlockItem blockItem && blockItem.getBlock() instanceof PlateBlock plate) {
            lines.add(Component.translatable(PREFIX + "presentation", plate.tier().presentation()).withStyle(ChatFormatting.GRAY));
            if (plate.tier().isEdible()) lines.add(Component.translatable(PREFIX + "edible_plate").withStyle(ChatFormatting.DARK_GRAY));
        }

        Garnish garnish = stack.typeHolder().getData(PCDataMaps.GARNISHES);
        if (garnish != null) {
            lines.add(Component.translatable(PREFIX + "garnish", garnish.presentation()).withStyle(ChatFormatting.GRAY));
        }

        DishData dish = stack.typeHolder().getData(PCDataMaps.DISHES);
        if (dish != null) {
            lines.add(Component.translatable(PREFIX + "dish", dish.portions()).withStyle(ChatFormatting.GRAY));
        }

        if (!lines.isEmpty()) {
            List<Component> tooltip = event.getToolTip();
            tooltip.addAll(Math.min(1, tooltip.size()), lines);
        }
    }

    /** "Warm (2:30)" / "Chilled (3:10)" / "Fresh from the oven" */
    private static Component freshLine(FreshState fresh, long gameTime) {
        boolean hot = fresh.temperature() == Temperature.HOT;
        long seconds = Freshness.secondsLeft(fresh, gameTime);
        Component text = seconds < 0
                ? Component.translatable(PREFIX + "fresh_from_oven")
                : Component.translatable(PREFIX + (hot ? "warm" : "chilled"), String.format("%d:%02d", seconds / 60, seconds % 60));
        return Component.empty().append(text).withStyle(hot ? ChatFormatting.GOLD : ChatFormatting.AQUA);
    }
}
