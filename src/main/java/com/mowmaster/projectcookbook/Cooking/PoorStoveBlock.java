package com.mowmaster.projectcookbook.Cooking;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;

/**
 * The brick stove: coal or charcoal only, and it runs as hot as its firebox is full (4 quarters High down to 1 quarter
 * Warm). A poor oven (PoorOvenBlock) can sit on top and take its heat; the burner is covered then.
 */
public class PoorStoveBlock extends StoveBlock {
    public PoorStoveBlock(Properties properties) {
        super(StoveTier.POOR, properties);
        registerDefaultState(defaultBlockState().setValue(FUEL, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(FUEL);
    }
}
