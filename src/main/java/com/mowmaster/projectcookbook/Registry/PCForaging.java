package com.mowmaster.projectcookbook.Registry;

import com.mowmaster.projectcookbook.Foraging.ForagingKnifeItem;
import com.mowmaster.projectcookbook.PCReferences;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.List;

/** Foraging: the knife (the foraging HUD item and harvesting tool). */
public class PCForaging {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(PCReferences.MODID);

    // Knives: half the damage of the same tier's butcher's knife and twice as fast; no durability, not enchantable.
    // Numbers are the total attack damage and attacks per second they show.
    public static final DeferredItem<ForagingKnifeItem> KNIFE_WOOD = knife("knife_wood", 2.0F, 3.6F, false);
    public static final DeferredItem<ForagingKnifeItem> KNIFE_STONE = knife("knife_stone", 2.5F, 3.6F, false);
    public static final DeferredItem<ForagingKnifeItem> KNIFE_COPPER = knife("knife_copper", 2.75F, 3.6F, false);
    public static final DeferredItem<ForagingKnifeItem> KNIFE_IRON = knife("knife_iron", 3.0F, 3.6F, false);
    public static final DeferredItem<ForagingKnifeItem> KNIFE_GOLD = knife("knife_gold", 3.5F, 6.0F, false);
    public static final DeferredItem<ForagingKnifeItem> KNIFE_NETHERITE = knife("knife_netherite", 4.0F, 3.6F, true);

    private static DeferredItem<ForagingKnifeItem> knife(String name, float damage, float speed, boolean fireResistant) {
        return ITEMS.registerItem(name, properties -> {
            properties.stacksTo(1).attributes(ForagingKnifeItem.attributes(damage, speed));
            if (fireResistant) properties.fireResistant();
            return new ForagingKnifeItem(properties);
        });
    }

    /** Every knife, worst to best. */
    public static List<DeferredItem<ForagingKnifeItem>> knives() {
        return List.of(KNIFE_WOOD, KNIFE_STONE, KNIFE_COPPER, KNIFE_IRON, KNIFE_GOLD, KNIFE_NETHERITE);
    }

    public static void register(IEventBus eventBus) {
        ITEMS.register(eventBus);
    }
}
