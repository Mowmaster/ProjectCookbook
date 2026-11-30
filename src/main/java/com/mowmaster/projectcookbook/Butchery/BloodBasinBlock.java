package com.mowmaster.projectcookbook.Butchery;

import com.mowmaster.projectcookbook.Registry.PCButchery;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A basin set under a hanging carcass: it fills with blood while the carcass bleeds (up to 3 levels).
 * An empty bucket takes a full basin as a blood bucket; a glass bottle takes one level as a blood bottle.
 * Blood is a cooking pot liquid (projectcookbook:blood).
 */
public class BloodBasinBlock extends Block {
    public static final int MAX = 3;
    public static final IntegerProperty LEVEL = IntegerProperty.create("level", 0, MAX);
    private static final VoxelShape SHAPE = box(2, 0, 2, 14, 6, 14);

    public BloodBasinBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(LEVEL, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LEVEL);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    /** Adds a level of blood; false if it's full. */
    public static boolean fill(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof BloodBasinBlock) || state.getValue(LEVEL) >= MAX) return false;
        level.setBlockAndUpdate(pos, state.setValue(LEVEL, state.getValue(LEVEL) + 1));
        level.playSound(null, pos, SoundEvents.POINTED_DRIPSTONE_DRIP_WATER_INTO_CAULDRON, SoundSource.BLOCKS, 0.8F, 0.7F);
        return true;
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        int blood = state.getValue(LEVEL);
        ItemStack filled;
        int used;
        if (stack.is(Items.BUCKET) && blood >= MAX) {
            filled = new ItemStack(PCButchery.BLOOD_BUCKET.get());
            used = MAX;
        } else if (stack.is(Items.GLASS_BOTTLE) && blood >= 1) {
            filled = new ItemStack(PCButchery.BLOOD_BOTTLE.get());
            used = 1;
        } else {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        if (!level.isClientSide()) {
            level.setBlockAndUpdate(pos, state.setValue(LEVEL, blood - used));
            stack.consume(1, player);
            if (!player.getInventory().add(filled)) Block.popResource(level, pos.above(), filled);
            level.playSound(null, pos, used == MAX ? SoundEvents.BUCKET_FILL : SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 0.8F, 0.8F);
        }
        return InteractionResult.SUCCESS;
    }
}
