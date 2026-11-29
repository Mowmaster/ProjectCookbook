package com.mowmaster.projectcookbook.Plating;

import com.mowmaster.projectcookbook.Food.FreshState;
import com.mowmaster.projectcookbook.Food.Freshness;
import com.mowmaster.projectcookbook.Registry.PCDataComponents;
import com.mowmaster.projectcookbook.Registry.PCDataMaps;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.UseRemainder;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A serving dish. Right-click with a dish (projectcookbook:dishes) to set it down, then with an empty plate to serve
 * a portion onto it. Sneak empty-handed to take back a dish nobody has started.
 */
public class ServingDishBlock extends BaseEntityBlock {
    private static final VoxelShape SHAPE = box(1, 0, 1, 15, 2.5, 15);

    public ServingDishBlock(Properties properties) {
        super(properties);
    }

    /** Steam or frost over a fresh dish. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextFloat() < 0.3F || !(level.getBlockEntity(pos) instanceof ServingDishBlockEntity dish) || dish.dish() == null) return;
        FreshState fresh = Freshness.get(dish.dish().create());
        if (fresh != null && fresh.isActive(level.getGameTime())) {
            Freshness.spawnParticles(level, fresh, pos.getX() + 0.5, pos.getY() + 0.25, pos.getZ() + 0.5, random);
        }
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ServingDishBlockEntity(pos, state);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty() || !(level.getBlockEntity(pos) instanceof ServingDishBlockEntity dish)) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }

        // Set a dish down
        if (dish.dish() == null && stack.typeHolder().getData(PCDataMaps.DISHES) != null) {
            if (!level.isClientSide()) {
                ItemStack served = stack.copyWithCount(1);
                Freshness.update(served, level);
                dish.setDish(served);
                UseRemainder remainder = stack.get(DataComponents.USE_REMAINDER);
                stack.consume(1, player);
                // Stews go in without their bowl
                if (remainder != null) PlateEating.give(player, remainder.convertInto().create(), level, pos);
                level.playSound(null, pos, SoundEvents.DECORATED_POT_INSERT, SoundSource.BLOCKS, 0.8F, 1.0F);
            }
            return InteractionResult.SUCCESS;
        }

        // Serve a portion onto an empty plate
        if (dish.dish() != null && PlateBlock.isPlateItem(stack) && !stack.has(PCDataComponents.PLATE_CONTENTS.get())) {
            if (!level.isClientSide()) {
                ItemStack plated = stack.copyWithCount(1);
                plated.set(PCDataComponents.PLATE_CONTENTS.get(), PlateContents.of(dish.takePortion(), true));
                stack.consume(1, player);
                PlateEating.give(player, plated, level, pos);
                level.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 0.7F, 1.0F);
            }
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.TRY_WITH_EMPTY_HAND;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player.isSecondaryUseActive() && level.getBlockEntity(pos) instanceof ServingDishBlockEntity dish && dish.isUntouched()) {
            if (!level.isClientSide()) {
                PlateEating.give(player, dish.removeDish(), level, pos);
            }
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }
}
