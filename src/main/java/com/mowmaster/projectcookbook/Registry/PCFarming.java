package com.mowmaster.projectcookbook.Registry;

import com.mowmaster.projectcookbook.Farming.CompostBagItem;
import com.mowmaster.projectcookbook.Farming.CompostBinBlock;
import com.mowmaster.projectcookbook.Farming.FertilizerBlock;
import com.mowmaster.projectcookbook.Farming.CompostItem;
import com.mowmaster.projectcookbook.Farming.CookbookHoeItem;
import com.mowmaster.projectcookbook.Farming.CropSticksBlock;
import com.mowmaster.projectcookbook.Farming.CropSticksItem;
import com.mowmaster.projectcookbook.Farming.GuideToFarmingItem;
import com.mowmaster.projectcookbook.Farming.PlantSeedItem;
import com.mowmaster.projectcookbook.Farming.WateringCanBlock;
import com.mowmaster.projectcookbook.Farming.WateringCanItem;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.minecraft.world.level.block.Blocks;
import com.mowmaster.projectcookbook.PCReferences;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.List;

/**
 * Advanced farming: Cookbook hoes (they make advanced farmland; their quality caps are in projectcookbook:quality_tools),
 * the compost bin and its compost, and the guide.
 */
public class PCFarming {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(PCReferences.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(PCReferences.MODID);

    // Hoes: no durability; composting area radius, and bonus nutrients per compost (netherite)
    public static final DeferredItem<CookbookHoeItem> HOE_WOOD = hoe("hoe_wood", 0, 0);
    public static final DeferredItem<CookbookHoeItem> HOE_STONE = hoe("hoe_stone", 1, 0);
    public static final DeferredItem<CookbookHoeItem> HOE_COPPER = hoe("hoe_copper", 2, 0);
    public static final DeferredItem<CookbookHoeItem> HOE_IRON = hoe("hoe_iron", 3, 0);
    public static final DeferredItem<CookbookHoeItem> HOE_GOLD = hoe("hoe_gold", 4, 0);
    public static final DeferredItem<CookbookHoeItem> HOE_NETHERITE = ITEMS.registerItem("hoe_netherite",
            properties -> new CookbookHoeItem(4, 5, properties), properties -> properties.stacksTo(1).fireResistant());

    private static DeferredItem<CookbookHoeItem> hoe(String name, int radius, int bonus) {
        return ITEMS.registerItem(name, properties -> new CookbookHoeItem(radius, bonus, properties), properties -> properties.stacksTo(1));
    }

    /** Every Cookbook hoe, worst to best. */
    public static List<DeferredItem<CookbookHoeItem>> hoes() {
        return List.of(HOE_WOOD, HOE_STONE, HOE_COPPER, HOE_IRON, HOE_GOLD, HOE_NETHERITE);
    }

    // Seeds for crops that are normally planted as their fruit (crafted from the crop)
    public static final DeferredItem<PlantSeedItem> CARROT_SEEDS = ITEMS.registerItem("carrot_seeds", properties -> new PlantSeedItem(() -> Blocks.CARROTS, false, properties));
    public static final DeferredItem<PlantSeedItem> POTATO_SEEDS = ITEMS.registerItem("potato_seeds", properties -> new PlantSeedItem(() -> Blocks.POTATOES, false, properties));
    public static final DeferredItem<PlantSeedItem> SWEET_BERRY_SEEDS = ITEMS.registerItem("sweet_berry_seeds", properties -> new PlantSeedItem(() -> Blocks.SWEET_BERRY_BUSH, false, properties));
    public static final DeferredItem<PlantSeedItem> GLOW_BERRY_SEEDS = ITEMS.registerItem("glow_berry_seeds", properties -> new PlantSeedItem(() -> Blocks.CAVE_VINES, true, properties));

    public static List<DeferredItem<PlantSeedItem>> seeds() {
        return List.of(CARROT_SEEDS, POTATO_SEEDS, SWEET_BERRY_SEEDS, GLOW_BERRY_SEEDS);
    }

    /** From a compost bin; what it adds is in projectcookbook:compost. */
    public static final DeferredItem<CompostItem> COMPOST = ITEMS.registerItem("compost", CompostItem::new);

    /** Holds compost like a bundle (100 per Farming level); dyeable. */
    public static final DeferredItem<CompostBagItem> COMPOST_BAG = ITEMS.registerItem("compost_bag", CompostBagItem::new, properties -> properties.stacksTo(1));

    /** Compost and dirt: ground for berries, sugar cane, kelp, nether wart, saplings..., harvested at Fine quality. */
    public static final DeferredBlock<FertilizerBlock> FERTILIZER_BLOCK = BLOCKS.registerBlock("fertilizer_block", FertilizerBlock::new,
            properties -> properties.mapColor(MapColor.DIRT).strength(0.6F).sound(SoundType.ROOTED_DIRT));
    public static final DeferredItem<BlockItem> FERTILIZER_BLOCK_ITEM = ITEMS.registerSimpleBlockItem("fertilizer_block", FERTILIZER_BLOCK);

    public static final DeferredBlock<CompostBinBlock> COMPOST_BIN = BLOCKS.registerBlock("composter_block", CompostBinBlock::new,
            properties -> properties.mapColor(MapColor.WOOD).strength(0.6F).sound(SoundType.WOOD).noOcclusion());
    public static final DeferredItem<BlockItem> COMPOST_BIN_ITEM = ITEMS.registerSimpleBlockItem("composter_block", COMPOST_BIN);

    // Crop sticks (grow a crop and keep its genes) and breeder sticks (crossbreed it from the crop sticks around it)
    public static final DeferredBlock<CropSticksBlock> CROP_STICKS = BLOCKS.registerBlock("crop_sticks", properties -> new CropSticksBlock(false, properties),
            properties -> properties.mapColor(MapColor.WOOD).instabreak().noCollision().sound(SoundType.WOOD).noOcclusion());
    public static final DeferredBlock<CropSticksBlock> CROP_BREEDER_STICKS = BLOCKS.registerBlock("crop_breeder_sticks", properties -> new CropSticksBlock(true, properties),
            properties -> properties.mapColor(MapColor.WOOD).instabreak().noCollision().sound(SoundType.WOOD).noOcclusion());
    public static final DeferredItem<CropSticksItem> CROP_STICKS_ITEM = ITEMS.registerItem("crop_sticks",
            properties -> new CropSticksItem(CROP_STICKS.get(), properties), properties -> properties.useBlockDescriptionPrefix());
    public static final DeferredItem<CropSticksItem> CROP_BREEDER_STICKS_ITEM = ITEMS.registerItem("crop_breeder_sticks",
            properties -> new CropSticksItem(CROP_BREEDER_STICKS.get(), properties), properties -> properties.useBlockDescriptionPrefix());

    // Watering cans: area as the hoes (radius), capacity in buckets (9 waterings of the area, rounded up; netherite 100)
    public static final DeferredItem<WateringCanItem> WATERING_CAN_WOOD = wateringCan("watering_can_wood", 0, 1, false);
    public static final DeferredItem<WateringCanItem> WATERING_CAN_STONE = wateringCan("watering_can_stone", 1, 9, false);
    public static final DeferredItem<WateringCanItem> WATERING_CAN_COPPER = wateringCan("watering_can_copper", 2, 23, false);
    public static final DeferredItem<WateringCanItem> WATERING_CAN_IRON = wateringCan("watering_can_iron", 3, 45, false);
    public static final DeferredItem<WateringCanItem> WATERING_CAN_GOLD = wateringCan("watering_can_gold", 4, 73, false);
    public static final DeferredItem<WateringCanItem> WATERING_CAN_NETHERITE = wateringCan("watering_can_netherite", 4, 100, true);

    private static DeferredItem<WateringCanItem> wateringCan(String name, int radius, int buckets, boolean fireproof) {
        DeferredBlock<WateringCanBlock> block = BLOCKS.registerBlock(name, WateringCanBlock::new,
                properties -> properties.mapColor(MapColor.WOOD).strength(0.5F).sound(SoundType.WOOD).noOcclusion());
        return ITEMS.registerItem(name, properties -> new WateringCanItem(block.get(), radius, buckets, properties),
                properties -> fireproof ? properties.stacksTo(1).useBlockDescriptionPrefix().fireResistant() : properties.stacksTo(1).useBlockDescriptionPrefix());
    }

    /** Every watering can, worst to best. */
    public static List<DeferredItem<WateringCanItem>> wateringCans() {
        return List.of(WATERING_CAN_WOOD, WATERING_CAN_STONE, WATERING_CAN_COPPER, WATERING_CAN_IRON, WATERING_CAN_GOLD, WATERING_CAN_NETHERITE);
    }

    /** Held: the soil of the farmland or crop being looked at, on the reading HUD (or how it all works). */
    public static final DeferredItem<GuideToFarmingItem> GUIDE_TO_FARMING = ITEMS.registerItem("guide_to_farming",
            GuideToFarmingItem::new, properties -> properties.stacksTo(1));

    public static void register(IEventBus eventBus) {
        BLOCKS.register(eventBus);
        ITEMS.register(eventBus);
        eventBus.addListener(PCFarming::registerCapabilities);
    }

    /** Pipes can fill placed watering cans (and take water out of them). */
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.Fluid.BLOCK, PCBlockEntities.WATERING_CAN.get(), (can, side) -> can.tank());
    }
}
