package com.mowmaster.projectcookbook.Registry;

import com.mowmaster.projectcookbook.Cooking.CommonOvenWarmerBlock;
import com.mowmaster.projectcookbook.Cooking.CommonStoveBlock;
import com.mowmaster.projectcookbook.Cooking.CookwareItem;
import com.mowmaster.projectcookbook.Cooking.CookwareMaterial;
import com.mowmaster.projectcookbook.Cooking.CookwareType;
import com.mowmaster.projectcookbook.Cooking.CuttingBoardBlock;
import com.mowmaster.projectcookbook.Cooking.DialStoveBlock;
import com.mowmaster.projectcookbook.Cooking.DualOvenWarmerBlock;
import com.mowmaster.projectcookbook.Cooking.PoorOvenBlock;
import com.mowmaster.projectcookbook.Cooking.PoorStoveBlock;
import com.mowmaster.projectcookbook.Cooking.StoveTier;
import com.mowmaster.projectcookbook.Food.QualityScaledEffects;
import com.mowmaster.projectcookbook.PCReferences;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Kitchen workstations: stoves, ovens and warmers, cookware, cutting board and knife, fuels, and what they make. */
public class PCCooking {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(PCReferences.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(PCReferences.MODID);

    private static BlockBehaviour.Properties kitchen(BlockBehaviour.Properties properties, MapColor color, SoundType sound, float strength) {
        return properties.mapColor(color).strength(strength).sound(sound).noOcclusion()
                .lightLevel(state -> state.getValue(BlockStateProperties.LIT) ? 13 : 0);
    }

    // ---- Stoves (Cooking/StoveTier) ----

    public static final DeferredBlock<PoorStoveBlock> STOVE_POOR = BLOCKS.registerBlock("stove_poor", PoorStoveBlock::new,
            properties -> kitchen(properties, MapColor.COLOR_RED, SoundType.STONE, 2.0F));
    public static final DeferredBlock<CommonStoveBlock> STOVE_COMMON = BLOCKS.registerBlock("stove_common", CommonStoveBlock::new,
            properties -> kitchen(properties, MapColor.METAL, SoundType.METAL, 3.5F));
    public static final DeferredBlock<DialStoveBlock> STOVE_FINE = BLOCKS.registerBlock("stove_fine", properties -> new DialStoveBlock(StoveTier.FINE, properties),
            properties -> kitchen(properties, MapColor.METAL, SoundType.METAL, 3.5F));
    public static final DeferredBlock<DialStoveBlock> STOVE_EXQUISITE = BLOCKS.registerBlock("stove_exquisite", properties -> new DialStoveBlock(StoveTier.EXQUISITE, properties),
            properties -> kitchen(properties, MapColor.GOLD, SoundType.METAL, 3.5F));

    // ---- Ovens and oven/warmers ----

    public static final DeferredBlock<PoorOvenBlock> OVEN_POOR = BLOCKS.registerBlock("oven_poor", PoorOvenBlock::new,
            properties -> kitchen(properties, MapColor.COLOR_RED, SoundType.STONE, 2.0F));
    public static final DeferredBlock<CommonOvenWarmerBlock> OVEN_WARMER_COMMON = BLOCKS.registerBlock("oven_warmer_common", CommonOvenWarmerBlock::new,
            properties -> kitchen(properties, MapColor.METAL, SoundType.METAL, 3.5F));
    public static final DeferredBlock<DualOvenWarmerBlock> OVEN_WARMER_FINE = BLOCKS.registerBlock("oven_warmer_fine", properties -> new DualOvenWarmerBlock(StoveTier.FINE, properties),
            properties -> kitchen(properties, MapColor.METAL, SoundType.METAL, 3.5F));
    public static final DeferredBlock<DualOvenWarmerBlock> OVEN_WARMER_EXQUISITE = BLOCKS.registerBlock("oven_warmer_exquisite", properties -> new DualOvenWarmerBlock(StoveTier.EXQUISITE, properties),
            properties -> kitchen(properties, MapColor.GOLD, SoundType.METAL, 3.5F));

    public static final DeferredItem<BlockItem> STOVE_POOR_ITEM = ITEMS.registerSimpleBlockItem("stove_poor", STOVE_POOR);
    public static final DeferredItem<BlockItem> OVEN_POOR_ITEM = ITEMS.registerSimpleBlockItem("oven_poor", OVEN_POOR);
    public static final DeferredItem<BlockItem> STOVE_COMMON_ITEM = ITEMS.registerSimpleBlockItem("stove_common", STOVE_COMMON);
    public static final DeferredItem<BlockItem> OVEN_WARMER_COMMON_ITEM = ITEMS.registerSimpleBlockItem("oven_warmer_common", OVEN_WARMER_COMMON);
    public static final DeferredItem<BlockItem> STOVE_FINE_ITEM = ITEMS.registerSimpleBlockItem("stove_fine", STOVE_FINE);
    public static final DeferredItem<BlockItem> OVEN_WARMER_FINE_ITEM = ITEMS.registerSimpleBlockItem("oven_warmer_fine", OVEN_WARMER_FINE);
    public static final DeferredItem<BlockItem> STOVE_EXQUISITE_ITEM = ITEMS.registerSimpleBlockItem("stove_exquisite", STOVE_EXQUISITE);
    public static final DeferredItem<BlockItem> OVEN_WARMER_EXQUISITE_ITEM = ITEMS.registerSimpleBlockItem("oven_warmer_exquisite", OVEN_WARMER_EXQUISITE);

    /** Stove and oven blocks, poor to exquisite (each stove followed by its oven or oven/warmer). */
    public static List<DeferredItem<BlockItem>> stationItems() {
        return List.of(STOVE_POOR_ITEM, OVEN_POOR_ITEM, STOVE_COMMON_ITEM, OVEN_WARMER_COMMON_ITEM,
                STOVE_FINE_ITEM, OVEN_WARMER_FINE_ITEM, STOVE_EXQUISITE_ITEM, OVEN_WARMER_EXQUISITE_ITEM);
    }

    // ---- Fuels for the fine and exquisite stoves (each bottle burns as long as a piece of coal) ----

    /** Brewed from a block of coal into a water bottle. */
    public static final DeferredItem<Item> SYN_GAS = ITEMS.registerSimpleItem("syn_gas", properties -> properties.stacksTo(16));
    /** Water bottle brewed with redstone; brewed with copper into bottled lightning. */
    public static final DeferredItem<Item> RED_WATER = ITEMS.registerSimpleItem("red_water", properties -> properties.stacksTo(16));
    /** From red water and copper, or a glass bottle used on a charged creeper. */
    public static final DeferredItem<Item> BOTTLED_LIGHTNING = ITEMS.registerSimpleItem("bottled_lightning", properties -> properties.stacksTo(16));

    /** Right-click a frying pan on a burner with it: oil for a batch or two of frying (and seasoning iron). */
    public static final DeferredItem<Item> COOKING_OIL = ITEMS.registerSimpleItem("cooking_oil", properties -> properties.stacksTo(16));

    // ---- Cookware: frying pans, cooking pots and stock pots in five materials ----

    public static final Map<CookwareType, Map<CookwareMaterial, DeferredItem<CookwareItem>>> COOKWARE = new EnumMap<>(CookwareType.class);

    static {
        for (CookwareType type : CookwareType.values()) {
            Map<CookwareMaterial, DeferredItem<CookwareItem>> byMaterial = new EnumMap<>(CookwareMaterial.class);
            for (CookwareMaterial material : CookwareMaterial.values()) {
                String name = cookwareName(type) + "_" + material.getSerializedName();
                byMaterial.put(material, ITEMS.registerItem(name, properties -> new CookwareItem(type, material, properties),
                        properties -> cookwareProperties(properties, type, material)));
            }
            COOKWARE.put(type, byMaterial);
        }
    }

    /** Netherite doesn't burn; a gold frying pan is non-stick and always sparkles. */
    private static Item.Properties cookwareProperties(Item.Properties properties, CookwareType type, CookwareMaterial material) {
        properties.stacksTo(1);
        if (material == CookwareMaterial.NETHERITE) properties.fireResistant();
        if (material == CookwareMaterial.GOLD && type == CookwareType.PAN) properties.component(net.minecraft.core.component.DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        return properties;
    }

    public static String cookwareName(CookwareType type) {
        return switch (type) {
            case PAN -> "frying_pan";
            case POT -> "cooking_pot";
            case STOCK_POT -> "stock_pot";
        };
    }

    public static DeferredItem<CookwareItem> cookware(CookwareType type, CookwareMaterial material) {
        return COOKWARE.get(type).get(material);
    }

    /** Every pan and pot, by type then material. */
    public static List<DeferredItem<CookwareItem>> allCookware() {
        List<DeferredItem<CookwareItem>> all = new ArrayList<>();
        for (CookwareType type : CookwareType.values()) all.addAll(COOKWARE.get(type).values());
        return all;
    }

    // ---- Cutting board, knife, results ----

    public static final DeferredBlock<CuttingBoardBlock> CUTTING_BOARD = BLOCKS.registerBlock("cutting_board", CuttingBoardBlock::new,
            properties -> properties.mapColor(MapColor.WOOD).strength(0.8F).sound(SoundType.WOOD).noOcclusion().pushReaction(PushReaction.POPPED));
    public static final DeferredItem<BlockItem> CUTTING_BOARD_ITEM = ITEMS.registerSimpleBlockItem("cutting_board", CUTTING_BOARD);

    /** Chops on the cutting board; a quality tool (projectcookbook:quality_tools). */
    public static final DeferredItem<Item> KITCHEN_KNIFE = ITEMS.registerSimpleItem("kitchen_knife", properties -> properties.durability(250));

    public static final FoodProperties FRIED_EGG_FOOD = new FoodProperties.Builder().nutrition(5).saturationModifier(0.6F).build();
    public static final DeferredItem<Item> FRIED_EGG = ITEMS.registerSimpleItem("fried_egg",
            properties -> properties.food(FRIED_EGG_FOOD, Consumables.defaultFood().onConsume(QualityScaledEffects.saturationOnly()).build()));

    /** What burnt food becomes. Not edible, but it burns: a little stove fuel. */
    public static final DeferredItem<Item> BURNT_FOOD = ITEMS.registerSimpleItem("burnt_food");

    public static void register(IEventBus eventBus) {
        BLOCKS.register(eventBus);
        ITEMS.register(eventBus);
        eventBus.addListener(PCCooking::registerCapabilities);
    }

    /** Hoppers can feed fuel into cast-iron, fine and exquisite stoves (and take their empty bottles back out). */
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.Item.BLOCK, PCBlockEntities.STOVE.get(),
                (stove, side) -> stove.tier() == StoveTier.POOR ? null : stove.fuelInbox());
    }
}
