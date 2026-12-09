package com.mowmaster.projectcookbook.Registry;

import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Pantry.MeasuringToolItem;
import com.mowmaster.projectcookbook.Pantry.PantryStorageBlock;
import com.mowmaster.projectcookbook.Pantry.PantryStorageItem;
import com.mowmaster.projectcookbook.Pantry.SpiceRackBlock;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;
import com.mowmaster.projectcookbook.Pantry.SpiceJarItem;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.List;

/**
 * The pantry: measuring spoons and cups, spice jars (and, next, spice racks, canisters and storage bags) for keeping
 * and measuring spices, flours, sugars and the like (Pantry/).
 */
public class PCPantry {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(PCReferences.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(PCReferences.MODID);

    // Measuring tools: their measure, and what they hold heaped (scooped)
    public static final DeferredItem<MeasuringToolItem> MEASURING_SPOON_SM = tool("measuring_spoon_sm", 1, 2);
    public static final DeferredItem<MeasuringToolItem> MEASURING_SPOON_LG = tool("measuring_spoon_lg", 2, 3);
    public static final DeferredItem<MeasuringToolItem> MEASURING_CUP_SM = tool("measuring_cup_sm", 4, 5);
    public static final DeferredItem<MeasuringToolItem> MEASURING_CUP_MD = tool("measuring_cup_md", 8, 10);
    public static final DeferredItem<MeasuringToolItem> MEASURING_CUP_LG = tool("measuring_cup_lg", 16, 20);

    // Spice jars: small 8 units, large 32
    public static final DeferredItem<SpiceJarItem> SPICE_JAR_SM = ITEMS.registerItem("spice_jar_sm", properties -> new SpiceJarItem(8, properties), properties -> properties.stacksTo(16));
    public static final DeferredItem<SpiceJarItem> SPICE_JAR_LG = ITEMS.registerItem("spice_jar_lg", properties -> new SpiceJarItem(32, properties), properties -> properties.stacksTo(16));

    // Spice racks: against a block, holding small jars (16 on two shelves) or large (2)
    public static final DeferredBlock<SpiceRackBlock> SPICE_RACK_SM = BLOCKS.registerBlock("spice_rack_sm", properties -> new SpiceRackBlock(false, properties), PCPantry::rack);
    public static final DeferredBlock<SpiceRackBlock> SPICE_RACK_LG = BLOCKS.registerBlock("spice_rack_lg", properties -> new SpiceRackBlock(true, properties), PCPantry::rack);
    public static final DeferredItem<BlockItem> SPICE_RACK_SM_ITEM = ITEMS.registerSimpleBlockItem("spice_rack_sm", SPICE_RACK_SM);
    public static final DeferredItem<BlockItem> SPICE_RACK_LG_ITEM = ITEMS.registerSimpleBlockItem("spice_rack_lg", SPICE_RACK_LG);

    // Storage: the canister (256 units, labelled, takes a block's colour) and bags (1024 and 2048, dyed)
    public static final DeferredBlock<PantryStorageBlock> STORAGE_CANISTER_SM = BLOCKS.registerBlock("storage_canister_sm",
            properties -> new PantryStorageBlock(256, PantryStorageBlock.Style.CANISTER, properties),
            properties -> properties.mapColor(MapColor.TERRACOTTA_RED).strength(1.0F).sound(SoundType.DECORATED_POT).noOcclusion());
    public static final DeferredBlock<PantryStorageBlock> STORAGE_BAG_SM = BLOCKS.registerBlock("storage_bag_sm",
            properties -> new PantryStorageBlock(1024, PantryStorageBlock.Style.BAG, properties), PCPantry::bag);
    public static final DeferredBlock<PantryStorageBlock> STORAGE_BAG_LG = BLOCKS.registerBlock("storage_bag_lg",
            properties -> new PantryStorageBlock(2048, PantryStorageBlock.Style.BAG, properties), PCPantry::bag);
    public static final DeferredItem<PantryStorageItem> STORAGE_CANISTER_SM_ITEM = storageItem("storage_canister_sm", STORAGE_CANISTER_SM);
    public static final DeferredItem<PantryStorageItem> STORAGE_BAG_SM_ITEM = storageItem("storage_bag_sm", STORAGE_BAG_SM);
    public static final DeferredItem<PantryStorageItem> STORAGE_BAG_LG_ITEM = storageItem("storage_bag_lg", STORAGE_BAG_LG);

    private static BlockBehaviour.Properties rack(BlockBehaviour.Properties properties) {
        return properties.mapColor(MapColor.WOOD).strength(1.0F).sound(SoundType.WOOD).noOcclusion().pushReaction(PushReaction.POPPED);
    }

    private static BlockBehaviour.Properties bag(BlockBehaviour.Properties properties) {
        return properties.mapColor(MapColor.WOOL).strength(0.8F).sound(SoundType.WOOL).noOcclusion();
    }

    private static DeferredItem<PantryStorageItem> storageItem(String name, DeferredBlock<PantryStorageBlock> block) {
        return ITEMS.registerItem(name, properties -> new PantryStorageItem(block.get(), properties), properties -> properties.stacksTo(1).useBlockDescriptionPrefix());
    }

    public static List<DeferredItem<? extends net.minecraft.world.item.Item>> storageItems() {
        return List.of(SPICE_RACK_SM_ITEM, SPICE_RACK_LG_ITEM, STORAGE_CANISTER_SM_ITEM, STORAGE_BAG_SM_ITEM, STORAGE_BAG_LG_ITEM);
    }

    private static DeferredItem<MeasuringToolItem> tool(String name, int base, int scoop) {
        return ITEMS.registerItem(name, properties -> new MeasuringToolItem(base, scoop, properties), properties -> properties.stacksTo(1));
    }

    public static List<DeferredItem<MeasuringToolItem>> measuringTools() {
        return List.of(MEASURING_SPOON_SM, MEASURING_SPOON_LG, MEASURING_CUP_SM, MEASURING_CUP_MD, MEASURING_CUP_LG);
    }

    public static List<DeferredItem<SpiceJarItem>> spiceJars() {
        return List.of(SPICE_JAR_SM, SPICE_JAR_LG);
    }

    public static void register(IEventBus eventBus) {
        BLOCKS.register(eventBus);
        ITEMS.register(eventBus);
        eventBus.addListener(PCPantry::registerCapabilities);
    }

    /** Pipes and hoppers can fill the jars on a spice rack (through its inbox). */
    private static void registerCapabilities(net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(net.neoforged.neoforge.capabilities.Capabilities.Item.BLOCK, PCBlockEntities.SPICE_RACK.get(), (rack, side) -> rack.inbox());
    }
}
