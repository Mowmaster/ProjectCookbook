package com.mowmaster.projectcookbook.Brewing;

import com.mowmaster.projectcookbook.Registry.PCBrewing;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BonemealSource;
import net.minecraft.world.level.block.GrowingPlantBodyBlock;
import net.minecraft.world.level.block.GrowingPlantHeadBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;

/** The lower blocks of a hops vine (HopsBlock is its growing top). They ripen cones too. */
public class HopsPlantBlock extends GrowingPlantBodyBlock {
    public HopsPlantBlock(Properties properties) {
        super(properties, Direction.UP, HopsBlock.SHAPE, false);
        registerDefaultState(stateDefinition.any().setValue(HopsBlock.CONES, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(HopsBlock.CONES);
    }

    @Override
    protected GrowingPlantHeadBlock getHeadBlock() {
        return PCBrewing.HOPS.get();
    }

    @Override
    protected BlockState updateHeadAfterConvertedFromBody(BlockState body, BlockState head) {
        return head.setValue(HopsBlock.CONES, body.getValue(HopsBlock.CONES));
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return HopsBlock.canGrowOn(level, pos);
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return !state.getValue(HopsBlock.CONES);
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        HopsBlock.ripen(state, level, pos, random);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        return HopsBlock.pick(state, level, pos, player);
    }

    @Override
    public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state, BonemealSource source) {
        return !state.getValue(HopsBlock.CONES);
    }

    @Override
    public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state, BonemealSource source) {
        return true;
    }

    @Override
    public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state, BonemealSource source) {
        level.setBlock(pos, state.setValue(HopsBlock.CONES, true), Block.UPDATE_CLIENTS);
    }

    @Override
    protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
        return new ItemStack(PCBrewing.HOPS_RHIZOME.get());
    }
}
