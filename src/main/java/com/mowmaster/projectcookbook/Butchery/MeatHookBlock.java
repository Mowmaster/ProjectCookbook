package com.mowmaster.projectcookbook.Butchery;

import com.mowmaster.projectcookbook.Registry.PCBlockEntities;
import com.mowmaster.projectcookbook.Registry.PCButchery;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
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
 * A meat hook, hung from the underside of a block. Right-click with a carcass to hang it; it bleeds for a while
 * (dripping). Then right-click with a butcher's knife: a few strokes skin it (hide, feathers), a few more butcher it
 * (the cuts). Sneak empty-handed to take an untouched carcass back down.
 */
public class MeatHookBlock extends BaseEntityBlock {
    private static final VoxelShape SHAPE = box(6, 9, 6, 10, 16, 10);
    private static final int BLOOD = 0x7A0A0A;

    public MeatHookBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BlockStateProperties.HORIZONTAL_FACING);
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, context.getHorizontalDirection().getOpposite());
        return canSurvive(state, context.getLevel(), context.getClickedPos()) ? state : null;
    }

    /** Hangs from a solid block above. */
    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return Block.canSupportCenter(level, pos.above(), Direction.DOWN);
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction direction, BlockPos neighborPos, BlockState neighborState, RandomSource random) {
        return direction == Direction.UP && !canSurvive(state, level, pos) ? Blocks.AIR.defaultBlockState() : state;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MeatHookBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, PCBlockEntities.MEAT_HOOK.get(), MeatHookBlockEntity::tick);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty() || !(level.getBlockEntity(pos) instanceof MeatHookBlockEntity hook)) return InteractionResult.TRY_WITH_EMPTY_HAND;

        // Hang a carcass
        if (stack.is(PCButchery.CARCASS.get()) && hook.carcass() == null) {
            if (MeatHookBlockEntity.data(stack) == null) return InteractionResult.FAIL;
            if (!level.isClientSide()) {
                hook.hang(stack);
                stack.consume(1, player);
                level.playSound(null, pos, SoundEvents.CHAIN_PLACE, SoundSource.BLOCKS, 0.8F, 0.8F);
            }
            return InteractionResult.SUCCESS;
        }

        // Skin or butcher it
        if (stack.is(PCButchery.BUTCHER_KNIFE.get()) && hook.carcass() != null) {
            if (level instanceof ServerLevel serverLevel) {
                boolean wasSkinned = hook.isSkinned();
                ItemStack carcass = hook.carcass().create();
                for (ItemStack drop : hook.stroke(stack)) Block.popResource(level, pos.below(), drop);
                serverLevel.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, hook.carcass() != null ? hook.carcass() : net.minecraft.world.item.ItemStackTemplate.fromNonEmptyStack(carcass, 1)),
                        pos.getX() + 0.5, pos.getY() - 0.3, pos.getZ() + 0.5, 6, 0.15, 0.3, 0.15, 0.05);
                serverLevel.playSound(null, pos, wasSkinned ? SoundEvents.PLAYER_ATTACK_STRONG : SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.6F, 1.1F);
                stack.hurtAndBreak(1, player, hand);
            }
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.TRY_WITH_EMPTY_HAND;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!player.isSecondaryUseActive() || !(level.getBlockEntity(pos) instanceof MeatHookBlockEntity hook) || hook.carcass() == null) return InteractionResult.PASS;
        if (hook.isSkinned() || hook.strokes() > 0) return InteractionResult.FAIL;
        if (!level.isClientSide()) {
            ItemStack carcass = hook.takeDown();
            if (!player.getInventory().add(carcass)) Block.popResource(level, pos.below(), carcass);
        }
        return InteractionResult.SUCCESS;
    }

    /** Blood drips from a carcass that's still bleeding. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextFloat() < 0.5F && level.getBlockEntity(pos) instanceof MeatHookBlockEntity hook && hook.isBleeding()) {
            level.addParticle(new DustParticleOptions(BLOOD, 0.8F), pos.getX() + 0.4 + random.nextDouble() * 0.2, pos.getY() - 0.7, pos.getZ() + 0.4 + random.nextDouble() * 0.2, 0, -0.1, 0);
        }
    }
}
