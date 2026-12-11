package com.mowmaster.projectcookbook.Cooking;

import com.mowmaster.mowlib.tint.IColorableBlock;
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
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/**
 * A stove of some tier (StoveTier; the subclasses add the tier's controls). Right-click with fuel to stoke it, then use
 * the burner on top as any cooktop (CooktopInteractions). The front faces whoever placed it.
 */
public abstract class StoveBlock extends BaseEntityBlock implements com.mowmaster.projectcookbook.Clicks.LeftClickTakes {
    /** How full the firebox looks, in quarters (poor and common stoves). */
    public static final IntegerProperty FUEL = IntegerProperty.create("fuel", 0, 4);

    private final StoveTier tier;

    protected StoveBlock(StoveTier tier, Properties properties) {
        super(properties);
        this.tier = tier;
        registerDefaultState(stateDefinition.any().setValue(BlockStateProperties.LIT, false).setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
    }

    public StoveTier tier() {
        return tier;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BlockStateProperties.LIT, BlockStateProperties.HORIZONTAL_FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new StoveBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, PCBlockEntities.STOVE.get(), StoveBlockEntity::tick);
    }

    protected static boolean isFront(BlockState state, BlockHitResult hit) {
        return hit.getDirection() == state.getValue(BlockStateProperties.HORIZONTAL_FACING);
    }

    /** Whether fuel can go in right now (a common stove's firebox door has to be open). */
    protected boolean canStoke(BlockState state, StoveBlockEntity stove, Player player, Level level) {
        return true;
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty() || !(level.getBlockEntity(pos) instanceof StoveBlockEntity stove)) return InteractionResult.TRY_WITH_EMPTY_HAND;

        // Dyes (and MowLib's colour picker) on stoves that can be dyed
        if (this instanceof IColorableBlock colorable) {
            InteractionResult dyed = colorable.tryDyeBlock(stack, state, level, pos, player, hit);
            if (dyed != InteractionResult.TRY_WITH_EMPTY_HAND) return dyed;
        }

        // Fuel: only what this stove burns
        if (StoveTier.isAnyFuel(stack)) {
            if (!tier.acceptsFuel(stack)) {
                if (!level.isClientSide()) CooktopInteractions.message(player, "wrong_fuel_" + tier.getName());
                return InteractionResult.FAIL;
            }
            if (!canStoke(state, stove, player, level)) return InteractionResult.FAIL;
            if (!stove.canAddFuel(stack)) {
                if (!level.isClientSide()) CooktopInteractions.message(player, "firebox_full");
                return InteractionResult.FAIL;
            }
            if (!level.isClientSide()) {
                ItemStack left = stove.addFuel(stack);
                stack.consume(1, player);
                CooktopInteractions.give(player, left, level, pos);
            }
            return InteractionResult.SUCCESS;
        }
        return CooktopInteractions.useItem(stove, stack, level, pos, player);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof StoveBlockEntity stove)) return InteractionResult.PASS;
        return CooktopInteractions.useEmpty(stove, level, pos, player);
    }

    // Left-click takes food off the burner, or (sneaking) the pan or pot itself
    @Override
    public boolean canTake(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        return level.getBlockEntity(pos) instanceof StoveBlockEntity stove && CooktopInteractions.canTake(stove, player);
    }

    @Override
    public void take(BlockState state, net.minecraft.server.level.ServerLevel level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.getBlockEntity(pos) instanceof StoveBlockEntity stove) CooktopInteractions.take(stove, level, pos, player);
    }

    /** Flames when lit, and the food on the burner steaming or smoking. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(BlockStateProperties.LIT)) return;
        double x = pos.getX() + 0.5, z = pos.getZ() + 0.5;
        if (random.nextFloat() < 0.3F) {
            level.addParticle(ParticleTypes.SMALL_FLAME, x + (random.nextDouble() - 0.5) * 0.5, pos.getY() + 0.95, z + (random.nextDouble() - 0.5) * 0.5, 0, 0, 0);
        }
        if (level.getBlockEntity(pos) instanceof StoveBlockEntity stove && stove.cooktopUsable()) {
            CooktopInteractions.animate(stove.cooktop(), level, pos, random);
        }
    }
}
