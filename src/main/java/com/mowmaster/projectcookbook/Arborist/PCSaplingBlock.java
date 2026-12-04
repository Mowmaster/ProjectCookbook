package com.mowmaster.projectcookbook.Arborist;

import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.grower.TreeGrower;

/** A sapling of one of our trees (Registry/PCTrees); vanilla's constructor isn't public. */
public class PCSaplingBlock extends SaplingBlock {
    public PCSaplingBlock(TreeGrower grower, Properties properties) {
        super(grower, properties);
    }
}
