package com.mowmaster.projectcookbook.Plating;

import com.mowmaster.projectcookbook.Food.FreshState;
import com.mowmaster.projectcookbook.Food.Freshness;
import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Registry.PCDataComponents;
import com.mowmaster.projectcookbook.Registry.PCDataMaps;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A plate. Right-click with food to add it to the meal (up to 4 foods), with a garnish to garnish it,
 * empty-handed to take a bite (instant) or with silverware in either hand (eating animation), and sneak empty-handed
 * to pick the plate up with its meal. A finished meal leaves the plate messy until it's washed in a water cauldron;
 * a trencher is eaten instead.
 */
public class PlateBlock extends BaseEntityBlock {
    public static final BooleanProperty DIRTY = BooleanProperty.create("dirty");

    private static final VoxelShape PLATE_SHAPE = box(2, 0, 2, 14, 1.5, 14);
    private static final VoxelShape TRENCHER_SHAPE = box(3, 0, 3, 13, 2, 13);

    private final PlateTier tier;

    public PlateBlock(PlateTier tier, Properties properties) {
        super(properties);
        this.tier = tier;
        registerDefaultState(stateDefinition.any().setValue(DIRTY, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(DIRTY);
    }

    public PlateTier tier() {
        return tier;
    }

    /** Height of the plate's eating surface, in blocks, for the renderer. */
    public float surfaceHeight() {
        return tier.isEdible() ? 2.0F / 16.0F : 1.0F / 16.0F;
    }

    // ---- Plate items ----

    public static boolean isPlateItem(ItemStack stack) {
        return stack.getItem() instanceof PlateItem;
    }

    public static boolean isDirty(ItemStack stack) {
        BlockItemStateProperties state = stack.get(DataComponents.BLOCK_STATE);
        return state != null && Boolean.TRUE.equals(state.get(DIRTY));
    }

    public static void setDirty(ItemStack stack, boolean dirty) {
        if (dirty) {
            stack.set(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY.with(DIRTY, true));
        } else {
            // No component at all, so a washed plate stacks with new ones
            stack.remove(DataComponents.BLOCK_STATE);
        }
    }

    /** Items that can be served on a plate: anything edible that isn't itself a plate. */
    public static boolean canServe(ItemStack stack) {
        return !stack.isEmpty() && stack.has(DataComponents.FOOD) && !isPlateItem(stack);
    }

    // ---- Block ----

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return tier.isEdible() ? TRENCHER_SHAPE : PLATE_SHAPE;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PlateBlockEntity(pos, state);
    }

    /** Steam or frost over a fresh meal. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextFloat() < 0.4F || !(level.getBlockEntity(pos) instanceof PlateBlockEntity plate) || plate.contents() == null) return;
        Serving current = plate.contents().current();
        if (current == null) return;
        FreshState fresh = Freshness.get(current.foodStack());
        if (fresh != null && fresh.isActive(level.getGameTime())) {
            Freshness.spawnParticles(level, fresh, pos.getX() + 0.5, pos.getY() + surfaceHeight() + 0.1, pos.getZ() + 0.5, random);
        }
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        // Silverware handles itself (SilverwareItem.useOn)
        if (stack.isEmpty() || stack.getItem() instanceof SilverwareItem || !(level.getBlockEntity(pos) instanceof PlateBlockEntity plate)) {
            return stack.getItem() instanceof SilverwareItem ? InteractionResult.PASS : InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        PlateContents contents = plate.contents();
        boolean dirty = state.getValue(DIRTY);

        // Add food to the meal
        if (canServe(stack) && !dirty && PlateContents.canAdd(contents)) {
            if (!level.isClientSide()) {
                ItemStack serving = stack.copyWithCount(1);
                Freshness.update(serving, level); // fresh from the furnace: start the warm timer
                plate.setContents(PlateContents.add(contents, serving, false));
                stack.consume(1, player);
                level.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 0.7F, 1.2F);
            }
            return InteractionResult.SUCCESS;
        }
        if (canServe(stack) && dirty) {
            if (level.isClientSide()) player.sendOverlayMessage(Component.translatable("plate." + PCReferences.MODID + ".dirty"));
            return InteractionResult.FAIL;
        }

        // Garnish the meal
        if (contents != null && contents.garnish().isEmpty() && stack.typeHolder().getData(PCDataMaps.GARNISHES) != null) {
            if (!level.isClientSide()) {
                plate.setContents(contents.withGarnish(stack));
                stack.consume(1, player);
                level.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 0.5F, 1.5F);
            }
            return InteractionResult.SUCCESS;
        }

        // Anything else: act as if empty-handed, like vanilla cake.
        return InteractionResult.TRY_WITH_EMPTY_HAND;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof PlateBlockEntity plate)) return InteractionResult.PASS;
        PlateContents contents = plate.contents();

        // Sneak: pick the plate up, meal (or mess) and all
        if (player.isSecondaryUseActive()) {
            if (!level.isClientSide()) {
                ItemStack plateItem = new ItemStack(asItem());
                if (state.getValue(DIRTY)) setDirty(plateItem, true);
                if (contents != null) plateItem.set(PCDataComponents.PLATE_CONTENTS.get(), contents);
                level.removeBlock(pos, false);
                PlateEating.give(player, plateItem, level, pos);
            }
            return InteractionResult.SUCCESS;
        }

        if (contents != null) {
            if (!PlateEating.canEat(player, contents)) {
                if (!level.isClientSide()) PlateEating.tooFull(player);
                return InteractionResult.PASS;
            }
            // Silverware in the off hand: eat with the eating animation
            if (player.getOffhandItem().getItem() instanceof SilverwareItem) {
                SilverwareItem.startEating(player, InteractionHand.OFF_HAND, pos);
                return InteractionResult.CONSUME;
            }
            if (level instanceof ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer) {
                biteAt(serverLevel, pos, serverPlayer);
            }
            return InteractionResult.SUCCESS;
        }

        if (tier.isEdible()) {
            if (level instanceof ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer) {
                return PlateEating.eatTrencher(serverLevel, pos, serverPlayer, new ItemStack(asItem())) ? InteractionResult.SUCCESS : InteractionResult.PASS;
            }
            return player.canEat(false) ? InteractionResult.SUCCESS : InteractionResult.PASS;
        }
        return InteractionResult.PASS;
    }

    /** One bite from a placed plate (server). A finished meal leaves the plate messy (trenchers stay as they are). */
    public static boolean biteAt(ServerLevel level, BlockPos pos, ServerPlayer player) {
        if (!(level.getBlockEntity(pos) instanceof PlateBlockEntity plate) || plate.contents() == null) return false;
        PlateBlock block = (PlateBlock) plate.getBlockState().getBlock();
        Vec3 at = new Vec3(pos.getX() + 0.5, pos.getY() + block.surfaceHeight() + 0.1, pos.getZ() + 0.5);
        PlateEating.BiteResult result = PlateEating.bite(level, player, plate.contents(), block.tier(), at);
        if (!result.ate()) return false;
        plate.setContents(result.contents());
        if (result.contents() == null && !block.tier().isEdible()) {
            level.setBlock(pos, plate.getBlockState().setValue(DIRTY, true), Block.UPDATE_ALL);
        }
        return true;
    }
}
