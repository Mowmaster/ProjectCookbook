package com.mowmaster.projectcookbook.Registry;

import com.mowmaster.projectcookbook.Brewing.DrinkItem;
import com.mowmaster.projectcookbook.Brewing.FermentingJarBlock;
import com.mowmaster.projectcookbook.Brewing.HydrometerItem;
import com.mowmaster.projectcookbook.PCReferences;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Brewing: the fermenting jar, yeast (a yeast log is natural yeast; a fermented spider eye is regular yeast), the
 * hydrometer, filter cloth, and bottled drinks.
 */
public class PCBrewing {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(PCReferences.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(PCReferences.MODID);

    public static final DeferredBlock<FermentingJarBlock> FERMENTING_JAR = BLOCKS.registerBlock("fermenting_jar", FermentingJarBlock::new,
            properties -> properties.mapColor(MapColor.NONE).strength(0.5F).sound(SoundType.GLASS).noOcclusion());
    public static final DeferredItem<BlockItem> FERMENTING_JAR_ITEM = ITEMS.registerSimpleBlockItem("fermenting_jar", FERMENTING_JAR);

    /** Natural yeast: a log with mushrooms growing on it. */
    public static final DeferredItem<Item> YEAST_LOG = ITEMS.registerSimpleItem("yeast_log");
    public static final DeferredItem<HydrometerItem> HYDROMETER = ITEMS.registerItem("hydrometer", HydrometerItem::new, properties -> properties.stacksTo(1));
    /** Filters a finished brew (used up). */
    public static final DeferredItem<Item> FILTER_CLOTH = ITEMS.registerSimpleItem("filter_cloth");

    /** A bottle of a finished drink (projectcookbook:drink), tinted its colour. */
    public static final DeferredItem<DrinkItem> DRINK_BOTTLE = ITEMS.registerItem("drink_bottle", DrinkItem::new,
            properties -> properties.stacksTo(16).component(DataComponents.TOOLTIP_DISPLAY, TooltipDisplay.DEFAULT.withHidden(DataComponents.DYED_COLOR, true)));

    public static void register(IEventBus eventBus) {
        BLOCKS.register(eventBus);
        ITEMS.register(eventBus);
    }
}
