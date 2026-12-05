package com.mowmaster.projectcookbook.Brewing;

import com.mowmaster.projectcookbook.Cooking.CooktopInteractions;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A crushing tub: right-click with fruit to put it in (up to 16 of one kind, projectcookbook:crushing), then crush it:
 * right-click empty-handed, or jump on it (counts double). When it's crushed (8 crushes) the crushed fruit pops out,
 * ready for a fruit press. Sneak empty-handed to take the fruit back out.
 */
public class CrushingTubBlock extends BaseEntityBlock {
    private static final VoxelShape SHAPE = Block.box(1.0, 0.0, 1.0, 15.0, 8.0, 15.0);

    public CrushingTubBlock(Properties properties) {
        super(properties);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CrushingTubBlockEntity(pos, state);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof CrushingTubBlockEntity tub) || CrushingTubBlockEntity.crush(stack) == null) return InteractionResult.TRY_WITH_EMPTY_HAND;
        if (!tub.canAdd(stack)) return InteractionResult.FAIL;
        if (!level.isClientSide()) {
            stack.consume(tub.add(stack), player);
            level.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 0.8F, 0.8F);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof CrushingTubBlockEntity tub) || tub.fruit().isEmpty()) return InteractionResult.PASS;
        if (!level.isClientSide()) {
            if (player.isShiftKeyDown()) CooktopInteractions.give(player, tub.takeAll(), level, pos);
            else crush(level, pos, tub, 1);
        }
        return InteractionResult.SUCCESS;
    }

    /** Jumping on it crushes it too (counts double). */
    @Override
    public void fallOn(Level level, BlockState state, BlockPos pos, Entity entity, double fallDistance) {
        super.fallOn(level, state, pos, entity, fallDistance);
        if (fallDistance > 0.4 && !level.isClientSide() && level.getBlockEntity(pos) instanceof CrushingTubBlockEntity tub && !tub.fruit().isEmpty()) {
            crush(level, pos, tub, 2);
        }
    }

    private static void crush(Level level, BlockPos pos, CrushingTubBlockEntity tub, int amount) {
        ItemStack fruit = tub.fruit().copy();
        ItemStack crushed = tub.crush(amount);
        level.playSound(null, pos, SoundEvents.SLIME_BLOCK_STEP, SoundSource.BLOCKS, 0.8F, 1.0F + level.getRandom().nextFloat() * 0.3F);
        if (level instanceof ServerLevel server && !fruit.isEmpty()) {
            server.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, net.minecraft.world.item.ItemStackTemplate.fromNonEmptyStack(fruit, 1)), pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 6, 0.25, 0.1, 0.25, 0.05);
        }
        if (!crushed.isEmpty()) Block.popResource(level, pos.above(), crushed);
    }
}
