package com.mowmaster.projectcookbook.Registry;

import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Plating.PlateItem;
import com.mowmaster.projectcookbook.Plating.SilverwareItem;
import com.mowmaster.projectcookbook.Plating.PlateTier;
import com.mowmaster.projectcookbook.Plating.ServingDishBlock;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.EnumMap;
import java.util.Map;

public class PCBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(PCReferences.MODID);
    public static final DeferredRegister.Items BLOCK_ITEMS = DeferredRegister.createItems(PCReferences.MODID);

    /** A trencher (stale bread plate) can be eaten: 2 hunger, half a point of saturation. */
    public static final FoodProperties TRENCHER_FOOD = new FoodProperties.Builder().nutrition(2).saturationModifier(0.125F).build();

    /** Plates are items that set down a PlateEntity (Plating/PlateItem). */
    public static final Map<PlateTier, DeferredItem<PlateItem>> PLATE_ITEMS = new EnumMap<>(PlateTier.class);

    static {
        for (PlateTier tier : PlateTier.values()) {
            PLATE_ITEMS.put(tier, BLOCK_ITEMS.registerItem("plate_" + tier.getName(), properties -> new PlateItem(tier, properties), properties -> tier.isEdible()
                    ? properties.stacksTo(16).food(TRENCHER_FOOD)
                    : properties.stacksTo(16)));
        }
    }

    public static final DeferredBlock<ServingDishBlock> SERVING_DISH = BLOCKS.registerBlock("serving_dish", ServingDishBlock::new,
            properties -> properties.mapColor(MapColor.TERRACOTTA_ORANGE).strength(0.5F).sound(SoundType.DECORATED_POT).noOcclusion().pushReaction(PushReaction.POPPED));
    public static final DeferredItem<BlockItem> SERVING_DISH_ITEM = BLOCK_ITEMS.registerSimpleBlockItem("serving_dish", SERVING_DISH, properties -> properties.stacksTo(16));

    /** Eat from plates with the eating animation (Plating/SilverwareItem). */
    public static final DeferredItem<SilverwareItem> SILVERWARE = BLOCK_ITEMS.registerItem("silverware", SilverwareItem::new, properties -> properties.stacksTo(1));

    // Unfired plates, smelted into terracotta and porcelain plates
    public static final DeferredItem<Item> UNFIRED_CLAY_PLATE = BLOCK_ITEMS.registerSimpleItem("unfired_clay_plate", properties -> properties.stacksTo(16));
    public static final DeferredItem<Item> UNFIRED_PORCELAIN_PLATE = BLOCK_ITEMS.registerSimpleItem("unfired_porcelain_plate", properties -> properties.stacksTo(16));

    public static void register(IEventBus eventBus) {
        BLOCKS.register(eventBus);
        BLOCK_ITEMS.register(eventBus);
    }
}
