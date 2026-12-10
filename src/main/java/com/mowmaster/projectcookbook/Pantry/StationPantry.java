package com.mowmaster.projectcookbook.Pantry;

import com.mowmaster.projectcookbook.Quality.QualityHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;

import java.util.List;
import java.util.function.Predicate;

/**
 * Measuring tools and spice jars at a workstation (a mixing bowl, a pot): they aren't ingredients themselves, but what's
 * in them is.
 *   right-click with a filled one   pours what's in it in, a unit at a time, as long as the station takes it
 *   left-click with an empty one    scoops back the last spice or flour put in (up to a heaped scoop, or the jar's room)
 */
public final class StationPantry {
    private StationPantry() {}

    /** A measuring tool or spice jar: held at a station, it pours and scoops rather than going in. */
    public static boolean isMeasure(ItemStack stack) {
        return stack.getItem() instanceof MeasuringToolItem || stack.getItem() instanceof SpiceJarItem;
    }

    /** Never an ingredient at a station: measuring tools, spice jars, kitchen containers. */
    public static boolean isKitchenware(ItemStack stack) {
        return isMeasure(stack) || stack.getItem() instanceof PantryStorageItem;
    }

    private static PantryContents contents(ItemStack held) {
        return held.getItem() instanceof SpiceJarItem ? SpiceJarItem.contents(held) : MeasuringToolItem.contents(held);
    }

    private static void setContents(ItemStack held, PantryContents contents) {
        if (held.getItem() instanceof SpiceJarItem) SpiceJarItem.setContents(held, contents);
        else MeasuringToolItem.setContents(held, contents);
    }

    /** What would be poured in first (one unit of it, at its quality), or empty. */
    public static ItemStack pourable(ItemStack held) {
        PantryContents contents = isMeasure(held) ? contents(held) : PantryContents.EMPTY;
        return contents.isEmpty() ? ItemStack.EMPTY : contents.asStack(1);
    }

    /**
     * Pours a measuring tool's or spice jar's contents in, a unit at a time while add takes it (each unit an item at the
     * contents' quality). A stack of jars pours from one, put back in the player's hand. Returns how many went in.
     */
    public static int pour(Player player, ItemStack held, Predicate<ItemStack> add) {
        if (!isMeasure(held)) return 0;
        PantryContents contents = contents(held);
        if (contents.isEmpty()) return 0;
        int poured = 0;
        while (poured < contents.units() && add.test(contents.asStack(1))) poured++;
        if (poured > 0) {
            ItemStack one = held.getCount() > 1 ? held.split(1) : held;
            setContents(one, contents.minus(poured));
            if (one != held && !player.getInventory().add(one)) net.minecraft.world.level.block.Block.popResource(player.level(), player.blockPosition(), one);
        }
        return poured;
    }

    /**
     * Scoops the last spice or flour put into a station back into an empty measuring tool (a heaped scoop) or a spice
     * jar (as much as fits, of the same spice), taking it out of the station's ingredients. Returns how many came out.
     */
    public static int scoop(ItemStack held, List<ItemStackTemplate> ingredients) {
        if (!isMeasure(held) || held.getCount() != 1) return 0;
        PantryContents contents = contents(held);
        // What's to be scooped: the last pantry ingredient put in (the jar's own, if it has some)
        Item item = null;
        for (int i = ingredients.size() - 1; i >= 0 && item == null; i--) {
            ItemStack stack = ingredients.get(i).create();
            if (PantryIngredient.of(stack) != null && contents.canMix(stack.getItem())) item = stack.getItem();
        }
        if (item == null) return 0;
        int room = held.getItem() instanceof MeasuringToolItem tool
                ? (contents.isEmpty() ? tool.scoopUnits() : 0)
                : (held.getItem() instanceof SpiceJarItem jar ? jar.capacity() - contents.units() : 0);
        if (PantryIngredient.of(item) != null && PantryIngredient.of(item).kind() == PantryIngredient.Kind.BULK && held.getItem() instanceof SpiceJarItem) room = 0;
        int taken = 0;
        for (int i = ingredients.size() - 1; i >= 0 && taken < room; i--) {
            ItemStack stack = ingredients.get(i).create();
            if (stack.getItem() != item) continue;
            contents = contents.plus(item, 1, QualityHelper.getLevel(stack));
            ingredients.remove(i);
            taken++;
        }
        if (taken > 0) setContents(held, contents);
        return taken;
    }
}
