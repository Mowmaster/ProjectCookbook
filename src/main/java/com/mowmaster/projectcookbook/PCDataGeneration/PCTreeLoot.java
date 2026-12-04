package com.mowmaster.projectcookbook.PCDataGeneration;

import com.mowmaster.projectcookbook.Registry.PCTrees;
import net.minecraft.data.loot.BlockLootSubProvider;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.level.block.Block;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.minecraft.world.flag.FeatureFlags;

import java.util.Set;

/**
 * Loot tables for our trees' blocks: logs, wood and planks drop themselves; leaves drop as vanilla's do (saplings and
 * sticks, themselves with shears or silk touch), and apple leaves apples too, as oak leaves.
 */
public class PCTreeLoot extends BlockLootSubProvider {
    private static final float[] SAPLING_CHANCES = {0.05F, 0.0625F, 0.083333336F, 0.1F};

    public PCTreeLoot(Context context) {
        super(Set.of(), FeatureFlags.REGISTRY.allFlags(), context);
    }

    /**
     * Only our trees' blocks (NeoForge's hook; vanilla checks every block in the game has a table). No @Override, so
     * this compiles even where the hook is missing.
     */
    protected Iterable<Block> getKnownBlocks() {
        List<Block> blocks = new ArrayList<>();
        for (PCTrees.Tree tree : PCTrees.TREES) {
            for (var block : tree.blocks()) blocks.add(block.get());
        }
        return blocks;
    }

    @Override
    protected void generate() {
        for (PCTrees.Tree tree : PCTrees.TREES) {
            dropSelf(tree.log().get());
            dropSelf(tree.strippedLog().get());
            dropSelf(tree.logWood().get());
            dropSelf(tree.strippedWood().get());
            dropSelf(tree.planks().get());
            dropSelf(tree.sapling().get());
            if (tree.apples()) add(tree.leaves().get(), block -> createOakLeavesDrops(block, tree.sapling().get(), SAPLING_CHANCES));
            else add(tree.leaves().get(), block -> createLeavesDrops(block, tree.sapling().get(), SAPLING_CHANCES));
        }
    }
}
