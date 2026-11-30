package com.mowmaster.projectcookbook.Registry;

import com.mowmaster.projectcookbook.Husbandry.GuideAnimalBlock;
import com.mowmaster.projectcookbook.Husbandry.GuideToAnimalHusbandryItem;
import com.mowmaster.projectcookbook.PCReferences;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Husbandry items. The Animal Tag starts looking after an animal (only tagged animals are); the guide shows a tagged
 * animal's care on MowLib's reading HUD while held. Fattening feeds fatten grown, happy animals up for more cuts of meat; which animals each one is
 * for is data (projectcookbook:fattening_feeds).
 */
public class PCHusbandry {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(PCReferences.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(PCReferences.MODID);

    /** Only for MowLib guide scenes: an animal standing on an invisible block. No item. */
    public static final DeferredBlock<GuideAnimalBlock> GUIDE_ANIMAL = BLOCKS.registerBlock("guide_animal", GuideAnimalBlock::new,
            properties -> properties.noCollision().noOcclusion().noLootTable().instabreak().pushReaction(PushReaction.POPPED));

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
        BLOCKS.register(eventBus);
        ITEMS.register(eventBus);
    }
}
