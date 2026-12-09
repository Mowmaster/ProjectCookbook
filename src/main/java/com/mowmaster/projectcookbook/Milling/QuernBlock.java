package com.mowmaster.projectcookbook.Milling;

import com.mowmaster.mowlib.slots.ModelSlotInteractions;
import com.mowmaster.projectcookbook.Registry.PCBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * The quern (QuernBlockEntity): grinds grain into flour, and dried herbs and spices into ground ones (MillingRecipe).
 *   right-click the hole on top with something it grinds    puts it in (a stack of one kind)
 *   left-click the hole                                     takes it back (1, or a stack sneaking)
 *   left-click the base                                     takes out what it has ground (1, or a stack sneaking)
 *   right-click empty-handed, or a redstone pulse            turns the top once, grinding one
 * Hoppers and pipes put in from the top (and the sides) and take out from the bottom. What it grinds goes first into a
 * canister, bag or jar right under it.
 * The block model is the base (block/quern_base); the top and its handle (the top=true model, block/quern_top) turn
 * in Client/QuernRenderer.
 */
public class QuernBlock extends Block implements EntityBlock {
    /** Whether it's powered, so only a new pulse turns it (not every neighbour update while it stays on). */
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
    /** Never placed: the turning top's model, for the renderer. */
    public static final BooleanProperty TOP = BooleanProperty.create("top");
    private static final VoxelShape SHAPE = Shapes.or(Block.box(0, 0, 0, 16, 16, 16), Block.box(2, 16, 2, 3, 18, 3));

    public QuernBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(POWERED, false).setValue(TOP, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(POWERED, TOP);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new QuernBlockEntity(pos, state);
    }

    // Ticks on both sides: the server turns and grinds, the client counts for the animation
    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (type != PCBlockEntities.QUERN.get()) return null;
        BlockEntityTicker<QuernBlockEntity> ticker = level.isClientSide() ? QuernBlockEntity::clientTick : QuernBlockEntity::serverTick;
        return (BlockEntityTicker<T>) ticker;
    }

    // Things it grinds go into the hole; anything else falls through to useWithoutItem
    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return ModelSlotInteractions.rightClick(stack, level, pos, player, hit);
    }

    // Turns the top once
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof QuernBlockEntity quern) || quern.getInput().isEmpty()) return InteractionResult.PASS;
        if (!level.isClientSide() && !quern.startTurn(level) && !quern.isTurning()) quern.full(player);
        return InteractionResult.SUCCESS;
    }

    // A redstone pulse turns it once: only when the power comes on
    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, @Nullable Orientation orientation, boolean movedByPiston) {
        if (level.isClientSide()) return;
        boolean powered = level.hasNeighborSignal(pos);
        if (powered == state.getValue(POWERED)) return;
        level.setBlock(pos, state.setValue(POWERED, powered), Block.UPDATE_CLIENTS);
        if (powered && level.getBlockEntity(pos) instanceof QuernBlockEntity quern) quern.startTurn(level);
    }
}
