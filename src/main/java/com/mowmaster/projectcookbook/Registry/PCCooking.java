package com.mowmaster.projectcookbook.Registry;

import com.mowmaster.projectcookbook.Cooking.CookwareItem;
import com.mowmaster.projectcookbook.Cooking.CookwareType;
import com.mowmaster.projectcookbook.Cooking.CuttingBoardBlock;
import com.mowmaster.projectcookbook.Cooking.StoveBlock;
import com.mowmaster.projectcookbook.Food.QualityScaledEffects;
import com.mowmaster.projectcookbook.PCReferences;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Kitchen workstations: stove, cookware, cutting board and knife, and what they make. */
public class PCCooking {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(PCReferences.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(PCReferences.MODID);

    public static final DeferredBlock<StoveBlock> STOVE = BLOCKS.registerBlock("stove", StoveBlock::new,
            properties -> properties.mapColor(MapColor.METAL).strength(3.5F).sound(SoundType.METAL)
                    .lightLevel(state -> state.getValue(BlockStateProperties.LIT) ? 13 : 0));
    public static final DeferredItem<BlockItem> STOVE_ITEM = ITEMS.registerSimpleBlockItem("stove", STOVE);

    public static final DeferredBlock<CuttingBoardBlock> CUTTING_BOARD = BLOCKS.registerBlock("cutting_board", CuttingBoardBlock::new,
            properties -> properties.mapColor(MapColor.WOOD).strength(0.8F).sound(SoundType.WOOD).noOcclusion().pushReaction(PushReaction.POPPED));
    public static final DeferredItem<BlockItem> CUTTING_BOARD_ITEM = ITEMS.registerSimpleBlockItem("cutting_board", CUTTING_BOARD);

    public static final DeferredItem<CookwareItem> FRYING_PAN = ITEMS.registerItem("frying_pan",
            properties -> new CookwareItem(CookwareType.PAN, properties), properties -> properties.stacksTo(1));
    public static final DeferredItem<CookwareItem> COOKING_POT = ITEMS.registerItem("cooking_pot",
            properties -> new CookwareItem(CookwareType.POT, properties), properties -> properties.stacksTo(1));

    /** Chops on the cutting board; a quality tool (projectcookbook:quality_tools). Later for butchery too. */
    public static final DeferredItem<Item> KITCHEN_KNIFE = ITEMS.registerSimpleItem("kitchen_knife", properties -> properties.durability(250));

    public static final FoodProperties FRIED_EGG_FOOD = new FoodProperties.Builder().nutrition(5).saturationModifier(0.6F).build();
    public static final DeferredItem<Item> FRIED_EGG = ITEMS.registerSimpleItem("fried_egg",
            properties -> properties.food(FRIED_EGG_FOOD, Consumables.defaultFood().onConsume(QualityScaledEffects.saturationOnly()).build()));

    /** What burnt food becomes. Not edible, but it burns: a little stove fuel. */
    public static final DeferredItem<Item> BURNT_FOOD = ITEMS.registerSimpleItem("burnt_food");

    public static void register(IEventBus eventBus) {
        BLOCKS.register(eventBus);
        ITEMS.register(eventBus);
    }
}
