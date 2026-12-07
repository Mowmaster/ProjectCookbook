package com.mowmaster.projectcookbook.Dairy;

import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.mowlib.tint.IColorableBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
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
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import com.mowmaster.projectcookbook.Registry.PCBlockEntities;
import org.jspecify.annotations.Nullable;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A butter churn (ButterChurnBlockEntity). Right-click with cream bottles (sweet butter) or bowls of sour cream or
 * crème fraîche (cultured butter), up to four; then right-click empty-handed to set it churning. The dasher works by
 * itself until the butter comes. The buttermilk left in it fills glass bottles. Churning trains Ranching, which caps the
 * butter. It is tinted the wood of the cask it was made from (MowLib tinting: tintindex 0, from its block entity).
 */
public class ButterChurnBlock extends BaseEntityBlock implements IColorableBlock {
    private static final VoxelShape SHAPE = Block.box(2.0, 0.0, 2.0, 14.0, 16.0, 14.0);
    /**
     * Never true in the world: the churn's block model is its barrel alone, and dasher=true is the dasher's model, which
     * Client/ButterChurnRenderer draws on top, moving it up and down while it churns.
     */
    public static final BooleanProperty DASHER = BooleanProperty.create("dasher");

    public ButterChurnBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH).setValue(DASHER, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BlockStateProperties.HORIZONTAL_FACING, DASHER);
    }

    /** Its own block entity (the wood and contents) instead of MowLib's plain tint one. */
    @Override
    public boolean usesTintBlockEntity() {
        return false;
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, PCBlockEntities.BUTTER_CHURN.get(), ButterChurnBlockEntity::tick);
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
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ButterChurnBlockEntity(pos, state);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    static void say(Player player, String key) {
        player.sendOverlayMessage(Component.translatable("churn." + PCReferences.MODID + "." + key));
    }

    static void give(Player player, InteractionHand hand, ItemStack stack, ItemStack result) {
        if (player.getAbilities().instabuild) {
            if (!player.getInventory().contains(result)) player.getInventory().add(result);
            return;
        }
        stack.shrink(1);
        if (stack.isEmpty()) player.setItemInHand(hand, result);
        else if (!player.getInventory().add(result)) Block.popResource(player.level(), player.blockPosition(), result);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof ButterChurnBlockEntity churn)) return InteractionResult.TRY_WITH_EMPTY_HAND;
        boolean server = !level.isClientSide();
        if (ButterChurnBlockEntity.isCream(stack)) {
            if (!churn.canAdd(stack)) {
                if (server) say(player, churn.buttermilk() > 0 ? "has_buttermilk" : "cant_add");
                return InteractionResult.FAIL;
            }
            if (server) {
                churn.add(stack);
                give(player, hand, stack, new ItemStack(stack.is(com.mowmaster.projectcookbook.Registry.PCDairy.CREAM.get()) ? Items.GLASS_BOTTLE : Items.BOWL));
                level.playSound(null, pos, SoundEvents.BOTTLE_EMPTY, SoundSource.BLOCKS, 1.0F, 1.0F);
            }
            return InteractionResult.SUCCESS;
        }
        if (stack.is(Items.GLASS_BOTTLE) && churn.buttermilk() > 0) {
            if (server) {
                give(player, hand, stack, churn.takeButtermilk());
                level.playSound(null, pos, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 1.0F, 1.0F);
            }
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.TRY_WITH_EMPTY_HAND;
    }

    /** Empty-handed: sets the dasher going. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof ButterChurnBlockEntity churn)) return InteractionResult.PASS;
        if (churn.working()) {
            if (!level.isClientSide()) say(player, "churning");
            return InteractionResult.PASS;
        }
        if (churn.units() <= 0) {
            if (!level.isClientSide()) say(player, churn.buttermilk() > 0 ? "take_buttermilk" : "needs_cream");
            return InteractionResult.PASS;
        }
        if (!level.isClientSide() && churn.start(player)) {
            level.playSound(null, pos, SoundEvents.HONEY_BLOCK_SLIDE, SoundSource.BLOCKS, 0.6F, 1.0F);
            say(player, "started");
        }
        return InteractionResult.SUCCESS;
    }
}
