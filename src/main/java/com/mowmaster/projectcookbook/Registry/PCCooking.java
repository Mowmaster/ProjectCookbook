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
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ToolMaterial;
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

    /** A mixing bowl: doughs and seasoning blends, stirred by hand (MixingBowlBlock). */
    public static final DeferredBlock<com.mowmaster.projectcookbook.Cooking.MixingBowlBlock> MIXING_BOWL = BLOCKS.registerBlock("mixing_bowl",
            com.mowmaster.projectcookbook.Cooking.MixingBowlBlock::new,
            properties -> properties.mapColor(MapColor.WOOD).strength(0.8F).sound(SoundType.WOOD).noOcclusion().pushReaction(PushReaction.POPPED));
    public static final DeferredItem<BlockItem> MIXING_BOWL_ITEM = ITEMS.registerSimpleBlockItem("mixing_bowl", MIXING_BOWL);

    // Mixed in the bowl, and cut on the board: dough, noodle dough and the pastas cut from it; Italian seasoning
    public static final DeferredItem<Item> DOUGH = ITEMS.registerSimpleItem("dough");
    public static final DeferredItem<Item> NOODLE_DOUGH = ITEMS.registerSimpleItem("noodle_dough");
    public static final DeferredItem<Item> SPAGHETTI = ITEMS.registerSimpleItem("spaghetti");
    public static final DeferredItem<Item> TAGLIATELLE = ITEMS.registerSimpleItem("tagliatelle");
    public static final DeferredItem<Item> LASAGNA_SHEETS = ITEMS.registerSimpleItem("lasagna_sheets");
    public static final DeferredItem<Item> ITALIAN_SEASONING = ITEMS.registerSimpleItem("italian_seasoning");

    public static List<DeferredItem<Item>> preparedItems() {
        return List.of(DOUGH, NOODLE_DOUGH, SPAGHETTI, TAGLIATELLE, LASAGNA_SHEETS, ITALIAN_SEASONING);
    }

    /** Chops on the cutting board; a quality tool (projectcookbook:quality_tools). */
    /** The cookbook: recipes under bookmarks, read in hand or opened to choose one (Cookbook/). */
    public static final DeferredItem<com.mowmaster.projectcookbook.Cookbook.CookbookItem> COOKBOOK = ITEMS.registerItem("cookbook",
            com.mowmaster.projectcookbook.Cookbook.CookbookItem::new, properties -> properties.stacksTo(1));
    /** Regional cookbooks (dungeon loot): read one to learn its cuisine's recipes. */
    public static final DeferredItem<com.mowmaster.projectcookbook.Cookbook.RegionalCookbookItem> ITALIAN_COOKBOOK = ITEMS.registerItem("italian_cookbook",
            properties -> new com.mowmaster.projectcookbook.Cookbook.RegionalCookbookItem("italian", properties), properties -> properties.stacksTo(1));
    public static final DeferredItem<Item> KITCHEN_KNIFE = ITEMS.registerSimpleItem("kitchen_knife", properties -> properties.durability(250));

    // Chef's knives: chop on the cutting board and cut cheese wheels (tag projectcookbook:chef_knives), quality tools by
    // tier. Half the damage and half the speed of the same tier's knife (PCForaging); each tier's tool material gives
    // durability, enchanting and repairs. Numbers are the total attack damage and attacks per second they show.
    public static final DeferredItem<Item> CHEF_KNIFE_WOOD = chefKnife("knife_chefs_wood", ToolMaterial.WOOD, 1.0F, 1.8F);
    public static final DeferredItem<Item> CHEF_KNIFE_STONE = chefKnife("knife_chefs_stone", ToolMaterial.STONE, 1.25F, 1.8F);
    public static final DeferredItem<Item> CHEF_KNIFE_COPPER = chefKnife("knife_chefs_copper", ToolMaterial.COPPER, 1.375F, 1.8F);
    public static final DeferredItem<Item> CHEF_KNIFE_IRON = chefKnife("knife_chefs_iron", ToolMaterial.IRON, 1.5F, 1.8F);
    public static final DeferredItem<Item> CHEF_KNIFE_GOLD = chefKnife("knife_chefs_gold", ToolMaterial.GOLD, 1.75F, 3.0F);
    public static final DeferredItem<Item> CHEF_KNIFE_NETHERITE = chefKnife("knife_chefs_netherite", ToolMaterial.NETHERITE, 2.0F, 1.8F);

    private static DeferredItem<Item> chefKnife(String name, ToolMaterial material, float damage, float speed) {
        // sword() adds the material's own damage bonus and a player's base 1 damage and 4 speed; take them back off
        return ITEMS.registerSimpleItem(name, properties -> {
            properties.sword(material, damage - 1.0F - material.attackDamageBonus(), speed - 4.0F);
            if (material == ToolMaterial.NETHERITE) properties.fireResistant();
            return properties;
        });
    }

    /** Every chef's knife, worst to best. */
    public static List<DeferredItem<Item>> chefKnives() {
        return List.of(CHEF_KNIFE_WOOD, CHEF_KNIFE_STONE, CHEF_KNIFE_COPPER, CHEF_KNIFE_IRON, CHEF_KNIFE_GOLD, CHEF_KNIFE_NETHERITE);
    }

    /** Knives that chop on the cutting board and cut cheese wheels: the chef's knives and the kitchen knife. */
    public static final TagKey<Item> CHEF_KNIVES = TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(PCReferences.MODID, "chef_knives"));

    /** An apple cut into four on the cutting board: what jellies, butters and syrups are made from. */
    public static final DeferredItem<Item> APPLE_SLICE = ITEMS.registerSimpleItem("apple_slice",
            properties -> properties.food(new FoodProperties.Builder().nutrition(1).saturationModifier(0.3F).build(),
                    Consumables.defaultFood().onConsume(QualityScaledEffects.saturationOnly()).build()));

    /**
     * What a pot following a cookbook recipe makes when the recipe isn't kept to: the poorest quality, feeding only what
     * went in (set on each serving), with no effects.
     */
    public static final DeferredItem<Item> FOOD_GOO = ITEMS.registerSimpleItem("food_goo",
            properties -> properties.food(new FoodProperties.Builder().nutrition(1).saturationModifier(0.1F).build()));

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
