package com.mowmaster.projectcookbook.Registry;

import com.mowmaster.projectcookbook.Farming.GuideToFarmingItem;
import com.mowmaster.projectcookbook.PCReferences;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Farming: fertilizers for the soil (projectcookbook:fertilizers says what each adds) and the guide. */
public class PCFarming {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(PCReferences.MODID);

    /** Nitrogen. */
    public static final DeferredItem<Item> FISH_MEAL = ITEMS.registerSimpleItem("fish_meal");
    /** Potassium. */
    public static final DeferredItem<Item> POTASH = ITEMS.registerSimpleItem("potash");
    /** A little of everything. */
    public static final DeferredItem<Item> COMPOST = ITEMS.registerSimpleItem("compost");

    /** Held: the soil of the farmland or crop being looked at, on the reading HUD. */
    public static final DeferredItem<GuideToFarmingItem> GUIDE_TO_FARMING = ITEMS.registerItem("guide_to_farming",
            GuideToFarmingItem::new, properties -> properties.stacksTo(1));

    public static void register(IEventBus eventBus) {
        ITEMS.register(eventBus);
    }
}
