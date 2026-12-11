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
 * A serving dish. Right-click with a dish (projectcookbook:dishes) to set it down, then with a plate to serve
 * a portion onto it. Sneak and left-click to pick the serving dish up with its dish, to set it down elsewhere.
 */
public class ServingDishBlock extends BaseEntityBlock implements com.mowmaster.projectcookbook.Clicks.LeftClickTakes {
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

        // Serve a portion onto a plate (a clean one, or one still being filled)
        if (dish.dish() != null && PlateItem.isPlate(stack) && !PlateItem.isDirty(stack)
                && PlateContents.canAdd(stack.get(PCDataComponents.PLATE_CONTENTS.get()))) {
            if (!level.isClientSide()) {
                ItemStack plate = stack.getCount() > 1 ? stack.split(1) : stack;
                plate.set(PCDataComponents.PLATE_CONTENTS.get(), PlateContents.add(plate.get(PCDataComponents.PLATE_CONTENTS.get()), dish.takePortion(), true));
                if (plate != stack) PlateEating.give(player, plate, level, pos);
                level.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 0.7F, 1.0F);
            }
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.TRY_WITH_EMPTY_HAND;
    }

    // Sneak and left-click: pick the serving dish up, dish and all
    @Override
    public boolean canTake(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        return player.isSecondaryUseActive() && level.getBlockEntity(pos) instanceof ServingDishBlockEntity;
    }

    @Override
    public void take(BlockState state, net.minecraft.server.level.ServerLevel level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof ServingDishBlockEntity dish)) return;
        ItemStack item = new ItemStack(asItem());
        ServingDishContents contents = dish.toContents();
        if (contents != null) item.set(PCDataComponents.SERVING_DISH_CONTENTS.get(), contents);
        level.removeBlock(pos, false);
        PlateEating.give(player, item, level, pos);
    }
}
