package com.mowmaster.projectcookbook.Butchery;

import com.mowmaster.projectcookbook.Items.FirstDraftItemRegistry;
import com.mowmaster.projectcookbook.Registry.PCBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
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
 * A curing rack. Right-click with salt to salt it (4 charges per salt), then with raw meat or fish to hang it
 * (one charge each). Left-click takes a cured piece, or the last raw one back.
 */
public class CuringRackBlock extends BaseEntityBlock implements com.mowmaster.projectcookbook.Smoking.SmokeLoggable, com.mowmaster.projectcookbook.Clicks.LeftClickTakes {
    private static final VoxelShape SHAPE = box(1, 0, 1, 15, 16, 15);

    public CuringRackBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH).setValue(SMOKE, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        // SMOKE: it can stand in a smokehouse's smoke (Smoking/SmokeLoggable)
        builder.add(BlockStateProperties.HORIZONTAL_FACING, SMOKE);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CuringRackBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, PCBlockEntities.CURING_RACK.get(), CuringRackBlockEntity::tick);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty() || !(level.getBlockEntity(pos) instanceof CuringRackBlockEntity rack)) return InteractionResult.TRY_WITH_EMPTY_HAND;

        if (stack.is(FirstDraftItemRegistry.FIRSTDRAFT_SALT.get())) {
            if (!rack.canSalt()) return InteractionResult.FAIL;
            if (!level.isClientSide()) {
                rack.addSalt();
                stack.consume(1, player);
                level.playSound(null, pos, SoundEvents.SAND_PLACE, SoundSource.BLOCKS, 0.6F, 1.4F);
            }
            return InteractionResult.SUCCESS;
        }

        // In a smokehouse's smoke: meat hangs to be smoked, no salt needed
        if (rack.canSmoke(stack)) {
            if (!level.isClientSide()) {
                rack.hangToSmoke(stack);
                stack.consume(1, player);
                level.playSound(null, pos, SoundEvents.WOOL_PLACE, SoundSource.BLOCKS, 0.6F, 1.2F);
            }
            return InteractionResult.SUCCESS;
        }

        if (CuringRackBlockEntity.recipe(stack) != null) {
            if (!rack.canHang(stack)) {
                if (rack.salt() <= 0 && CuringRackBlockEntity.recipe(stack).salt() && level.isClientSide()) {
                    player.sendOverlayMessage(net.minecraft.network.chat.Component.translatable("curing_rack." + com.mowmaster.projectcookbook.PCReferences.MODID + ".needs_salt"));
                }
                return InteractionResult.FAIL;
            }
            if (!level.isClientSide()) {
                rack.hang(stack);
                stack.consume(1, player);
                level.playSound(null, pos, SoundEvents.WOOL_PLACE, SoundSource.BLOCKS, 0.6F, 1.2F);
            }
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.TRY_WITH_EMPTY_HAND;
    }

    // Left-click takes the last thing hung on it back down
    @Override
    public boolean canTake(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        return level.getBlockEntity(pos) instanceof CuringRackBlockEntity rack && !(rack.slots().isEmpty() && rack.smoking().isEmpty());
    }

    @Override
    public void take(BlockState state, net.minecraft.server.level.ServerLevel level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof CuringRackBlockEntity rack)) return;
        ItemStack taken = rack.take();
        if (taken.isEmpty()) return;
        if (!player.getInventory().add(taken)) Block.popResource(level, pos, taken);
        level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.5F, 1.0F);
    }
}
