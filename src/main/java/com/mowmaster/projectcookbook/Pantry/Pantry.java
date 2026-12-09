package com.mowmaster.projectcookbook.Pantry;

import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Quality.QualityHelper;
import com.mowmaster.projectcookbook.Registry.PCBrewing;
import com.mowmaster.projectcookbook.Registry.PCDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * What works with kitchen containers (PantryContainer), the same for all of them. Right-click puts in, left-click
 * takes out:
 * <ul>
 * <li>ingredients: right-click puts the held stack in (as much as fits); left-click empty-handed takes one out
 *     (sneak: a stack);</li>
 * <li>an empty measuring tool: left-click scoops it heaped (a bit over its measure); sneak-left-click scoops just its
 *     measure;</li>
 * <li>a filled measuring tool: right-click levels a heaped one off (the extra goes back), and pours a level one back;
 *     sneak-right-click pours it all back from either;</li>
 * <li>a bottle label: right-click labels it (keeping it for its ingredient); shears take the label off.</li>
 * </ul>
 */
public final class Pantry {
    private Pantry() {}

    /** Whether an ingredient can go in: it's a pantry ingredient of a kind this takes, the label allows it, and it matches what's in. */
    public static boolean accepts(PantryContainer container, Item item) {
        PantryIngredient ingredient = PantryIngredient.of(item);
        if (ingredient == null) return false;
        if (ingredient.kind() == PantryIngredient.Kind.BULK && !container.takesBulk()) return false;
        PantryLabel label = container.label();
        if (label != null && !label.allows(item)) return false;
        return container.contents().canMix(item);
    }

    public static int room(PantryContainer container) {
        return Math.max(0, container.capacity() - container.contents().units());
    }

    /** Puts in some of an ingredient. Returns how many went in. A label without an ingredient takes this one. */
    public static int insert(PantryContainer container, Item item, int count, int quality) {
        if (count <= 0 || !accepts(container, item)) return 0;
        int moved = Math.min(count, room(container));
        if (moved <= 0) return 0;
        container.setContents(container.contents().plus(item, moved, quality));
        PantryLabel label = container.label();
        if (label != null && label.filter().isEmpty()) container.setLabel(new PantryLabel(java.util.Optional.of(item)));
        return moved;
    }

    /** Puts in a held stack (as much as fits), shrinking it. Returns how many went in. */
    public static int insertStack(PantryContainer container, ItemStack stack) {
        if (stack.isEmpty()) return 0;
        int moved = insert(container, stack.getItem(), stack.getCount(), QualityHelper.getLevel(stack));
        stack.shrink(moved);
        return moved;
    }

    /** Takes out up to this many, as items. */
    public static ItemStack take(PantryContainer container, int count) {
        PantryContents contents = container.contents();
        if (contents.isEmpty()) return ItemStack.EMPTY;
        int taken = Math.min(count, Math.min(contents.units(), contents.item().get().getDefaultMaxStackSize()));
        ItemStack out = contents.asStack(taken);
        container.setContents(contents.minus(taken));
        return out;
    }

    // ---- Measuring tools ----

    /** Scoops with an empty measuring tool: heaped (its scooped amount) or level (its measure). Returns whether it took any. */
    public static boolean scoop(PantryContainer container, ItemStack tool, boolean heaped) {
        if (!(tool.getItem() instanceof MeasuringToolItem measure) || !MeasuringToolItem.contents(tool).isEmpty()) return false;
        PantryContents contents = container.contents();
        if (contents.isEmpty()) return false;
        int taken = Math.min(heaped ? measure.scoopUnits() : measure.baseUnits(), contents.units());
        MeasuringToolItem.setContents(tool, new PantryContents(contents.item(), taken, contents.quality()));
        container.setContents(contents.minus(taken));
        return true;
    }

    /** Levels off a scooped measuring tool: what's over its measure goes back. Returns whether anything moved. */
    public static boolean level(PantryContainer container, ItemStack tool) {
        if (!(tool.getItem() instanceof MeasuringToolItem measure)) return false;
        PantryContents held = MeasuringToolItem.contents(tool);
        int extra = held.units() - measure.baseUnits();
        if (held.isEmpty() || extra <= 0) return false;
        int back = insert(container, held.item().get(), extra, held.quality());
        if (back <= 0) return false;
        MeasuringToolItem.setContents(tool, held.minus(back));
        return true;
    }

    /** A right-click with a filled measuring tool: levels a heaped one off, pours a level one back. */
    public static boolean levelOrPour(PantryContainer container, ItemStack tool) {
        if (!(tool.getItem() instanceof MeasuringToolItem measure)) return false;
        return MeasuringToolItem.contents(tool).units() > measure.baseUnits() ? level(container, tool) : pourBack(container, tool);
    }

