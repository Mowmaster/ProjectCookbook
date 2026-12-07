package com.mowmaster.projectcookbook.Smoking;

import com.mowmaster.projectcookbook.Cooking.CooktopInteractions;
import com.mowmaster.projectcookbook.Cooking.StoveBlock;
import com.mowmaster.projectcookbook.Cooking.StoveTier;
import com.mowmaster.projectcookbook.Registry.PCBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * A smoker firebox (SmokerFireboxBlockEntity): stoke it with coal, charcoal or wood, and it fills the closed building
 * it stands in with smoke. Its opening faces whoever placed it. A smoker box (SmokerBoxBlock) on top flavours the
 * smoke with the wood chips in it.
 */
public class SmokerFireboxBlock extends BaseEntityBlock {
    private static final VoxelShape SHAPE = Block.box(0.5, 0.0, 0.5, 15.5, 14.5, 15.5);

    public SmokerFireboxBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH).setValue(BlockStateProperties.LIT, false)
                .setValue(StoveBlock.FUEL, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        // FUEL: the logs shown inside, in quarters (as the brick stove's coal)
        builder.add(BlockStateProperties.HORIZONTAL_FACING, BlockStateProperties.LIT, StoveBlock.FUEL);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(BlockStateProperties.HORIZONTAL_FACING, rotation.rotate(state.getValue(BlockStateProperties.HORIZONTAL_FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(BlockStateProperties.HORIZONTAL_FACING)));
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SmokerFireboxBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, PCBlockEntities.SMOKER_FIREBOX.get(), SmokerFireboxBlockEntity::tick);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty() || !(level.getBlockEntity(pos) instanceof SmokerFireboxBlockEntity firebox)) return InteractionResult.TRY_WITH_EMPTY_HAND;
        if (!StoveTier.isAnyFuel(stack)) return InteractionResult.TRY_WITH_EMPTY_HAND;
        if (!SmokerFireboxBlockEntity.acceptsFuel(stack)) {
            if (!level.isClientSide()) CooktopInteractions.message(player, "wrong_fuel_smoker");
            return InteractionResult.FAIL;
        }
        if (!firebox.canAddFuel(stack)) {
            if (!level.isClientSide()) CooktopInteractions.message(player, "firebox_full");
            return InteractionResult.FAIL;
        }
        if (!level.isClientSide()) {
            firebox.addFuel(stack);
            stack.consume(1, player);
        }
        return InteractionResult.SUCCESS;
    }

    /** Flames in the opening, and smoke from the grate. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(BlockStateProperties.LIT)) return;
        Direction front = state.getValue(BlockStateProperties.HORIZONTAL_FACING);
        if (random.nextFloat() < 0.3F) {
            double x = pos.getX() + 0.5 + front.getStepX() * 0.52, z = pos.getZ() + 0.5 + front.getStepZ() * 0.52;
            level.addParticle(ParticleTypes.SMALL_FLAME, x + (random.nextDouble() - 0.5) * 0.3 * Math.abs(front.getStepZ()), pos.getY() + 0.3 + random.nextDouble() * 0.2,
                    z + (random.nextDouble() - 0.5) * 0.3 * Math.abs(front.getStepX()), 0, 0, 0);
        }
        // Smoke up through the grate, unless a smoker box sits on it (it smokes instead)
        if (random.nextFloat() < 0.2F && !(level.getBlockState(pos.above()).getBlock() instanceof SmokerBoxBlock)) {
            level.addParticle(ParticleTypes.SMOKE, pos.getX() + 0.3 + random.nextDouble() * 0.4, pos.getY() + 0.92, pos.getZ() + 0.3 + random.nextDouble() * 0.4, 0, 0.02, 0);
        }
    }
}
