package com.mowmaster.projectcookbook.Registry;

import com.mowmaster.projectcookbook.Husbandry.GuideToAnimalHusbandryItem;
import com.mowmaster.projectcookbook.PCReferences;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Husbandry items. The Animal Tag starts looking after an animal (only tagged animals are); the guide shows a tagged
 * animal's care on MowLib's reading HUD while held. Fattening feeds fatten grown, happy animals up for more cuts of meat; which animals each one is
 * for is data (projectcookbook:fattening_feeds).
 */
public class PCHusbandry {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(PCReferences.MODID);

    /** Used on a farm animal: from then on its care is tracked (Husbandry). Shows as a red dot on its ear. */
    public static final DeferredItem<Item> ANIMAL_TAG = ITEMS.registerSimpleItem("animal_tag");

    /** Held: the looked-at tagged animal's care on the reading HUD (or how husbandry works). */
    public static final DeferredItem<GuideToAnimalHusbandryItem> GUIDE_TO_ANIMAL_HUSBANDRY = ITEMS.registerItem("guide_to_animal_husbandry",
            GuideToAnimalHusbandryItem::new, properties -> properties.stacksTo(1));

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
