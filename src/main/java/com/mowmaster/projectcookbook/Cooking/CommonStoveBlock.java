package com.mowmaster.projectcookbook.Cooking;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;

/**
 * The cast-iron stove: right-click the firebox door (the front) empty-handed to open or shut it; fuel goes in while
 * it's open (or from a hopper, any time). Door shut, it always runs High; open, its heat follows the fuel like a brick
 * stove. Oven/warmers placed beside it make a range (OvenWarmerBlockEntity).
 */
public class CommonStoveBlock extends StoveBlock {
    public CommonStoveBlock(Properties properties) {
        super(StoveTier.COMMON, properties);
        registerDefaultState(defaultBlockState().setValue(FUEL, 0).setValue(BlockStateProperties.OPEN, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(FUEL, BlockStateProperties.OPEN);
    }

    @Override
    protected boolean canStoke(BlockState state, StoveBlockEntity stove, Player player, Level level) {
        if (state.getValue(BlockStateProperties.OPEN)) return true;
        if (!level.isClientSide()) CooktopInteractions.message(player, "open_firebox");
        return false;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (isFront(state, hit)) {
            if (!level.isClientSide()) {
                boolean open = !state.getValue(BlockStateProperties.OPEN);
                level.setBlock(pos, state.setValue(BlockStateProperties.OPEN, open), Block.UPDATE_ALL);
                level.playSound(null, pos, open ? SoundEvents.IRON_TRAPDOOR_OPEN : SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 0.7F, 1.2F);
            }
            return InteractionResult.SUCCESS;
        }
        return super.useWithoutItem(state, level, pos, player, hit);
    }
}
