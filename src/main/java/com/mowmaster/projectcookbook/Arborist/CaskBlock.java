package com.mowmaster.projectcookbook.Arborist;

import com.mowmaster.mowlib.tint.IColorableBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A wooden cask (two barrel lids and six staves), tinted its wood's colour (MowLib tinting: tintindex 0; the iron
 * bands aren't tinted). For now just a block: it will hold up to 8 buckets of drink (and items) for ageing, and its
 * wood's cask notes (WoodTypes) are what it will give them.
 */
public class CaskBlock extends BaseEntityBlock implements IColorableBlock {
    /** What a cask will hold, in mB (8 buckets). */
    public static final int CAPACITY = 8000;
    private static final VoxelShape SHAPE = Block.box(1.5, 0.0, 1.5, 14.5, 16.0, 14.5);

    public CaskBlock(Properties properties) {
        super(properties);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CaskBlockEntity(pos, state);
    }

    /** Its own block entity (the wood) instead of MowLib's plain tint one. */
    @Override
    public boolean usesTintBlockEntity() {
        return false;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }
}
