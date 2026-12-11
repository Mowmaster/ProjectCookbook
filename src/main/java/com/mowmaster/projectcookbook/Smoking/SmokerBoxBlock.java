package com.mowmaster.projectcookbook.Smoking;

import com.mowmaster.projectcookbook.PCReferences;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A smoker box (SmokerBoxBlockEntity): sits on a smoker firebox's grate. Right-click with wood chips to put one in
 * (sneak: as many as fit), left-click to take the last one back out. While the fire burns it smoulders them,
 * flavouring the smokehouse's smoke; without one the firebox gives plain smoke.
 */
public class SmokerBoxBlock extends BaseEntityBlock implements com.mowmaster.projectcookbook.Clicks.LeftClickTakes {
    private static final VoxelShape SHAPE = Block.box(3.0, 0.0, 3.0, 13.0, 5.0, 13.0);

    public SmokerBoxBlock(Properties properties) {
        super(properties);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SmokerBoxBlockEntity(pos, state);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    /** Only on a smoker firebox. */
    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return level.getBlockState(pos.below()).getBlock() instanceof SmokerFireboxBlock;
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction direction, BlockPos neighborPos,
                                     BlockState neighborState, RandomSource random) {
        return direction == Direction.DOWN && !canSurvive(state, level, pos) ? Blocks.AIR.defaultBlockState()
                : super.updateShape(state, level, ticks, pos, direction, neighborPos, neighborState, random);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof SmokerBoxBlockEntity box)) return InteractionResult.TRY_WITH_EMPTY_HAND;
        if (stack.is(com.mowmaster.projectcookbook.Registry.PCArborist.WOOD_CHIPS.get())) {
            if (!SmokerBoxBlockEntity.isChips(stack)) {
                if (!level.isClientSide()) player.sendOverlayMessage(Component.translatable("smoker_box." + PCReferences.MODID + ".no_smoke"));
                return InteractionResult.FAIL;
            }
            if (!box.canAdd()) {
                if (!level.isClientSide()) player.sendOverlayMessage(Component.translatable("smoker_box." + PCReferences.MODID + ".full"));
                return InteractionResult.FAIL;
            }
            if (!level.isClientSide()) {
                int added = box.add(stack, player.isShiftKeyDown());
                stack.consume(added, player);
                level.playSound(null, pos, SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 0.5F, 1.4F);
            }
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.TRY_WITH_EMPTY_HAND;
    }

    // Left-click takes the last chips back out
    @Override
    public boolean canTake(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        return level.getBlockEntity(pos) instanceof SmokerBoxBlockEntity box && box.chipCount() > 0;
    }

    @Override
    public void take(BlockState state, net.minecraft.server.level.ServerLevel level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof SmokerBoxBlockEntity box) || box.chipCount() == 0) return;
        ItemStack chips = box.takeLast();
        if (!player.getInventory().add(chips)) Block.popResource(level, pos, chips);
    }

    /** Smoke curling up while the firebox below burns: thick with chips smouldering, thin without. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        BlockState below = level.getBlockState(pos.below());
        if (!below.hasProperty(BlockStateProperties.LIT) || !below.getValue(BlockStateProperties.LIT)) return;
        boolean chips = level.getBlockEntity(pos) instanceof SmokerBoxBlockEntity box && box.chipCount() > 0;
        if (random.nextFloat() < (chips ? 0.6F : 0.15F)) {
            level.addParticle(chips ? ParticleTypes.CAMPFIRE_COSY_SMOKE : ParticleTypes.SMOKE, pos.getX() + 0.35 + random.nextDouble() * 0.3, pos.getY() + 0.3,
                    pos.getZ() + 0.35 + random.nextDouble() * 0.3, 0.0, chips ? 0.03 : 0.02, 0.0);
        }
    }
}
