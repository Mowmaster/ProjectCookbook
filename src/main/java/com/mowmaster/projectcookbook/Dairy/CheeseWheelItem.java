package com.mowmaster.projectcookbook.Dairy;

import com.mowmaster.projectcookbook.Brewing.Ageing;
import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Quality.QualityHelper;
import com.mowmaster.projectcookbook.Registry.PCDataComponents;
import com.mowmaster.projectcookbook.Registry.PCDairy;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * A cheese wheel from the cheese press (Cheese: its milk, the day it was pressed, salt, quality). It ages as it's kept,
 * its quality following its age (kept up to date while it's in an inventory). Cut it on a cutting board into wedges,
 * which take its quality. Wax it (with a honeycomb, in crafting) to keep it from ever going mouldy.
 */
public class CheeseWheelItem extends Item {
    public CheeseWheelItem(Properties properties) {
        super(properties);
    }

    public static @Nullable Cheese cheese(ItemStack stack) {
        return stack.get(PCDataComponents.CHEESE.get());
    }

    public static boolean isWaxed(ItemStack stack) {
        return stack.has(PCDataComponents.WAXED.get());
    }

    /** A wheel pressed today. */
    public static ItemStack of(Cheese cheese) {
        ItemStack wheel = new ItemStack(PCDairy.CHEESE_WHEEL.get());
        wheel.set(PCDataComponents.CHEESE.get(), cheese);
        return QualityHelper.withLevel(wheel, cheese.qualityNow(cheese.madeDay(), false));
    }

    /** "Goat Cheese Wheel" (its age and state are in the tooltip). */
    @Override
    public Component getName(ItemStack stack) {
        Cheese cheese = cheese(stack);
        if (cheese == null) return super.getName(stack);
        return Component.translatable("item." + PCReferences.MODID + ".cheese_wheel.named", cheese.kind().displayName());
    }

    /** Keeps its quality (what wedges cut from it get) following its age. */
    @Override
    public void inventoryTick(ItemStack stack, ServerLevel level, Entity entity, @Nullable EquipmentSlot slot) {
        super.inventoryTick(stack, level, entity, slot);
        refresh(stack, Ageing.today(level));
    }

    /** Sets a wheel's quality to what its age makes it today (no-op for anything else). */
    public static void refresh(ItemStack stack, long today) {
        Cheese cheese = cheese(stack);
        if (cheese == null) return;
        int quality = cheese.qualityNow(today, isWaxed(stack));
        if (QualityHelper.getLevel(stack) != quality) QualityHelper.withLevel(stack, quality);
    }

    /** Tooltip lines: whose milk, how old, salted or not, waxed or how long until it spoils. */
    public static List<Component> describe(ItemStack stack, long day) {
        List<Component> lines = new ArrayList<>();
        Cheese cheese = cheese(stack);
        if (cheese == null) return lines;
        String key = "cheese." + PCReferences.MODID + ".";
        boolean waxed = isWaxed(stack);
        Component stage = cheese.mouldy(day, waxed) ? Component.translatable(key + "mouldy") : cheese.stage(day).displayName();
        lines.add(Component.translatable(key + "age", stage, cheese.age(day)).withStyle(ChatFormatting.GOLD));
        lines.add(Component.translatable(key + (cheese.salted() ? "salted" : "unsalted")).withStyle(ChatFormatting.GRAY));
        if (waxed) lines.add(Component.translatable(key + "waxed").withStyle(ChatFormatting.AQUA));
        else if (cheese.mouldy(day, false)) lines.add(Component.translatable(key + "gone_mouldy").withStyle(ChatFormatting.RED));
        else {
            long keeps = (cheese.salted() ? Cheese.KEEPS_SALTED : Cheese.KEEPS_UNSALTED) - cheese.age(day);
            lines.add(Component.translatable(key + "keeps", keeps).withStyle(ChatFormatting.DARK_GRAY));
        }
        return lines;
    }
}
