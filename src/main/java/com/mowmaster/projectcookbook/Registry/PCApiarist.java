package com.mowmaster.projectcookbook.Registry;

import com.mowmaster.projectcookbook.Apiarist.SmokerItem;
import com.mowmaster.projectcookbook.Apiarist.SmokerTier;
import com.mowmaster.projectcookbook.PCReferences;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.List;

/** The Apiarist: bee smokers (and soon the apiary and larger hives). */
public class PCApiarist {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(PCReferences.MODID);

    public static final DeferredItem<SmokerItem> SMOKER_WOODEN = smoker(SmokerTier.WOODEN);
    public static final DeferredItem<SmokerItem> SMOKER_STONE = smoker(SmokerTier.STONE);
    public static final DeferredItem<SmokerItem> SMOKER_COPPER = smoker(SmokerTier.COPPER);
    public static final DeferredItem<SmokerItem> SMOKER_IRON = smoker(SmokerTier.IRON);
    public static final DeferredItem<SmokerItem> SMOKER_GOLD = smoker(SmokerTier.GOLD);
    public static final DeferredItem<SmokerItem> SMOKER_NETHERITE = smoker(SmokerTier.NETHERITE);

    private static DeferredItem<SmokerItem> smoker(SmokerTier tier) {
        return ITEMS.registerItem("smoker_" + tier.getName(), properties -> new SmokerItem(tier, properties), properties -> properties.stacksTo(1));
    }

    public static List<DeferredItem<SmokerItem>> smokers() {
        return List.of(SMOKER_WOODEN, SMOKER_STONE, SMOKER_COPPER, SMOKER_IRON, SMOKER_GOLD, SMOKER_NETHERITE);
    }

    public static void register(IEventBus eventBus) {
        ITEMS.register(eventBus);
    }
}
