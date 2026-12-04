package com.mowmaster.projectcookbook.Registry;

import com.mowmaster.projectcookbook.Arborist.CookbookAxeItem;
import com.mowmaster.projectcookbook.Arborist.WoodChipsItem;
import com.mowmaster.projectcookbook.PCReferences;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.Unit;
import net.minecraft.world.item.ToolMaterial;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.List;

/**
 * Arborist: Cookbook axes (no durability, half an ordinary axe's speed; they fell whole trees and strip logs into wood
 * chips) and wood chips.
 */
public class PCArborist {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(PCReferences.MODID);

    public static final DeferredItem<CookbookAxeItem> AXE_WOOD = axe("axe_wood", ToolMaterial.WOOD, false);
    public static final DeferredItem<CookbookAxeItem> AXE_STONE = axe("axe_stone", ToolMaterial.STONE, false);
    public static final DeferredItem<CookbookAxeItem> AXE_COPPER = axe("axe_copper", ToolMaterial.COPPER, false);
    public static final DeferredItem<CookbookAxeItem> AXE_IRON = axe("axe_iron", ToolMaterial.IRON, false);
    public static final DeferredItem<CookbookAxeItem> AXE_GOLD = axe("axe_gold", ToolMaterial.GOLD, false);
    public static final DeferredItem<CookbookAxeItem> AXE_NETHERITE = axe("axe_netherite", ToolMaterial.NETHERITE, true);

    /** An axe of this material's tier, chopping at half its speed, that never wears out. */
    private static DeferredItem<CookbookAxeItem> axe(String name, ToolMaterial material, boolean fireproof) {
        ToolMaterial halfSpeed = new ToolMaterial(material.incorrectBlocksForDrops(), material.durability(), material.speed() / 2.0F,
                material.attackDamageBonus(), material.enchantmentValue(), material.repairItems());
        return ITEMS.registerItem(name, CookbookAxeItem::new, properties -> {
            properties.axe(halfSpeed, 6.0F, -3.1F).component(DataComponents.UNBREAKABLE, Unit.INSTANCE);
            return fireproof ? properties.fireResistant() : properties;
        });
    }

    /** Every Cookbook axe, worst to best. */
    public static List<DeferredItem<CookbookAxeItem>> axes() {
        return List.of(AXE_WOOD, AXE_STONE, AXE_COPPER, AXE_IRON, AXE_GOLD, AXE_NETHERITE);
    }

    /** From stripping logs with a Cookbook axe; they remember their wood (projectcookbook:wood). */
    public static final DeferredItem<WoodChipsItem> WOOD_CHIPS = ITEMS.registerItem("wood_chips", WoodChipsItem::new);

    public static void register(IEventBus eventBus) {
        ITEMS.register(eventBus);
    }
}
