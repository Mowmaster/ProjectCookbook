package com.mowmaster.projectcookbook.Brewing;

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

import java.util.function.Supplier;

/** The lower blocks of a climbing vine (ClimbingVineBlock is its growing top). They ripen fruit too. */
public class ClimbingVinePlantBlock extends GrowingPlantBodyBlock {
    private final Supplier<? extends ClimbingVineBlock> head;

    public ClimbingVinePlantBlock(Properties properties, Supplier<? extends ClimbingVineBlock> head) {
        super(properties, Direction.UP, ClimbingVineBlock.SHAPE, false);
        this.head = head;
        registerDefaultState(stateDefinition.any().setValue(ClimbingVineBlock.RIPE, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(ClimbingVineBlock.RIPE);
    }

    @Override
    protected GrowingPlantHeadBlock getHeadBlock() {
        return head.get();
    }

    @Override
    protected BlockState updateHeadAfterConvertedFromBody(BlockState body, BlockState head) {
        return head.setValue(ClimbingVineBlock.RIPE, body.getValue(ClimbingVineBlock.RIPE));
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return head.get().canGrowOn(level, pos);
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return !state.getValue(ClimbingVineBlock.RIPE);
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        ClimbingVineBlock.ripen(state, level, pos, random);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        return head.get().pick(state, level, pos, player);
    }

    @Override
    public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state, BonemealSource source) {
        return !state.getValue(ClimbingVineBlock.RIPE);
    }

    @Override
    public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state, BonemealSource source) {
        return true;
    }

    @Override
    public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state, BonemealSource source) {
        level.setBlock(pos, state.setValue(ClimbingVineBlock.RIPE, true), Block.UPDATE_CLIENTS);
    }

    @Override
    protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
        return new ItemStack(head.get().planter());
    }
}
