package com.mowmaster.projectcookbook.Registry;

import com.mowmaster.projectcookbook.Arborist.CaskBlock;
import com.mowmaster.projectcookbook.Arborist.CaskItem;
import com.mowmaster.projectcookbook.Arborist.ChoppingBlockBlock;
import com.mowmaster.projectcookbook.Arborist.CookbookAxeItem;
import com.mowmaster.projectcookbook.Arborist.WoodPartItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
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
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(PCReferences.MODID);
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

    // ---- Woodworking: logs split on a chopping block into staves; staves into planks, barrel lids and casks ----

    /** Wood things tinted their wood's colour, without "Dyed" in the tooltip. */
    private static net.minecraft.world.item.Item.Properties woodTinted(net.minecraft.world.item.Item.Properties properties) {
        return properties.component(DataComponents.TOOLTIP_DISPLAY,
                TooltipDisplay.DEFAULT.withHidden(DataComponents.DYED_COLOR, true));
    }

    public static final DeferredItem<WoodPartItem> STAVE = ITEMS.registerItem("stave", properties -> new WoodPartItem("stave", properties), PCArborist::woodTinted);
    public static final DeferredItem<WoodPartItem> BARREL_LID = ITEMS.registerItem("barrel_lid", properties -> new WoodPartItem("barrel_lid", properties), PCArborist::woodTinted);

    public static final DeferredBlock<ChoppingBlockBlock> CHOPPING_BLOCK = BLOCKS.registerBlock("chopping_block", ChoppingBlockBlock::new,
            properties -> properties.mapColor(MapColor.WOOD).strength(2.0F).sound(SoundType.WOOD).noOcclusion());
    public static final DeferredItem<BlockItem> CHOPPING_BLOCK_ITEM = ITEMS.registerSimpleBlockItem("chopping_block", CHOPPING_BLOCK);

    public static final DeferredBlock<CaskBlock> CASK = BLOCKS.registerBlock("cask", CaskBlock::new,
            properties -> properties.mapColor(MapColor.WOOD).strength(2.5F).sound(SoundType.WOOD).noOcclusion());
    public static final DeferredItem<CaskItem> CASK_ITEM = ITEMS.registerItem("cask", properties -> new CaskItem(CASK.get(), properties),
            properties -> woodTinted(properties.useBlockDescriptionPrefix()));

    public static void register(IEventBus eventBus) {
        BLOCKS.register(eventBus);
        ITEMS.register(eventBus);
    }
}
