package com.mowmaster.projectcookbook.Cooking;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

/** The brick oven: sits on a brick stove and bakes at the stove's heat (a quarter as fast with the door open). */
public class PoorOvenBlock extends OvenWarmerBlock {
    public PoorOvenBlock(Properties properties) {
        super(StoveTier.POOR, properties);
        registerDefaultState(defaultBlockState().setValue(BlockStateProperties.OPEN, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(BlockStateProperties.OPEN);
    }

    @Override
    public boolean hasCooktop() {
        return false;
    }

    @Override
    public OvenBox boxAt(BlockState state, BlockHitResult hit, OvenWarmerBlockEntity unit) {
        return OvenBox.OVEN;
    }

    @Override
    public BooleanProperty door(OvenBox box) {
        return BlockStateProperties.OPEN;
    }
}
