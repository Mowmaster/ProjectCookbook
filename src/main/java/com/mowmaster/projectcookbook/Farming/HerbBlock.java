package com.mowmaster.projectcookbook.Farming;

import com.mowmaster.projectcookbook.Foraging.Forage;
import com.mowmaster.projectcookbook.Foraging.Foraging;
import com.mowmaster.projectcookbook.Skills.Skill;
import com.mowmaster.projectcookbook.Skills.Skills;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BonemealSource;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.VegetationBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.function.Supplier;

/**
 * A herb plant (basil, oregano...: Registry/PCHerbs), planted from its seeds on dirt, grass or farmland. It grows from a
 * sprout (AGE 0) to full (MAX_AGE) in the light; each grown stage is a cutting: right-click it with a foraging knife to
 * cut a bunch of fresh leaves (Foraging: quality by the knife, capped by Foraging skill) and it drops back a stage, to
 * grow back again. Bone meal grows it a stage. Broken, it drops its seeds and a bunch for each grown stage.
 */
public class HerbBlock extends VegetationBlock implements BonemealableBlock {
    public static final int MAX_AGE = 4;
    public static final IntegerProperty AGE = IntegerProperty.create("age", 0, MAX_AGE);
    /** Chance a random tick in good light grows it a stage. */
    private static final float GROW_CHANCE = 0.2F;
    private static final VoxelShape[] SHAPES = new VoxelShape[MAX_AGE + 1];

    static {
        for (int age = 0; age <= MAX_AGE; age++) SHAPES[age] = Block.box(3, 0, 3, 13, 4 + age * 2.5, 13);
    }

    private final Supplier<? extends Item> leaves;
    private final Supplier<? extends Item> seeds;

    public HerbBlock(Supplier<? extends Item> leaves, Supplier<? extends Item> seeds, Properties properties) {
        super(properties);
        this.leaves = leaves;
        this.seeds = seeds;
        registerDefaultState(stateDefinition.any().setValue(AGE, 0));
    }

    public Item leaves() {
        return leaves.get();
    }

    public Item seeds() {
        return seeds.get();
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AGE);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES[state.getValue(AGE)];
    }

    @Override
    protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
        return state.is(BlockTags.DIRT) || state.getBlock() instanceof net.minecraft.world.level.block.FarmlandBlock;
    }

    @Override
    protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
        return new ItemStack(seeds.get());
    }

    // ---- growing ----

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return state.getValue(AGE) < MAX_AGE;
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(AGE) < MAX_AGE && level.getRawBrightness(pos.above(), 0) >= 9 && random.nextFloat() < GROW_CHANCE) {
            level.setBlock(pos, state.setValue(AGE, state.getValue(AGE) + 1), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state, BonemealSource source) {
        return state.getValue(AGE) < MAX_AGE;
    }

    @Override
    public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state, BonemealSource source) {
        return true;
    }

    @Override
    public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state, BonemealSource source) {
        level.setBlock(pos, state.setValue(AGE, Math.min(MAX_AGE, state.getValue(AGE) + 1)), Block.UPDATE_CLIENTS);
    }

    // ---- cutting ----

    /** A foraging knife on a grown stage cuts a bunch of leaves; the plant drops back a stage. */
    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!Foraging.isKnife(stack) || state.getValue(AGE) <= 0) return InteractionResult.TRY_WITH_EMPTY_HAND;
        if (!level.isClientSide()) {
            ItemStack cut = Foraging.cut(new Forage(leaves.get(), 1, 1, 0.0F), player, stack, false, level.getRandom());
            Block.popResource(level, pos, cut);
            level.setBlock(pos, state.setValue(AGE, state.getValue(AGE) - 1), Block.UPDATE_CLIENTS);
            level.playSound(null, pos, SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES, SoundSource.BLOCKS, 0.8F, 1.2F);
            Skills.award(player, Skill.FORAGING, 1);
        }
        return InteractionResult.SUCCESS;
    }
}
