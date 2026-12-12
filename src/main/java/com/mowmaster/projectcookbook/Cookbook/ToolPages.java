package com.mowmaster.projectcookbook.Cookbook;

import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Registry.PCAquaculture;
import com.mowmaster.projectcookbook.Registry.PCApiarist;
import com.mowmaster.projectcookbook.Registry.PCArborist;
import com.mowmaster.projectcookbook.Registry.PCBrewing;
import com.mowmaster.projectcookbook.Registry.PCButchery;
import com.mowmaster.projectcookbook.Registry.PCDairy;
import com.mowmaster.projectcookbook.Registry.PCFarming;
import com.mowmaster.projectcookbook.Registry.PCForaging;
import com.mowmaster.projectcookbook.Registry.PCHusbandry;
import com.mowmaster.projectcookbook.Registry.PCPantry;
import com.mowmaster.projectcookbook.Registry.PCPreserving;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * The cookbook's Tools tab: each tool and how it's used (what its readings used to say when it wasn't looking at anything;
 * now held tools only read what they look at), with how to switch its readings between the left side and the top HUD.
 */
public final class ToolPages {
    private ToolPages() {}

    private static final String KEY = "toolpage." + PCReferences.MODID + ".";

    public record Page(Item icon, List<Component> lines) {}

    public static List<Page> all(Player player) {
        List<Page> pages = new ArrayList<>();
        pages.add(page(PCBrewing.HYDROMETER.get(), com.mowmaster.projectcookbook.Brewing.HydrometerItem.howTo()));
        pages.add(page(PCDairy.DAIRY_THERMOMETER.get(), com.mowmaster.projectcookbook.Dairy.DairyThermometerItem.howTo()));
        pages.add(page(PCPreserving.PRESERVERS_NOTEBOOK.get(), com.mowmaster.projectcookbook.Preserving.PreserversNotebookItem.howTo()));
        pages.add(page(PCPantry.MEASURING_CUP_MD.get(), com.mowmaster.projectcookbook.Pantry.MeasuringToolItem.howTo()));
        pages.add(page(PCForaging.KNIFE_IRON.get(), com.mowmaster.projectcookbook.Foraging.ForagingKnifeItem.howTo(player, new ItemStack(PCForaging.KNIFE_IRON.get()))));
        pages.add(own(PCButchery.BUTCHER_KNIFE_IRON.get(), "butcher_knife", 4));
        pages.add(page(PCHusbandry.GUIDE_TO_ANIMAL_HUSBANDRY.get(), com.mowmaster.projectcookbook.Husbandry.GuideToAnimalHusbandryItem.howTo()));
        pages.add(page(PCAquaculture.LANDING_NET.get(), com.mowmaster.projectcookbook.Aquaculture.AquaReadings.howTo()));
        pages.add(own(PCApiarist.SMOKER_IRON.get(), "smoker", 3));
        pages.add(page(PCFarming.GUIDE_TO_FARMING.get(), com.mowmaster.projectcookbook.Farming.GuideToFarmingItem.howTo()));
        pages.add(own(PCFarming.HOE_IRON.get(), "hoe", 3));
        pages.add(own(PCFarming.WATERING_CAN_IRON.get(), "watering_can", 3));
        pages.add(own(PCArborist.AXE_IRON.get(), "axe", 3));
        return pages;
    }

    /** A tool's how-to (its first line, its name, is the page's title), and the HUD switch. */
    private static Page page(Item tool, List<Component> howTo) {
        List<Component> lines = new ArrayList<>(howTo.size() > 1 ? howTo.subList(1, howTo.size()) : List.of());
        lines.add(Component.empty());
        lines.add(hudLine());
        return new Page(tool, lines);
    }

    /** A tool with its own few lines here (toolpage.<name>.1..n). */
    private static Page own(Item tool, String name, int count) {
        List<Component> lines = new ArrayList<>();
        for (int i = 1; i <= count; i++) lines.add(Component.translatable(KEY + name + "." + i));
        lines.add(Component.empty());
        lines.add(hudLine());
        return new Page(tool, lines);
    }

    private static Component hudLine() {
        return Component.translatable(KEY + "hud", Component.keybind("key.mowlib.activate")).withStyle(ChatFormatting.DARK_AQUA);
    }
}
