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
 * its quality following its age (kept up to date while it's in an inventory, and whenever it's cut). Set it down on
 * anything (CheeseWheelEntity, like our bottles: shelves make an ageing cellar) and cut it a wedge at a time with a
 * kitchen knife, like a cake; or cut it all into wedges on a cutting board. Wedges take its quality. Wax it with a
 * honeycomb (in crafting, or on the set-down wheel) to keep it from ever going mouldy; dye a waxed wheel's wax the same
 * ways; label it like a bottle.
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

    /** Blue cheese: inoculated with blue mould and pierced. */
    public static boolean isBlue(ItemStack stack) {
        return stack.has(PCDataComponents.BLUE_VEINED.get());
    }

    /** Blue mould rubbed in, not yet pierced. */
    public static boolean isInoculated(ItemStack stack) {
        return stack.has(PCDataComponents.CHEESE_INOCULATED.get());
    }

    /** Wax keeps mould out; a blue cheese's mould is meant to be there, so it never "goes mouldy" either. */
    public static boolean safeFromMould(ItemStack stack) {
        return isWaxed(stack) || isBlue(stack);
    }

    /** A wheel pressed today. */
    public static ItemStack of(Cheese cheese) {
        ItemStack wheel = new ItemStack(PCDairy.CHEESE_WHEEL.get());
        wheel.set(PCDataComponents.CHEESE.get(), cheese);
        return QualityHelper.withLevel(wheel, cheese.qualityNow(cheese.madeDay(), false));
    }

    /** "Goat Cheese Wheel" (its age and state are in the tooltip), or what its label says. */
    @Override
    public Component getName(ItemStack stack) {
        com.mowmaster.projectcookbook.Brewing.BottleLabel label = stack.get(PCDataComponents.BOTTLE_LABEL.get());
        if (label != null && label.text().isPresent()) return Component.literal(label.text().get());
        Cheese cheese = cheese(stack);
        if (cheese == null) return super.getName(stack);
        return Component.translatable("item." + PCReferences.MODID + ".cheese_wheel.named" + (isBlue(stack) ? "_blue" : ""), cheese.kind().displayName());
    }

    // ---- Placing, cutting, waxing, dyeing and labelling ----

    /** Wedges in a whole wheel (cut one at a time where it's set down, like a cake, or all at once on a cutting board). */
    public static final int WEDGES = 7;
    /** The rind's colour unwaxed, and wax's colour undyed (beeswax). */
    public static final int NATURAL_RIND = 0xD9B26F;
    public static final int BEESWAX = 0xEDB94A;
    /** A blue cheese's rind: pale, dusted with mould. */
    public static final int BLUE_RIND = 0xCFCBB8;

    /** Right-click the top of a block: sets the wheel down there (CheeseWheelEntity), on a shelf or anything else. */
    @Override
    public net.minecraft.world.InteractionResult useOn(net.minecraft.world.item.context.UseOnContext context) {
        return CheeseWheelEntity.place(context);
    }

    /** Wedges already cut from it. */
    public static int cut(ItemStack stack) {
        return stack.getOrDefault(PCDataComponents.CHEESE_CUT.get(), 0);
    }

    /** Wedges left in it. */
    public static int wedgesLeft(ItemStack stack) {
        return Math.max(0, WEDGES - cut(stack));
    }

    /**
     * Cuts a wedge off (its quality the wheel's today). The wheel keeps the rest; returns the wedge. Check
     * wedgesLeft afterwards: at 0 the wheel is gone.
     */
    public static ItemStack cutWedge(ItemStack wheel, long today) {
        refresh(wheel, today);
        ItemStack wedge = QualityHelper.withLevel(new ItemStack(wedgeItem(wheel)), QualityHelper.getLevel(wheel));
        wheel.set(PCDataComponents.CHEESE_CUT.get(), cut(wheel) + 1);
        refreshLook(wheel);
        return wedge;
    }

    /** The wedges it cuts into: blue cheese wedges from a blue cheese. */
    public static Item wedgeItem(ItemStack wheel) {
        return isBlue(wheel) ? PCDairy.BLUE_CHEESE_WEDGE.get() : PCDairy.CHEESE_WEDGE.get();
    }

    /** Whether a honeycomb can wax it: not waxed yet, not gone mouldy, and not blue (blue cheese needs air). */
    public static boolean canWax(ItemStack wheel, long today) {
        Cheese cheese = cheese(wheel);
        return !isWaxed(wheel) && !isBlue(wheel) && !isInoculated(wheel) && (cheese == null || !cheese.mouldy(today, false));
    }

    /** Whether blue mould can be rubbed into it: a whole, unwaxed wheel, still fresh or young, and not mouldy. */
    public static boolean canInoculate(ItemStack wheel, long today) {
        Cheese cheese = cheese(wheel);
        return cheese != null && !isWaxed(wheel) && !isBlue(wheel) && !isInoculated(wheel) && cut(wheel) == 0
                && cheese.stage(today).ordinal() <= Cheese.Stage.YOUNG.ordinal() && !cheese.mouldy(today, false);
    }

    public static void inoculate(ItemStack wheel) {
        wheel.set(PCDataComponents.CHEESE_INOCULATED.get(), net.minecraft.util.Unit.INSTANCE);
    }

    /** What pierces an inoculated wheel so the mould can breathe and vein it: a stick or an iron nugget (kept). */
    public static boolean isPiercer(ItemStack stack) {
        return stack.is(net.minecraft.world.item.Items.STICK) || stack.is(net.minecraft.world.item.Items.IRON_NUGGET);
    }

    /** Pierces an inoculated wheel: it's blue cheese now. */
    public static void pierce(ItemStack wheel) {
        wheel.remove(PCDataComponents.CHEESE_INOCULATED.get());
        wheel.set(PCDataComponents.BLUE_VEINED.get(), net.minecraft.util.Unit.INSTANCE);
    }

    public static void wax(ItemStack wheel) {
        wheel.set(PCDataComponents.WAXED.get(), net.minecraft.util.Unit.INSTANCE);
    }

    /** Dyes its wax (only a waxed wheel). */
    public static void dye(ItemStack wheel, int rgb) {
        wheel.set(net.minecraft.core.component.DataComponents.DYED_COLOR, new net.minecraft.world.item.component.DyedItemColor(rgb));
    }

    /** Puts a label (BottleLabel: the label's colour and text) on it; a new label replaces an old one. */
    public static void label(ItemStack wheel, ItemStack label) {
        net.minecraft.world.item.component.DyedItemColor dyed = label.get(net.minecraft.core.component.DataComponents.DYED_COLOR);
        int color = dyed != null ? dyed.rgb() : com.mowmaster.projectcookbook.Brewing.BottleLabel.PAPER;
        Component name = label.get(net.minecraft.core.component.DataComponents.CUSTOM_NAME);
        wheel.set(PCDataComponents.BOTTLE_LABEL.get(), new com.mowmaster.projectcookbook.Brewing.BottleLabel(color, java.util.Optional.ofNullable(name).map(Component::getString)));
        refreshLook(wheel);
    }

    /**
     * Its item model's inputs (custom_model_data): how many wedges are cut (the first float) and its label's colour (the
     * first colour). Wax and its colour come from projectcookbook:waxed and minecraft:dyed_color.
     */
    public static void refreshLook(ItemStack wheel) {
        int cut = cut(wheel);
        com.mowmaster.projectcookbook.Brewing.BottleLabel label = wheel.get(PCDataComponents.BOTTLE_LABEL.get());
        if (cut == 0 && label == null) {
            wheel.remove(net.minecraft.core.component.DataComponents.CUSTOM_MODEL_DATA);
            return;
        }
        wheel.set(net.minecraft.core.component.DataComponents.CUSTOM_MODEL_DATA, new net.minecraft.world.item.component.CustomModelData(
                List.of((float) cut), List.of(), List.of(), label != null ? List.of(0xFF000000 | label.color()) : List.of()));
    }

    /**
     * The colour a vanilla dye gives, or -1 if it isn't one. Matched by id (minecraft:<colour>_dye), since 26.3 keeps the
     * dye items in a colour collection (Items.DYE) where 26.1.2 has a field for each.
     */
    public static int dyeColor(ItemStack stack) {
        if (stack.isEmpty()) return -1;
        net.minecraft.resources.Identifier id = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (!"minecraft".equals(id.getNamespace()) || !id.getPath().endsWith("_dye")) return -1;
        String name = id.getPath().substring(0, id.getPath().length() - "_dye".length());
        for (net.minecraft.world.item.DyeColor color : net.minecraft.world.item.DyeColor.values()) {
            if (color.getName().equals(name)) return color.getTextureDiffuseColor() & 0xFFFFFF;
        }
        return -1;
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
        int quality = cheese.qualityNow(today, safeFromMould(stack));
        if (QualityHelper.getLevel(stack) != quality) QualityHelper.withLevel(stack, quality);
    }

    /** Tooltip lines: whose milk, how old, salted or not, waxed or how long until it spoils. */
    public static List<Component> describe(ItemStack stack, long day) {
        List<Component> lines = new ArrayList<>();
        Cheese cheese = cheese(stack);
        if (cheese == null) return lines;
        String key = "cheese." + PCReferences.MODID + ".";
        boolean waxed = isWaxed(stack);
        boolean safe = safeFromMould(stack);
        Component stage = cheese.mouldy(day, safe) ? Component.translatable(key + "mouldy") : cheese.stage(day).displayName();
        lines.add(Component.translatable(key + "age", stage, cheese.age(day)).withStyle(ChatFormatting.GOLD));
        lines.add(Component.translatable(key + (cheese.salted() ? "salted" : "unsalted")).withStyle(ChatFormatting.GRAY));
        if (cut(stack) > 0) lines.add(Component.translatable(key + "wedges_left", wedgesLeft(stack), WEDGES).withStyle(ChatFormatting.GRAY));
        if (isBlue(stack)) lines.add(Component.translatable(key + "blue").withStyle(ChatFormatting.BLUE));
        else if (waxed) lines.add(Component.translatable(key + "waxed").withStyle(ChatFormatting.AQUA));
        else if (cheese.mouldy(day, false)) lines.add(Component.translatable(key + "gone_mouldy").withStyle(ChatFormatting.RED));
        else {
            long keeps = (cheese.salted() ? Cheese.KEEPS_SALTED : Cheese.KEEPS_UNSALTED) - cheese.age(day);
            lines.add(Component.translatable(key + "keeps", keeps).withStyle(ChatFormatting.DARK_GRAY));
        }
        if (isInoculated(stack)) lines.add(Component.translatable(key + "inoculated").withStyle(ChatFormatting.BLUE));
        return lines;
    }
}
