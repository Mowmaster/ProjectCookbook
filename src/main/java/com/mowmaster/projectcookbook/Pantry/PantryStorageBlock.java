package com.mowmaster.projectcookbook.Pantry;

import com.mowmaster.mowlib.tint.IColorableBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A storage canister or bag (PantryStorageBlockEntity): a kitchen container for flours, sugars and spices, worked with
 * PantryClicks (right-click puts in, left-click takes out; a spice jar held on it is emptied in or filled). It shows
 * how full it is (FILL, eighths). A canister can be labelled, and right-clicked with a block takes that block's colour;
 * a bag is dyed.
 */
public class PantryStorageBlock extends BaseEntityBlock implements IColorableBlock {
    public static final IntegerProperty FILL = IntegerProperty.create("fill", 0, 8);

    public enum Style {
        CANISTER(Block.box(3.0, 0.0, 3.0, 13.0, 12.0, 13.0)),
        BAG(Block.box(1.0, 0.0, 1.0, 15.0, 16.0, 15.0));

        private final VoxelShape shape;

        Style(VoxelShape shape) {
            this.shape = shape;
        }
    }

    private final int capacity;
    private final Style style;

    public PantryStorageBlock(int capacity, Style style, Properties properties) {
        super(properties);
        this.capacity = capacity;
        this.style = style;
        registerDefaultState(stateDefinition.any().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH).setValue(FILL, 0));
    }

    public int capacity() {
        return capacity;
    }

    public Style style() {
        return style;
    }

    /** How full it looks, in eighths: anything in shows at least one. */
    public static int fillLevel(int units, int capacity) {
        if (units <= 0) return 0;
        return Math.max(1, Math.min(8, (int) Math.ceil(units * 8.0 / capacity)));
    }

    static void updateFill(Level level, BlockPos pos, BlockState state, int units, int capacity) {
        if (!state.hasProperty(FILL)) return;
        int fill = fillLevel(units, capacity);
        if (state.getValue(FILL) != fill) level.setBlock(pos, state.setValue(FILL, fill), Block.UPDATE_ALL);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BlockStateProperties.HORIZONTAL_FACING, FILL);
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
        return style.shape;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PantryStorageBlockEntity(pos, state);
    }

    // ---- Tint: region 0 the contents, region 1 the shell (dyed, for a bag) ----

    @Override
    public int getTintRegionCount() {
        return 2;
    }

    @Override
    public int getTintRegion(BlockState state, BlockHitResult hit) {
        return 1;
    }

    @Override
    public boolean usesTintBlockEntity() {
        return false;
    }

    /** Whether a held block can give a canister its colour: any block but our kitchen storage. */
    static boolean givesLook(ItemStack stack) {
        return stack.getItem() instanceof BlockItem blockItem && !(blockItem.getBlock() instanceof PantryStorageBlock) && !(blockItem.getBlock() instanceof SpiceRackBlock);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof PantryStorageBlockEntity storage)) return InteractionResult.TRY_WITH_EMPTY_HAND;
        if (style == Style.BAG) {
            InteractionResult dyed = tryDyeBlock(stack, state, level, pos, player, hit);
            if (dyed != InteractionResult.TRY_WITH_EMPTY_HAND) return dyed;
        }
        if (PantryClicks.use(storage, player, stack, level, hit.getLocation(), style == Style.CANISTER)) return InteractionResult.SUCCESS;
        // A canister takes the colour of a block it's right-clicked with
        if (style == Style.CANISTER && givesLook(stack)) {
            if (!level.isClientSide()) {
                BlockState look = ((BlockItem) stack.getItem()).getBlock().defaultBlockState();
                storage.setShell(look.getMapColor(level, pos).col);
                level.playSound(null, pos, look.getSoundType().getPlaceSound(), SoundSource.BLOCKS, 0.6F, 1.2F);
            }
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.TRY_WITH_EMPTY_HAND;
    }
}
