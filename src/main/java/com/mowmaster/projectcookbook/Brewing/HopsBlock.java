package com.mowmaster.projectcookbook.Brewing;

import com.mowmaster.projectcookbook.Farming.Soil;
import com.mowmaster.projectcookbook.Registry.PCBrewing;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BonemealSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.GrowingPlantHeadBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.common.CommonHooks;

/**
 * Hops: a climbing vine, like glow berries but growing up from the ground (farmland, a fertilizer block, or dirt), up to
 * MAX_HEIGHT blocks. This is its top (the growing tip); the blocks under it are HopsPlantBlock. Any of its blocks
 * ripens cones (CONES) now and then, or with bone meal; right-click picks them. On advanced soil it grows and ripens
 * only while the soil suits it (CropGrowEvent), and genes and soil work as for glow berries (GenePlant.Vine.HOPS).
 */
public class HopsBlock extends GrowingPlantHeadBlock {
    public static final BooleanProperty CONES = BooleanProperty.create("cones");
    public static final int MAX_HEIGHT = 4;
    /** Chance a random tick grows the vine a block. */
    public static final double GROW_CHANCE = 0.12;
    /** Chance a random tick ripens cones on a block of it. */
    public static final float CONE_CHANCE = 0.15F;
    public static final VoxelShape SHAPE = Block.column(12.0, 0.0, 16.0);

    public HopsBlock(Properties properties) {
        super(properties, Direction.UP, SHAPE, false, GROW_CHANCE);
        registerDefaultState(stateDefinition.any().setValue(AGE, 0).setValue(CONES, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(CONES);
    }

    @Override
    protected Block getBodyBlock() {
        return PCBrewing.HOPS_PLANT.get();
    }

    @Override
    protected int getBlocksToGrowWhenBonemealed(RandomSource random) {
        return 1;
    }

    @Override
    protected boolean canGrowInto(BlockState state) {
        return state.isAir();
    }

    @Override
    protected BlockState getGrowIntoState(BlockState state, RandomSource random) {
        return super.getGrowIntoState(state, random).setValue(CONES, false);
    }

    @Override
    protected BlockState updateBodyAfterConvertedFromHead(BlockState head, BlockState body) {
        return body.setValue(CONES, head.getValue(CONES));
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return canGrowOn(level, pos);
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return true;
    }

    /** Ripens cones now and then, and grows a block taller (up to MAX_HEIGHT). */
    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (ripen(state, level, pos, random)) return;
        BlockPos up = pos.above();
        if (state.getValue(AGE) < MAX_AGE && height(level, pos) < MAX_HEIGHT && canGrowInto(level.getBlockState(up))
                && CommonHooks.canCropGrow(level, pos, state, random.nextDouble() < GROW_CHANCE)) {
            level.setBlockAndUpdate(up, getGrowIntoState(state, random));
            CommonHooks.fireCropGrowPost(level, up, state);
        }
    }

    // ---- Shared with the vine's lower blocks (HopsPlantBlock) ----

    /** Whether hops can stand here: on another block of hops, on soil (farmland or a fertilizer block), or on dirt. */
    public static boolean canGrowOn(LevelReader level, BlockPos pos) {
        BlockState below = level.getBlockState(pos.below());
        return isHops(below) || Soil.isSoil(below) || below.is(BlockTags.DIRT);
    }

    public static boolean isHops(BlockState state) {
        return state.getBlock() instanceof HopsBlock || state.getBlock() instanceof HopsPlantBlock;
    }

    /** How many blocks tall the vine is, up to this block. */
    public static int height(LevelReader level, BlockPos pos) {
        int height = 1;
        BlockPos at = pos.below();
        while (height < 32 && isHops(level.getBlockState(at))) {
            height++;
            at = at.below();
        }
        return height;
    }

    /** A random tick's chance to ripen cones on a block without them (as the soil allows). True if it did. */
    public static boolean ripen(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(CONES) || !CommonHooks.canCropGrow(level, pos, state, random.nextFloat() < CONE_CHANCE)) return false;
        level.setBlock(pos, state.setValue(CONES, true), Block.UPDATE_CLIENTS);
        CommonHooks.fireCropGrowPost(level, pos, state);
        return true;
    }

    /** Picks a block's cones (1 or 2). FarmingEvents picks them instead when the vine has genes or is on advanced soil. */
    public static InteractionResult pick(BlockState state, Level level, BlockPos pos, Player player) {
        if (!state.getValue(CONES)) return InteractionResult.PASS;
        if (!level.isClientSide()) {
            Block.popResource(level, pos, new ItemStack(PCBrewing.HOP_CONES.get(), 1 + level.getRandom().nextInt(2)));
            BlockState picked = state.setValue(CONES, false);
            level.setBlock(pos, picked, Block.UPDATE_CLIENTS);
            level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(player, picked));
            level.playSound(null, pos, SoundEvents.CAVE_VINES_PICK_BERRIES, SoundSource.BLOCKS, 1.0F, 0.8F + level.getRandom().nextFloat() * 0.4F);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        return pick(state, level, pos, player);
    }

    // ---- Bone meal ripens cones (as glow berries) rather than growing it ----

    @Override
    public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state, BonemealSource source) {
        return !state.getValue(CONES);
    }

    @Override
    public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state, BonemealSource source) {
        return true;
    }

    @Override
    public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state, BonemealSource source) {
        level.setBlock(pos, state.setValue(CONES, true), Block.UPDATE_CLIENTS);
    }

    @Override
    protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
        return new ItemStack(PCBrewing.HOPS_RHIZOME.get());
    }
}
