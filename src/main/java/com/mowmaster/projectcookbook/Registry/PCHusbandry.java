package com.mowmaster.projectcookbook.Registry;

import com.mowmaster.projectcookbook.PCReferences;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Husbandry items. Fattening feeds fatten grown, happy animals up for more cuts of meat; which animals each one is
 * for is data (projectcookbook:fattening_feeds).
 */
public class PCHusbandry {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(PCReferences.MODID);

    /** For cows, mooshrooms, sheep and goats. */
    public static final DeferredItem<Item> FATTENING_GRAIN_MIX = ITEMS.registerSimpleItem("fattening_grain_mix");
    /** For pigs. */
    public static final DeferredItem<Item> HOG_SLOP = ITEMS.registerSimpleItem("hog_slop");
    /** For chickens and rabbits. */
    public static final DeferredItem<Item> POULTRY_MASH = ITEMS.registerSimpleItem("poultry_mash");

    public static void register(IEventBus eventBus) {
        ITEMS.register(eventBus);
    }
}
