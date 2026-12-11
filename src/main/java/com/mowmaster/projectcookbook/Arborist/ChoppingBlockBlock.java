package com.mowmaster.projectcookbook.Arborist;

import com.mowmaster.projectcookbook.Cooking.CooktopInteractions;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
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
 * A wood chopping block: right-click with logs to stack them on it (up to a stack, one kind at a time); left-click with
 * a Cookbook axe to split one log into 8 staves of its wood (WoodworkingEvents). Left-click takes the logs back (one; sneak: all).
 */
public class ChoppingBlockBlock extends BaseEntityBlock implements com.mowmaster.projectcookbook.Clicks.LeftClickTakes {
    private static final VoxelShape SHAPE = Block.box(1.0, 0.0, 1.0, 15.0, 10.0, 15.0);

    public ChoppingBlockBlock(Properties properties) {
        super(properties);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ChoppingBlockBlockEntity(pos, state);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!stack.is(ItemTags.LOGS) || !(level.getBlockEntity(pos) instanceof ChoppingBlockBlockEntity block)) return InteractionResult.TRY_WITH_EMPTY_HAND;
        if (!block.canAdd(stack)) return InteractionResult.FAIL;
        if (!level.isClientSide()) {
            int added = block.add(stack);
            stack.consume(added, player);
            level.playSound(null, pos, SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 0.8F, 1.0F);
        }
        return InteractionResult.SUCCESS;
    }

    // Left-click takes the logs back off (one, or all sneaking); with an axe it splits them instead (WoodworkingEvents)
    @Override
    public boolean canTake(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        return level.getBlockEntity(pos) instanceof ChoppingBlockBlockEntity block && !block.logs().isEmpty();
    }

    @Override
    public void take(BlockState state, net.minecraft.server.level.ServerLevel level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof ChoppingBlockBlockEntity block) || block.logs().isEmpty()) return;
        CooktopInteractions.give(player, player.isShiftKeyDown() ? block.takeAll() : block.takeOne(), level, pos);
    }
}
