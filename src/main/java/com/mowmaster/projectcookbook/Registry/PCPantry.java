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

    // Kitchen furniture: a cabinet and a counter, with doors, to keep cookware and pantry things in
    public static final DeferredBlock<com.mowmaster.projectcookbook.Pantry.KitchenFurnitureBlock> CABINET = BLOCKS.registerBlock("cabinet",
            properties -> new com.mowmaster.projectcookbook.Pantry.KitchenFurnitureBlock(com.mowmaster.projectcookbook.Pantry.KitchenFurnitureBlock.Style.CABINET, properties), PCPantry::furniture);
    public static final DeferredBlock<com.mowmaster.projectcookbook.Pantry.KitchenFurnitureBlock> COUNTER = BLOCKS.registerBlock("counter",
            properties -> new com.mowmaster.projectcookbook.Pantry.KitchenFurnitureBlock(com.mowmaster.projectcookbook.Pantry.KitchenFurnitureBlock.Style.COUNTER, properties), PCPantry::furniture);
    public static final DeferredItem<BlockItem> CABINET_ITEM = ITEMS.registerSimpleBlockItem("cabinet", CABINET);
    public static final DeferredItem<BlockItem> COUNTER_ITEM = ITEMS.registerSimpleBlockItem("counter", COUNTER);

    // Milling: the quern, and what it grinds (Milling/: MillingRecipe yields by quality, in pantry units)
    public static final DeferredBlock<com.mowmaster.projectcookbook.Milling.QuernBlock> QUERN = BLOCKS.registerBlock("quern",
            com.mowmaster.projectcookbook.Milling.QuernBlock::new,
            properties -> properties.mapColor(MapColor.STONE).strength(2.0F, 6.0F).sound(SoundType.STONE).noOcclusion());
    public static final DeferredItem<BlockItem> QUERN_ITEM = ITEMS.registerSimpleBlockItem("quern", QUERN);
    /** Greens dried on a curing rack, ready to grind. */
    public static final DeferredItem<net.minecraft.world.item.Item> DRIED_HERBS = ITEMS.registerSimpleItem("dried_herbs");
    /** Ground in a quern: spices for jars and racks. */
    public static final DeferredItem<net.minecraft.world.item.Item> GROUND_HERBS = ITEMS.registerSimpleItem("ground_herbs");
    public static final DeferredItem<net.minecraft.world.item.Item> COCOA_POWDER = ITEMS.registerSimpleItem("cocoa_powder");

    public static List<DeferredItem<net.minecraft.world.item.Item>> millingItems() {
        return List.of(DRIED_HERBS, GROUND_HERBS, COCOA_POWDER);
    }

    private static BlockBehaviour.Properties furniture(BlockBehaviour.Properties properties) {
        return properties.mapColor(MapColor.WOOD).strength(2.0F).sound(SoundType.WOOD).noOcclusion();
    }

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
        return List.of(SPICE_RACK_SM_ITEM, SPICE_RACK_LG_ITEM, STORAGE_CANISTER_SM_ITEM, STORAGE_BAG_SM_ITEM, STORAGE_BAG_LG_ITEM, CABINET_ITEM, COUNTER_ITEM, QUERN_ITEM);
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

    /** Pipes and hoppers can fill the jars on a spice rack (through its inbox), and use a quern. */
    private static void registerCapabilities(net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(net.neoforged.neoforge.capabilities.Capabilities.Item.BLOCK, PCBlockEntities.SPICE_RACK.get(), (rack, side) -> rack.inbox());
        // The quern: into the hole from above and the sides, what it has ground out of the bottom
        event.registerBlockEntity(net.neoforged.neoforge.capabilities.Capabilities.Item.BLOCK, PCBlockEntities.QUERN.get(), (quern, side) -> quern.handler(side));
    }
}
