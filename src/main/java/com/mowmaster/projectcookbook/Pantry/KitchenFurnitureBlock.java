package com.mowmaster.projectcookbook.Pantry;

import com.mowmaster.projectcookbook.PCReferences;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Kitchen furniture with a door (KitchenFurnitureBlockEntity): a cabinet (4 spaces on two shelves) or a counter
 * (2 spaces, with a stone top). Right-click to open the door; while it's open, right-click with something to put it in
 * and left-click to take the last thing out; right-click empty-handed to close it. Its front faces the placer.
 */
public class KitchenFurnitureBlock extends BaseEntityBlock {
    public enum Style {
        CABINET(4), COUNTER(2);

        private final int spaces;

        Style(int spaces) {
            this.spaces = spaces;
        }

        public int spaces() {
            return spaces;
        }
    }

    private final Style style;

    public KitchenFurnitureBlock(Style style, Properties properties) {
        super(properties);
        this.style = style;
        registerDefaultState(stateDefinition.any().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH).setValue(BlockStateProperties.OPEN, false));
    }

    public Style style() {
        return style;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BlockStateProperties.HORIZONTAL_FACING, BlockStateProperties.OPEN);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(BlockStateProperties.HORIZONTAL_FACING, rotation.rotate(state.getValue(BlockStateProperties.HORIZONTAL_FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(BlockStateProperties.HORIZONTAL_FACING)));
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new KitchenFurnitureBlockEntity(pos, state);
    }

    private static void setOpen(Level level, BlockPos pos, BlockState state, boolean open) {
        level.setBlock(pos, state.setValue(BlockStateProperties.OPEN, open), Block.UPDATE_ALL);
        level.playSound(null, pos, open ? SoundEvents.WOODEN_TRAPDOOR_OPEN : SoundEvents.WOODEN_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 0.7F, 1.1F);
    }

    /** Closed: opens it. Open: puts the held thing in (or, if it doesn't go in, closes it). */
    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof KitchenFurnitureBlockEntity furniture)) return InteractionResult.TRY_WITH_EMPTY_HAND;
        if (!state.getValue(BlockStateProperties.OPEN)) {
            if (!level.isClientSide()) setOpen(level, pos, state, true);
            return InteractionResult.SUCCESS;
        }
        if (!KitchenFurnitureBlockEntity.fits(stack)) return InteractionResult.TRY_WITH_EMPTY_HAND;
        if (!level.isClientSide()) {
            if (furniture.insert(stack)) {
                stack.consume(1, player);
                level.playSound(null, pos, SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 0.5F, 1.3F);
            } else {
                player.sendOverlayMessage(Component.translatable("kitchen_furniture." + PCReferences.MODID + ".full"));
            }
        }
        return InteractionResult.SUCCESS;
    }

    /** Empty-handed: opens or closes the door. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide()) setOpen(level, pos, state, !state.getValue(BlockStateProperties.OPEN));
        return InteractionResult.SUCCESS;
    }
}
