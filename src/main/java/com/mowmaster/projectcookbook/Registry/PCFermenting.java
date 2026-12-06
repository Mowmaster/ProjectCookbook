package com.mowmaster.projectcookbook.Registry;

import com.mowmaster.projectcookbook.Fermenting.VinegarItem;
import com.mowmaster.projectcookbook.PCReferences;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.TooltipDisplay;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.List;

/**
 * Fermented foods (Fermenting/): vinegars soured from finished brews in the jars (VinegarBatch), and the mother of
 * vinegar that starts them. (Fermented fish, grains and vegetables to come.)
 */
public class PCFermenting {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(PCReferences.MODID);

    /** A bottle of vinegar, named and coloured for its kind (projectcookbook:vinegar_kind). */
    public static final DeferredItem<VinegarItem> VINEGAR = ITEMS.registerItem("vinegar", VinegarItem::new, properties -> properties.stacksTo(16)
            .craftRemainder(Items.GLASS_BOTTLE).component(DataComponents.TOOLTIP_DISPLAY, TooltipDisplay.DEFAULT.withHidden(DataComponents.DYED_COLOR, true)));
    /** Grows on souring vinegar (the first bottle drawn brings it up): starts the next batch faster and better. */
    public static final DeferredItem<Item> MOTHER_OF_VINEGAR = ITEMS.registerSimpleItem("mother_of_vinegar");

    /** Every fermenting item, for the creative tab. */
    public static List<DeferredItem<? extends Item>> all() {
        return List.of(MOTHER_OF_VINEGAR, VINEGAR);
    }

    public static void register(IEventBus eventBus) {
        ITEMS.register(eventBus);
    }
}
