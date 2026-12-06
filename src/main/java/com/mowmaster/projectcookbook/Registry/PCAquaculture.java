package com.mowmaster.projectcookbook.Registry;

import com.mowmaster.projectcookbook.Aquaculture.FishNetBlock;
import com.mowmaster.projectcookbook.Aquaculture.LandingNetItem;
import com.mowmaster.projectcookbook.PCReferences;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.List;

/**
 * Aquaculture (Aquaculture/): fish nets to pen fish in, the landing net (the Aquaculturist's tool: reads and scoops up
 * fish), fish food and fattening pellets.
 */
public class PCAquaculture {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(PCReferences.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(PCReferences.MODID);

    /** Hung like a pane: water passes, fish don't. */
    public static final DeferredBlock<FishNetBlock> FISH_NET = BLOCKS.registerBlock("fish_net", FishNetBlock::new,
            properties -> properties.mapColor(MapColor.WOOL).strength(0.4F).sound(SoundType.WOOL).noOcclusion());
    public static final DeferredItem<BlockItem> FISH_NET_ITEM = ITEMS.registerSimpleBlockItem("fish_net", FISH_NET);

    public static final DeferredItem<LandingNetItem> LANDING_NET = ITEMS.registerItem("landing_net", LandingNetItem::new, properties -> properties.stacksTo(1));
    /** A tagged fish's daily feed (protein, vegetable and grain). */
    public static final DeferredItem<Item> FISH_FOOD = ITEMS.registerSimpleItem("fish_food");
    /** Fattening feed for fish and turtles, alongside their daily feed. */
    public static final DeferredItem<Item> FISH_PELLETS = ITEMS.registerSimpleItem("fish_pellets");

    public static List<DeferredItem<? extends Item>> all() {
        return List.of(LANDING_NET, FISH_NET_ITEM, FISH_FOOD, FISH_PELLETS);
    }

    public static void register(IEventBus eventBus) {
        BLOCKS.register(eventBus);
        ITEMS.register(eventBus);
    }
}