    /** Pours it all back, leaving the tool empty (as much as fits). */
    public static boolean pourBack(PantryContainer container, ItemStack tool) {
        if (!(tool.getItem() instanceof MeasuringToolItem)) return false;
        PantryContents held = MeasuringToolItem.contents(tool);
        if (held.isEmpty()) return false;
        int back = insert(container, held.item().get(), held.units(), held.quality());
        if (back <= 0) return false;
        MeasuringToolItem.setContents(tool, held.minus(back));
        return true;
    }

    // ---- Labels ----

    public static boolean isLabel(ItemStack stack) {
        return stack.is(PCBrewing.BOTTLE_LABEL.get());
    }

    /** Labels it, for what's in it (or the next thing put in). False if it already has one. */
    public static boolean label(PantryContainer container) {
        if (container.label() != null) return false;
        PantryContents contents = container.contents();
        container.setLabel(new PantryLabel(contents.isEmpty() ? java.util.Optional.empty() : contents.item()));
        return true;
    }

    /** Takes its label off (shears). Returns the label, or empty if there was none. */
    public static ItemStack unlabel(PantryContainer container) {
        if (container.label() == null) return ItemStack.EMPTY;
        container.setLabel(null);
        return new ItemStack(PCBrewing.BOTTLE_LABEL.get());
    }

    public static boolean isShears(ItemStack stack) {
        return stack.is(Items.SHEARS);
    }

    // ---- Reading (measuring tools' HUD) ----

    public static List<Component> readings(PantryContainer container) {
        String key = "pantry." + PCReferences.MODID + ".";
        List<Component> lines = new ArrayList<>();
        lines.add(container.containerName().copy().withStyle(ChatFormatting.BOLD));
        PantryContents contents = container.contents();
        if (contents.isEmpty()) {
            lines.add(Component.translatable(key + "empty", container.capacity()).withStyle(ChatFormatting.GRAY));
        } else {
            Item item = contents.item().get();
            lines.add(Component.translatable(key + "holds", item.getName(new ItemStack(item)), contents.units(), container.capacity()).withStyle(ChatFormatting.GOLD));
            float full = (float) contents.units() / container.capacity();
            lines.add(Component.translatable(key + (full >= 1.0F ? "full" : full >= 0.75F ? "mostly_full" : full >= 0.25F ? "half_full" : "low")).withStyle(ChatFormatting.YELLOW));
            lines.add(com.mowmaster.projectcookbook.Quality.QualityTier.describe(contents.quality()));
            Component flavor = PantryIngredient.flavor(item), effect = PantryIngredient.effect(item);
            if (!flavor.getString().isEmpty()) lines.add(flavor.copy().withStyle(ChatFormatting.GRAY));
            if (!effect.getString().isEmpty()) lines.add(Component.translatable(key + "effect", effect).withStyle(ChatFormatting.DARK_AQUA));
        }
        PantryLabel label = container.label();
        if (label != null) {
            lines.add(label.filter().isPresent()
                    ? Component.translatable(key + "labelled", label.filter().get().getName(new ItemStack(label.filter().get()))).withStyle(ChatFormatting.AQUA)
                    : Component.translatable(key + "labelled_blank").withStyle(ChatFormatting.AQUA));
        }
        return lines;
    }

    /** A pantry item's tooltip lines: what it holds and its label. */
    public static List<Component> tooltip(PantryContents contents, @Nullable PantryLabel label, int capacity) {
        String key = "pantry." + PCReferences.MODID + ".";
        List<Component> lines = new ArrayList<>();
        if (contents.isEmpty()) lines.add(Component.translatable(key + "empty", capacity).withStyle(ChatFormatting.GRAY));
        else lines.add(Component.translatable(key + "holds", contents.item().get().getName(new ItemStack(contents.item().get())), contents.units(), capacity).withStyle(ChatFormatting.GOLD));
        if (label != null) lines.add(label.filter().isPresent()
                ? Component.translatable(key + "labelled", label.filter().get().getName(new ItemStack(label.filter().get()))).withStyle(ChatFormatting.AQUA)
                : Component.translatable(key + "labelled_blank").withStyle(ChatFormatting.AQUA));
        return lines;
    }

    public static PantryContents contentsOf(ItemStack stack) {
        return stack.getOrDefault(PCDataComponents.PANTRY_CONTENTS.get(), PantryContents.EMPTY);
    }
}
