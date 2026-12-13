package com.mowmaster.projectcookbook.Cooking;

import com.mowmaster.projectcookbook.Quality.QualityHelper;
import com.mowmaster.projectcookbook.Registry.PCCooking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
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

import java.util.List;

/**
 * A cutting board. Right-click with something choppable (projectcookbook:chopping) to put it on the board (a stack of
 * it: as many as you hold), then with a kitchen knife to chop the top one; its pieces pop off when it's done, and the
 * next is cut. The knife is a quality tool, so chopping can raise quality. Left-click takes what's left back.
 * Right-click it with a cookbook to cut the stack for the cutting board recipe chosen in it (noodle dough: spaghetti,
 * tagliatelle or lasagna sheets, by the number of cuts), until the stack is gone (sneak-right-click: stop).
 */
public class CuttingBoardBlock extends BaseEntityBlock implements com.mowmaster.projectcookbook.Clicks.LeftClickTakes {
    private static final VoxelShape SHAPE = box(1, 0, 3, 15, 1.5, 13);

    public CuttingBoardBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CuttingBoardBlockEntity(pos, state);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty() || !(level.getBlockEntity(pos) instanceof CuttingBoardBlockEntity board)) return InteractionResult.TRY_WITH_EMPTY_HAND;

        // A cookbook: cut the stack for its chosen recipe (sneaking: stop)
        if (stack.getItem() instanceof com.mowmaster.projectcookbook.Cookbook.CookbookItem) {
            if (!level.isClientSide()) {
                if (player.isShiftKeyDown()) {
                    board.setGuide(null);
                    player.sendOverlayMessage(net.minecraft.network.chat.Component.translatable("stove." + com.mowmaster.projectcookbook.PCReferences.MODID + ".guide_cleared"));
                } else {
                    net.minecraft.resources.Identifier dish = com.mowmaster.projectcookbook.Cookbook.CookbookItem.chosenFor(player, stack,
                            com.mowmaster.projectcookbook.Cookbook.CookbookRecipe.Station.CUTTING_BOARD);
                    if (dish != null) board.setGuide(dish);
                }
            }
            return InteractionResult.SUCCESS;
        }

        // Chop
        if (stack.is(PCCooking.CHEF_KNIVES) && board.item() != null && board.cut() != null) {
            if (level instanceof ServerLevel serverLevel) {
                ItemStack item = board.item().create().copyWithCount(1);
                serverLevel.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, board.item()), pos.getX() + 0.5, pos.getY() + 0.15, pos.getZ() + 0.5, 5, 0.1, 0.02, 0.1, 0.05);
                serverLevel.playSound(null, pos, SoundEvents.WOOD_HIT, SoundSource.BLOCKS, 0.8F, 1.3F + level.getRandom().nextFloat() * 0.3F);
                CuttingBoardBlockEntity.Cut cut = board.cut();
                net.minecraft.resources.Identifier guide = board.guide();
                if (board.chop()) {
                    // A cheese wheel's quality follows its age (it may have sat in a chest)
                    com.mowmaster.projectcookbook.Dairy.CheeseWheelItem.refresh(item, com.mowmaster.projectcookbook.Brewing.Ageing.today(level));
                    // The knife counts as a quality tool for the pieces (QualityHelper.computeCraftedLevel)
                    int quality = QualityHelper.computeCraftedLevel(List.of(item, stack));
                    ItemStack pieces = cut.result().copy();
                    // A cheese wheel already cut where it stood gives only the wedges left
                    // (blue cheese wedges from a blue cheese)
                    if (item.getItem() instanceof com.mowmaster.projectcookbook.Dairy.CheeseWheelItem) {
                        pieces = new ItemStack(com.mowmaster.projectcookbook.Dairy.CheeseWheelItem.wedgeItem(item), com.mowmaster.projectcookbook.Dairy.CheeseWheelItem.wedgesLeft(item));
                    }
                    QualityHelper.withLevel(pieces, quality);
                    com.mowmaster.projectcookbook.Food.Prepared.mark(pieces);
                    board.cutOne();
                    Block.popResource(level, pos.above(), pieces);
                    stack.hurtAndBreak(1, player, hand);
                    // The last of the stack cut for a followed recipe: it's done
                    if (cut.followed() && guide != null && board.item() == null) com.mowmaster.projectcookbook.Cookbook.CookbookItem.completed(player, guide, pieces);
                }
            }
            return InteractionResult.SUCCESS;
        }

        // Put something on the board (or more of what's on it)
        if (CuttingBoardBlockEntity.choppable(stack)
                && (board.item() == null || ItemStack.isSameItemSameComponents(board.item().create(), stack))) {
            if (!level.isClientSide()) {
                int moved = board.add(stack);
                if (moved > 0) {
                    stack.consume(moved, player);
                    level.playSound(null, pos, SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 0.6F, 1.4F);
                }
            }
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.TRY_WITH_EMPTY_HAND;
    }

    // Left-click takes what's on the board back off
    @Override
    public boolean canTake(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        return level.getBlockEntity(pos) instanceof CuttingBoardBlockEntity board && board.item() != null;
    }

    @Override
    public void take(BlockState state, ServerLevel level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.getBlockEntity(pos) instanceof CuttingBoardBlockEntity board && board.item() != null) {
            CooktopInteractions.give(player, board.removeItem(), level, pos);
            level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.5F, 1.0F);
        }
    }
}
