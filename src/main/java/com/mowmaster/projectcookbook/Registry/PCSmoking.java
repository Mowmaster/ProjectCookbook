package com.mowmaster.projectcookbook.Registry;

import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Smoking.SmokeBlock;
import com.mowmaster.projectcookbook.Smoking.SmokerFireboxBlock;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Smoking: the smoker firebox and smoker box, the smoke they fill a smokehouse with, and hooks and chains to hang meat on. */
public class PCSmoking {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(PCReferences.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(PCReferences.MODID);

    public static final DeferredBlock<SmokerFireboxBlock> SMOKER_FIREBOX = BLOCKS.registerBlock("smoker_firebox", SmokerFireboxBlock::new,
            properties -> properties.mapColor(MapColor.COLOR_RED).strength(2.0F, 6.0F).sound(SoundType.STONE).noOcclusion()
                    .lightLevel(state -> state.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT) ? 10 : 0));
    public static final DeferredItem<BlockItem> SMOKER_FIREBOX_ITEM = ITEMS.registerSimpleBlockItem("smoker_firebox", SMOKER_FIREBOX);

    /** Sits on a firebox: wood chips in it flavour the smoke. */
    public static final DeferredBlock<com.mowmaster.projectcookbook.Smoking.SmokerBoxBlock> SMOKER_BOX = BLOCKS.registerBlock("smoker_box", com.mowmaster.projectcookbook.Smoking.SmokerBoxBlock::new,
            properties -> properties.mapColor(MapColor.METAL).strength(1.5F).sound(SoundType.METAL).noOcclusion().pushReaction(PushReaction.POPPED));
    public static final DeferredItem<BlockItem> SMOKER_BOX_ITEM = ITEMS.registerSimpleBlockItem("smoker_box", SMOKER_BOX);

    /** Hangs from a ceiling to lower smoking hooks; smoke spreads through it. */
    public static final DeferredBlock<com.mowmaster.projectcookbook.Smoking.SmokingChainBlock> SMOKING_CHAIN = BLOCKS.registerBlock("smoking_chain", com.mowmaster.projectcookbook.Smoking.SmokingChainBlock::new,
            properties -> properties.mapColor(MapColor.METAL).strength(1.0F).sound(SoundType.CHAIN).noOcclusion().pushReaction(PushReaction.POPPED));
    public static final DeferredItem<BlockItem> SMOKING_CHAIN_ITEM = ITEMS.registerSimpleBlockItem("smoking_chain", SMOKING_CHAIN);

    /** Holds a piece of meat to smoke. */
    public static final DeferredBlock<com.mowmaster.projectcookbook.Smoking.SmokingHookBlock> SMOKING_HOOK = BLOCKS.registerBlock("smoking_hook", com.mowmaster.projectcookbook.Smoking.SmokingHookBlock::new,
            properties -> properties.mapColor(MapColor.METAL).strength(1.0F).sound(SoundType.CHAIN).noOcclusion().pushReaction(PushReaction.POPPED));
    public static final DeferredItem<BlockItem> SMOKING_HOOK_ITEM = ITEMS.registerSimpleBlockItem("smoking_hook", SMOKING_HOOK);

    /** Smoke (no item): like air, put there and taken away by smoker fireboxes. */
    public static final DeferredBlock<SmokeBlock> SMOKE = BLOCKS.registerBlock("smoke", SmokeBlock::new,
            properties -> properties.mapColor(MapColor.NONE).noCollision().replaceable().noLootTable().noOcclusion().instabreak()
                    .pushReaction(PushReaction.POPPED).isViewBlocking((state, level, pos, box) -> false).isSuffocating((state, level, pos) -> false)
                    .isValidSpawn((state, level, pos, type) -> false));

    public static void register(IEventBus eventBus) {
        BLOCKS.register(eventBus);
        ITEMS.register(eventBus);
    }
}
