package com.mowmaster.projectcookbook.Plating;

import com.mowmaster.projectcookbook.Food.FreshState;
import com.mowmaster.projectcookbook.Food.Freshness;
import com.mowmaster.projectcookbook.Registry.PCDataComponents;
import com.mowmaster.projectcookbook.Registry.PCDataMaps;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A plate. Right-click with food to serve it, with a garnish to garnish it, empty-handed to take a bite,
 * and sneak empty-handed to pick the plate up (with its meal). An empty trencher can be eaten.
 */
public class PlateBlock extends BaseEntityBlock {
    private static final VoxelShape PLATE_SHAPE = box(2, 0, 2, 14, 1.5, 14);
    private static final VoxelShape TRENCHER_SHAPE = box(3, 0, 3, 13, 2, 13);

    private final PlateTier tier;

    public PlateBlock(PlateTier tier, Properties properties) {
        super(properties);
        this.tier = tier;
    }

    public PlateTier tier() {
        return tier;
    }

    /** Height of the plate's eating surface, in blocks, for the renderer. */
    public float surfaceHeight() {
        return tier.isEdible() ? 2.0F / 16.0F : 1.0F / 16.0F;
    }

    public static boolean isPlateItem(ItemStack stack) {
        return stack.getItem() instanceof BlockItem blockItem && blockItem.getBlock() instanceof PlateBlock;
    }

    /** Items that can be served on a plate: anything edible that isn't itself a plate. */
    public static boolean canServe(ItemStack stack) {
        return !stack.isEmpty() && stack.has(DataComponents.FOOD) && !isPlateItem(stack);
    }

    /** Steam or frost over a fresh meal. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextFloat() < 0.4F || !(level.getBlockEntity(pos) instanceof PlateBlockEntity plate) || plate.contents() == null) return;
        FreshState fresh = Freshness.get(plate.contents().foodStack());
        if (fresh != null && fresh.isActive(level.getGameTime())) {
            Freshness.spawnParticles(level, fresh, pos.getX() + 0.5, pos.getY() + surfaceHeight() + 0.1, pos.getZ() + 0.5, random);
        }
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return tier.isEdible() ? TRENCHER_SHAPE : PLATE_SHAPE;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PlateBlockEntity(pos, state);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty() || !(level.getBlockEntity(pos) instanceof PlateBlockEntity plate)) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        PlateContents contents = plate.contents();

        // Serve food on an empty plate
        if (contents == null && canServe(stack)) {
            if (!level.isClientSide()) {
                ItemStack serving = stack.copyWithCount(1);
                Freshness.update(serving, level); // fresh from the furnace: start the warm timer
                plate.setContents(PlateContents.of(serving, false));
                stack.consume(1, player);
                level.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 0.7F, 1.2F);
            }
            return InteractionResult.SUCCESS;
        }

        // Garnish a served meal
        if (contents != null && contents.garnish().isEmpty() && stack.typeHolder().getData(PCDataMaps.GARNISHES) != null) {
            if (!level.isClientSide()) {
                plate.setContents(contents.withGarnish(stack));
                stack.consume(1, player);
                level.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 0.5F, 1.5F);
            }
            return InteractionResult.SUCCESS;
        }

        // Anything else: act as if empty-handed (eat), like vanilla cake.
        return InteractionResult.TRY_WITH_EMPTY_HAND;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof PlateBlockEntity plate)) return InteractionResult.PASS;
        PlateContents contents = plate.contents();

        // Sneak: pick the plate up, meal and all
        if (player.isSecondaryUseActive()) {
            if (!level.isClientSide()) {
                ItemStack plateItem = new ItemStack(asItem());
                if (contents != null) plateItem.set(PCDataComponents.PLATE_CONTENTS.get(), contents);
                level.removeBlock(pos, false);
                PlateEating.give(player, plateItem, level, pos);
            }
            return InteractionResult.SUCCESS;
        }

        if (contents != null) {
            if (level instanceof ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer) {
                return PlateEating.takeBite(serverLevel, pos, serverPlayer, plate, contents) ? InteractionResult.SUCCESS : InteractionResult.PASS;
            }
            return player.canEat(PlateEating.nutritionOf(contents).canAlwaysEat()) ? InteractionResult.SUCCESS : InteractionResult.PASS;
        }

        if (tier.isEdible()) {
            if (level instanceof ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer) {
                return PlateEating.eatTrencher(serverLevel, pos, serverPlayer, new ItemStack(asItem())) ? InteractionResult.SUCCESS : InteractionResult.PASS;
            }
            return player.canEat(false) ? InteractionResult.SUCCESS : InteractionResult.PASS;
        }
        return InteractionResult.PASS;
    }
}
