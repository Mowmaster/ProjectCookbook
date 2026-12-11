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
 * right-click empty-handed, or jump on it (counts double). Each fruit takes 2 crushes, one at a time, and what it
 * crushes into stays in the tub: left-click to take it out (for a fruit press, or a
 * fermenting jar). Sneak and left-click to take everything out.
 */
public class CrushingTubBlock extends BaseEntityBlock implements com.mowmaster.projectcookbook.Clicks.LeftClickTakes {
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
        // Empty-handed: crush the fruit in it
        if (!(level.getBlockEntity(pos) instanceof CrushingTubBlockEntity tub) || tub.fruit().isEmpty()) return InteractionResult.PASS;
        if (!level.isClientSide()) crush(level, pos, tub, 1);
        return InteractionResult.SUCCESS;
    }

    // Left-click takes out what's crushed (sneaking: everything, uncrushed fruit too); with only fruit in it, the fruit
    @Override
    public boolean canTake(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        return level.getBlockEntity(pos) instanceof CrushingTubBlockEntity tub && !(tub.fruit().isEmpty() && tub.crushed().isEmpty());
    }

    @Override
    public void take(BlockState state, ServerLevel level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof CrushingTubBlockEntity tub)) return;
        if (player.isShiftKeyDown()) {
            CooktopInteractions.give(player, tub.takeAll(), level, pos);
            CooktopInteractions.give(player, tub.takeCrushed(), level, pos);
        } else if (!tub.crushed().isEmpty()) {
            CooktopInteractions.give(player, tub.takeCrushed(), level, pos);
        } else {
            CooktopInteractions.give(player, tub.takeAll(), level, pos);
        }
        level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.5F, 1.0F);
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
        if (!tub.crush(amount)) return;
        level.playSound(null, pos, SoundEvents.SLIME_BLOCK_STEP, SoundSource.BLOCKS, 0.8F, 1.0F + level.getRandom().nextFloat() * 0.3F);
        if (level instanceof ServerLevel server && !fruit.isEmpty()) {
            server.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, net.minecraft.world.item.ItemStackTemplate.fromNonEmptyStack(fruit, 1)), pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 6, 0.25, 0.1, 0.25, 0.05);
        }
    }
}
