package com.mowmaster.projectcookbook.Brewing;

import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Quality.QualityHelper;
import com.mowmaster.projectcookbook.Registry.PCBlockEntities;
import com.mowmaster.projectcookbook.Registry.PCBrewing;
import com.mowmaster.projectcookbook.Registry.PCDataComponents;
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
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * An alcohol still (AlcoholStillBlockEntity distils). Set it over heat, with a fermenting jar beside it under its spout
 * (the spout points to the left of its front: placed facing you, to your right). Right-click with: buckets or bottles
 * of a finished brew (or a once-distilled spirit) to fill it; or pomace and a water bucket for grappa. Sneak
 * empty-handed to empty it. A hydrometer reads it.
 */
public class AlcoholStillBlock extends BaseEntityBlock {
    private static final VoxelShape SHAPE = Block.box(2.0, 0.0, 2.0, 14.0, 16.0, 14.0);

    public AlcoholStillBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BlockStateProperties.HORIZONTAL_FACING);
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

    /** The side its spout points to (the model's spout is to the left of its front): the jar goes there. */
    public static Direction spout(BlockState state) {
        return state.hasProperty(BlockStateProperties.HORIZONTAL_FACING) ? state.getValue(BlockStateProperties.HORIZONTAL_FACING).getCounterClockWise() : Direction.WEST;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new AlcoholStillBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, PCBlockEntities.ALCOHOL_STILL.get(), AlcoholStillBlockEntity::tick);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    private static void say(Player player, String key) {
        player.sendOverlayMessage(Component.translatable("still." + PCReferences.MODID + "." + key));
    }

    private static void give(Player player, InteractionHand hand, ItemStack stack, ItemStack result) {
        if (player.getAbilities().instabuild) return;
        stack.shrink(1);
        if (stack.isEmpty()) player.setItemInHand(hand, result);
        else if (!player.getInventory().add(result)) Block.popResource(player.level(), player.blockPosition(), result);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof AlcoholStillBlockEntity still)) return InteractionResult.TRY_WITH_EMPTY_HAND;
        boolean server = !level.isClientSide();
        // A finished brew (or a once-distilled spirit)
        Drink drink = stack.get(PCDataComponents.DRINK.get());
        if (drink != null && (stack.is(PCBrewing.DRINK_BUCKET.get()) || DrinkContainers.isPourable(stack))) {
            boolean bucket = stack.is(PCBrewing.DRINK_BUCKET.get());
            int amount = bucket ? FermentingJarBlockEntity.BUCKET : DrinkContainers.amount(stack);
            if (!still.canAddWash(drink, amount)) {
                if (server) say(player, Spirits.canDistil(drink) ? "cant_add" : "too_strong");
                return InteractionResult.FAIL;
            }
            if (server) {
                still.addWash(drink, amount, Ageing.today(level));
                give(player, hand, stack, bucket ? new ItemStack(Items.BUCKET) : DrinkContainers.emptied(stack));
                level.playSound(null, pos, bucket ? SoundEvents.BUCKET_EMPTY : SoundEvents.BOTTLE_EMPTY, SoundSource.BLOCKS, 1.0F, 1.0F);
            }
            return InteractionResult.SUCCESS;
        }
        // Grappa: pomace and water
        if (stack.is(PCBrewing.POMACE.get())) {
            if (!still.canAddPomace()) return InteractionResult.FAIL;
            if (server) {
                still.addPomace(QualityHelper.getLevel(stack));
                stack.consume(1, player);
                level.playSound(null, pos, SoundEvents.HONEY_BLOCK_SLIDE, SoundSource.BLOCKS, 0.6F, 1.0F);
            }
            return InteractionResult.SUCCESS;
        }
        if (stack.is(Items.WATER_BUCKET)) {
            if (!still.canAddWater()) return InteractionResult.FAIL;
            if (server) {
                still.addWater();
                give(player, hand, stack, new ItemStack(Items.BUCKET));
                level.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 1.0F, 1.0F);
            }
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.TRY_WITH_EMPTY_HAND;
    }

    /** Sneak empty-handed: empties it (what's in it is lost). */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!player.isShiftKeyDown() || !(level.getBlockEntity(pos) instanceof AlcoholStillBlockEntity still) || still.isEmpty()) return InteractionResult.PASS;
        if (!level.isClientSide()) {
            still.empty();
            say(player, "emptied");
            level.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 1.0F, 0.8F);
        }
        return InteractionResult.SUCCESS;
    }

    /** Steam from its head and drips from its spout while it runs. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!(level.getBlockEntity(pos) instanceof AlcoholStillBlockEntity still) || !still.isRunning()) return;
        if (random.nextInt(3) == 0) {
            level.addParticle(ParticleTypes.CLOUD, pos.getX() + 0.5, pos.getY() + 1.05, pos.getZ() + 0.5, 0, 0.02, 0);
        }
        if (random.nextInt(4) == 0) {
            Direction spout = spout(state);
            // The model's spout ends 15.6 pixels out from its centre, 10.75 pixels up
            double out = 15.6 / 16.0;
            level.addParticle(ParticleTypes.DRIPPING_WATER, pos.getX() + 0.5 + spout.getStepX() * out, pos.getY() + 10.5 / 16.0,
                    pos.getZ() + 0.5 + spout.getStepZ() * out, 0, 0, 0);
        }
    }
}
