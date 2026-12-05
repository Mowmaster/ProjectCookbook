package com.mowmaster.projectcookbook.Brewing;

import com.mowmaster.projectcookbook.Farming.Soil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BonemealSource;
import net.minecraft.world.level.block.GrowingPlantHeadBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.common.CommonHooks;

import java.util.function.Supplier;

/**
 * A climbing vine (hops, grapes): like glow berries but growing up from the ground (farmland, a fertilizer block, or
 * dirt), up to its height. This is its top (the growing tip); the blocks under it are ClimbingVinePlantBlock. Any of its
 * blocks ripens fruit (RIPE) now and then, or with bone meal; right-click picks it. On advanced soil it grows and
 * ripens only while the soil suits it (CropGrowEvent), and genes and soil work as for glow berries (GenePlant.Vine).
 */
public class ClimbingVineBlock extends GrowingPlantHeadBlock {
    public static final BooleanProperty RIPE = BooleanProperty.create("ripe");
    /** Chance a random tick grows the vine a block. */
    public static final double GROW_CHANCE = 0.12;
    /** Chance a random tick ripens fruit on a block of it. */
    public static final float RIPEN_CHANCE = 0.15F;
    public static final VoxelShape SHAPE = Block.column(12.0, 0.0, 16.0);

    private final Supplier<? extends Block> body;
    private final Supplier<? extends Item> fruit;
    private final Supplier<? extends Item> planter;
    private final int maxHeight;
    private final int maxPicked;

    public ClimbingVineBlock(Properties properties, Supplier<? extends Block> body, Supplier<? extends Item> fruit, Supplier<? extends Item> planter, int maxHeight, int maxPicked) {
        super(properties, Direction.UP, SHAPE, false, GROW_CHANCE);
        this.body = body;
        this.fruit = fruit;
        this.planter = planter;
        this.maxHeight = maxHeight;
        this.maxPicked = maxPicked;
        registerDefaultState(stateDefinition.any().setValue(AGE, 0).setValue(RIPE, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(RIPE);
    }

    @Override
    protected Block getBodyBlock() {
        return body.get();
    }

    public Item fruit() {
        return fruit.get();
    }

    public Item planter() {
        return planter.get();
    }

    /** Whether a block is part of this vine. */
    public boolean isPart(BlockState state) {
        return state.is(this) || state.is(body.get());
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
        return super.getGrowIntoState(state, random).setValue(RIPE, false);
    }

    @Override
    protected BlockState updateBodyAfterConvertedFromHead(BlockState head, BlockState body) {
        return body.setValue(RIPE, head.getValue(RIPE));
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return canGrowOn(level, pos);
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return true;
    }

    /** Ripens fruit now and then, and grows a block taller (up to its height). */
    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (ripen(state, level, pos, random)) return;
        BlockPos up = pos.above();
        if (state.getValue(AGE) < MAX_AGE && height(level, pos) < maxHeight && canGrowInto(level.getBlockState(up))
                && CommonHooks.canCropGrow(level, pos, state, random.nextDouble() < GROW_CHANCE)) {
            level.setBlockAndUpdate(up, getGrowIntoState(state, random));
            CommonHooks.fireCropGrowPost(level, up, state);
        }
    }

    // ---- Shared with the vine's lower blocks ----

    /** Whether it can stand here: on another block of the vine, on soil (farmland or a fertilizer block), or on dirt. */
    public boolean canGrowOn(LevelReader level, BlockPos pos) {
        BlockState below = level.getBlockState(pos.below());
        return isPart(below) || Soil.isSoil(below) || below.is(BlockTags.DIRT);
    }

    /** How many blocks tall the vine is, up to this block. */
    public int height(LevelReader level, BlockPos pos) {
        int height = 1;
        BlockPos at = pos.below();
        while (height < 32 && isPart(level.getBlockState(at))) {
            height++;
            at = at.below();
        }
        return height;
    }

    /** A random tick's chance to ripen fruit on a block without it (as the soil allows). True if it did. */
    public static boolean ripen(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(RIPE) || !CommonHooks.canCropGrow(level, pos, state, random.nextFloat() < RIPEN_CHANCE)) return false;
        level.setBlock(pos, state.setValue(RIPE, true), Block.UPDATE_CLIENTS);
        CommonHooks.fireCropGrowPost(level, pos, state);
        return true;
    }

    /** Picks a block's fruit (1 up to maxPicked). FarmingEvents picks it instead when the vine has genes or is on advanced soil. */
    public InteractionResult pick(BlockState state, Level level, BlockPos pos, Player player) {
        if (!state.getValue(RIPE)) return InteractionResult.PASS;
        if (!level.isClientSide()) {
            Block.popResource(level, pos, new ItemStack(fruit.get(), picked(level.getRandom())));
            BlockState picked = state.setValue(RIPE, false);
            level.setBlock(pos, picked, Block.UPDATE_CLIENTS);
            level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(player, picked));
            level.playSound(null, pos, SoundEvents.CAVE_VINES_PICK_BERRIES, SoundSource.BLOCKS, 1.0F, 0.8F + level.getRandom().nextFloat() * 0.4F);
        }
        return InteractionResult.SUCCESS;
    }

    /** How many fruit a pick gives. */
    public int picked(RandomSource random) {
        return 1 + random.nextInt(maxPicked);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        return pick(state, level, pos, player);
    }

    // ---- Bone meal ripens it (as glow berries) rather than growing it ----

    @Override
    public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state, BonemealSource source) {
        return !state.getValue(RIPE);
    }

    @Override
    public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state, BonemealSource source) {
        return true;
    }

    @Override
    public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state, BonemealSource source) {
        level.setBlock(pos, state.setValue(RIPE, true), Block.UPDATE_CLIENTS);
    }

    @Override
    protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
        return new ItemStack(planter.get());
    }
}
