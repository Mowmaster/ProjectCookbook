package com.mowmaster.projectcookbook.Arborist;

import com.mowmaster.mowlib.tint.IColorableBlock;
import com.mowmaster.projectcookbook.Brewing.Ageing;
import com.mowmaster.projectcookbook.Brewing.Drink;
import com.mowmaster.projectcookbook.Brewing.DrinkBucketItem;
import com.mowmaster.projectcookbook.Brewing.DrinkItem;
import com.mowmaster.projectcookbook.Registry.PCBlockEntities;
import com.mowmaster.projectcookbook.Registry.PCBrewing;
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
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * A wooden cask (two barrel lids and six staves), tinted its wood's colour (MowLib tinting: tintindex 0; the iron
 * bands aren't tinted). It ages up to 8 buckets of one drink (CaskBlockEntity, Ageing): pour in bottles or buckets of
 * a finished drink, draw it out with glass bottles or an empty bucket; pipes can fill and drain it. Its wood's cask
 * notes (WoodTypes) come out in the drink as it ages.
 */
public class CaskBlock extends BaseEntityBlock implements IColorableBlock {
    /** What a cask holds, in mB (8 buckets). */
    public static final int CAPACITY = 8000;
    private static final int BOTTLE = 250;
    private static final int BUCKET = 1000;
    private static final VoxelShape SHAPE = Block.box(1.5, 0.0, 1.5, 14.5, 16.0, 14.5);

    public CaskBlock(Properties properties) {
        super(properties);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CaskBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, PCBlockEntities.CASK.get(), CaskBlockEntity::tick);
    }

    /** Its own block entity (the wood and drink) instead of MowLib's plain tint one. */
    @Override
    public boolean usesTintBlockEntity() {
        return false;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    private static void give(Player player, InteractionHand hand, ItemStack stack, ItemStack result) {
        if (player.getAbilities().instabuild) return;
        stack.shrink(1);
        if (stack.isEmpty()) player.setItemInHand(hand, result);
        else if (!player.getInventory().add(result)) Block.popResource(player.level(), player.blockPosition(), result);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof CaskBlockEntity cask)) return InteractionResult.TRY_WITH_EMPTY_HAND;
        boolean server = !level.isClientSide();
        // Pour a drink in
        Drink poured = com.mowmaster.projectcookbook.Brewing.DrinkContainers.isPourable(stack) ? stack.get(com.mowmaster.projectcookbook.Registry.PCDataComponents.DRINK.get()) : stack.is(PCBrewing.DRINK_BUCKET.get()) ? DrinkBucketItem.drink(stack) : null;
        if (poured != null) {
            boolean bucket = stack.is(PCBrewing.DRINK_BUCKET.get());
            int amount = bucket ? BUCKET : com.mowmaster.projectcookbook.Brewing.DrinkContainers.amount(stack);
            if (!cask.canAdd(poured, amount)) return InteractionResult.FAIL;
            if (server) {
                cask.add(poured, amount);
                give(player, hand, stack, bucket ? new ItemStack(Items.BUCKET) : com.mowmaster.projectcookbook.Brewing.DrinkContainers.emptied(stack));
                level.playSound(null, pos, bucket ? SoundEvents.BUCKET_EMPTY : SoundEvents.BOTTLE_EMPTY, SoundSource.BLOCKS, 1.0F, 0.9F);
            }
            return InteractionResult.SUCCESS;
        }
        // Draw it out
        if (com.mowmaster.projectcookbook.Brewing.DrinkContainers.isEmpty(stack) || stack.is(Items.BUCKET)) {
            boolean bucket = stack.is(Items.BUCKET);
            // A bottle or glass takes what's left if it won't fill it
            int amount = bucket ? BUCKET : Math.min(com.mowmaster.projectcookbook.Brewing.DrinkContainers.capacity(stack), cask.volume());
            if (amount <= 0 || cask.volume() < amount) return InteractionResult.TRY_WITH_EMPTY_HAND;
            if (server) {
                Drink drawn = cask.draw(amount);
                if (drawn == null) return InteractionResult.FAIL;
                give(player, hand, stack, bucket ? DrinkBucketItem.of(drawn) : com.mowmaster.projectcookbook.Brewing.DrinkContainers.fill(stack, drawn, amount, Ageing.today(level)));
                level.playSound(null, pos, bucket ? SoundEvents.BUCKET_FILL : SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 1.0F, 0.9F);
            }
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.TRY_WITH_EMPTY_HAND;
    }
}
