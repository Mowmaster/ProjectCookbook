package com.mowmaster.projectcookbook.Cooking;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/**
 * A cast-iron range unit, placed beside a cast-iron stove (same facing). Next to the stove: a burner one heat lower
 * and an oven at the stove's heat. One further out: a burner two lower and a warmer box. Up to two each side.
 */
public class CommonOvenWarmerBlock extends OvenWarmerBlock {
    public CommonOvenWarmerBlock(Properties properties) {
        super(StoveTier.COMMON, properties);
        registerDefaultState(defaultBlockState().setValue(BlockStateProperties.OPEN, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(BlockStateProperties.OPEN);
    }

    @Override
    public boolean hasCooktop() {
        return true;
    }

    /** Its one door opens whichever box its place in the range gives it (the oven if it isn't connected yet). */
    @Override
    public @Nullable OvenBox boxAt(BlockState state, BlockHitResult hit, OvenWarmerBlockEntity unit) {
        return unit.hasBox(OvenBox.WARMER) ? OvenBox.WARMER : OvenBox.OVEN;
    }

    @Override
    public BooleanProperty door(OvenBox box) {
        return BlockStateProperties.OPEN;
    }
}
