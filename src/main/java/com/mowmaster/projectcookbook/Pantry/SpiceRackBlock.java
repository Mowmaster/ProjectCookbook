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
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * A spice rack (SpiceRackBlockEntity): hangs against the side of a block (facing away from it) and holds spice jars
 * where they're put (RackLayout: small jars on the small rack, large on the large). Right-click a spot with a jar to
 * put it there; sneak and right-click a jar empty-handed to take it down. A jar on it works as one set down
 * (PantryClicks: right-click puts in, left-click takes out). Right-clicked with any other block, it takes that block's
 * colour (MowLib tint).
 */
public class SpiceRackBlock extends BaseEntityBlock implements IColorableBlock {
    private final boolean large;

    public SpiceRackBlock(boolean large, Properties properties) {
        super(properties);
        this.large = large;
        registerDefaultState(stateDefinition.any().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
    }

    public boolean large() {
        return large;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BlockStateProperties.HORIZONTAL_FACING);
    }

    /** Against the side clicked (facing out from it); on a top or bottom, facing the player. */
    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction face = context.getClickedFace();
        Direction facing = face.getAxis().isHorizontal() ? face : context.getHorizontalDirection().getOpposite();
        BlockState state = defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, facing);
        return state.canSurvive(context.getLevel(), context.getClickedPos()) ? state : null;
    }

    /** Needs a block behind it to hang on. */
    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        Direction back = state.getValue(BlockStateProperties.HORIZONTAL_FACING).getOpposite();
        BlockPos behind = pos.relative(back);
        return level.getBlockState(behind).isFaceSturdy(level, behind, back.getOpposite());
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction direction, BlockPos neighborPos,
                                     BlockState neighborState, RandomSource random) {
        return direction == state.getValue(BlockStateProperties.HORIZONTAL_FACING).getOpposite() && !canSurvive(state, level, pos)
                ? Blocks.AIR.defaultBlockState() : super.updateShape(state, level, ticks, pos, direction, neighborPos, neighborState, random);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(BlockStateProperties.HORIZONTAL_FACING, rotation.rotate(state.getValue(BlockStateProperties.HORIZONTAL_FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(BlockStateProperties.HORIZONTAL_FACING)));
    }

    /** Its shelves, and each jar on them (so a jar can be aimed at). */
    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        Direction facing = state.getValue(BlockStateProperties.HORIZONTAL_FACING);
        VoxelShape shape = RackLayout.shape(facing, 0, 2, 8, 16, 3, 16);
        if (!large) shape = Shapes.or(shape, RackLayout.shape(facing, 0, 9, 8, 16, 10, 16),
                RackLayout.shape(facing, 0, 0, 12, 2, 10, 16), RackLayout.shape(facing, 14, 0, 12, 16, 10, 16));
        if (level.getBlockEntity(pos) instanceof SpiceRackBlockEntity rack) {
            for (int slot = 0; slot < rack.slots(); slot++) {
                if (rack.jar(slot).isEmpty()) continue;
                float[] at = RackLayout.position(large, slot);
                float half = large ? 3.2F : 1.9F, height = large ? 12.2F : 5.0F;
                shape = Shapes.or(shape, RackLayout.shape(facing, at[0] - half, at[1], at[2] - half, at[0] + half, at[1] + height, at[2] + half));
            }
        }
        return shape;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SpiceRackBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, com.mowmaster.projectcookbook.Registry.PCBlockEntities.SPICE_RACK.get(), SpiceRackBlockEntity::tick);
    }

    @Override
    public boolean usesTintBlockEntity() {
        return false;
    }

    /** The slot a click on this rack aims at. */
    public static int slotAt(BlockState state, BlockPos pos, Vec3 hit) {
        Direction facing = state.getValue(BlockStateProperties.HORIZONTAL_FACING);
        Vec3 local = RackLayout.toModel(facing, pos, hit);
        return RackLayout.slotAt(((SpiceRackBlock) state.getBlock()).large, local.x, local.y, local.z);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof SpiceRackBlockEntity rack)) return InteractionResult.TRY_WITH_EMPTY_HAND;
        int slot = slotAt(state, pos, hit.getLocation());
        ItemStack jar = rack.jar(slot);
        // A jar into an empty spot
        if (jar.isEmpty() && rack.fits(stack)) {
            if (!level.isClientSide()) {
                rack.setJar(slot, stack);
                stack.consume(1, player);
                level.playSound(null, pos, SoundEvents.DECORATED_POT_INSERT, SoundSource.BLOCKS, 0.5F, 1.6F);
            }
            return InteractionResult.SUCCESS;
        }
        // Working with a jar on it
        PantryContainer container = rack.container(slot);
        if (container != null && PantryClicks.use(container, player, stack, level, hit.getLocation(), true)) return InteractionResult.SUCCESS;
        // Another block: the rack takes its colour
        if (PantryStorageBlock.givesLook(stack)) {
            if (!level.isClientSide()) {
                BlockState look = ((BlockItem) stack.getItem()).getBlock().defaultBlockState();
                rack.setRackColor(look.getMapColor(level, pos).col);
                level.playSound(null, pos, look.getSoundType().getPlaceSound(), SoundSource.BLOCKS, 0.6F, 1.2F);
            }
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.TRY_WITH_EMPTY_HAND;
    }

    /** Sneak and right-click a jar empty-handed: takes it down. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!player.isShiftKeyDown() || !(level.getBlockEntity(pos) instanceof SpiceRackBlockEntity rack)) return InteractionResult.PASS;
        int slot = slotAt(state, pos, hit.getLocation());
        ItemStack jar = rack.jar(slot);
        if (jar.isEmpty()) return InteractionResult.PASS;
        if (!level.isClientSide()) {
            rack.setJar(slot, ItemStack.EMPTY);
            if (!player.getInventory().add(jar.copy())) Block.popResource(level, pos, jar.copy());
            level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.4F, 1.2F);
        }
        return InteractionResult.SUCCESS;
    }
}
