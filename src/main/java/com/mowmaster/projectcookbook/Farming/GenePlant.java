package com.mowmaster.projectcookbook.Farming;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CaveVines;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * A plant that can have genes and grow in crop sticks: crops (wheat, carrots...), saplings, sweet berry bushes and
 * glow berry vines. Says how it ages, what it looks like at an age, whether it's ready to pick, and what's left after picking
 * (crops are gone; bushes and vines stay and grow berries again).
 */
public sealed interface GenePlant {
    /** The block that stands for the plant (glow berries: the vine head, CAVE_VINES). */
    Block block();

    int maxAge();

    /** The plant's look at an age, as drawn in sticks. */
    BlockState stateAt(int age);

    /** The age it's left at after picking in sticks, or -1 if picking removes it (crops). */
    int ageAfterPicking();

    /** What picking a grown one gives, before genes and soil (CropHarvest). */
    List<ItemStack> pick(ServerLevel level, BlockPos pos);

    /** Whether a plant in the world is ready to pick (its drops are produce). */
    boolean isGrown(BlockState state);

    /** The age of a plant in the world, or -1 if it hasn't one. */
    int ageOf(BlockState state);

    /** The plant a block is, or null if it can't have genes. Glow berry vine bodies count as the vine. */
    static @Nullable GenePlant of(Block block) {
        if (block instanceof CropBlock crop) return new Crop(crop);
        if (block instanceof SaplingBlock sapling) return new Sapling(sapling);
        if (block instanceof SweetBerryBushBlock) return Bush.INSTANCE;
        if (block == Blocks.CAVE_VINES || block == Blocks.CAVE_VINES_PLANT) return Vine.INSTANCE;
        return null;
    }

    static @Nullable GenePlant of(BlockState state) {
        return of(state.getBlock());
    }

    record Crop(CropBlock block) implements GenePlant {
        @Override
        public int maxAge() {
            return block.getMaxAge();
        }

        @Override
        public BlockState stateAt(int age) {
            return block.getStateForAge(Math.min(age, block.getMaxAge()));
        }

        @Override
        public int ageAfterPicking() {
            return -1;
        }

        @Override
        public List<ItemStack> pick(ServerLevel level, BlockPos pos) {
            return new ArrayList<>(Block.getDrops(stateAt(maxAge()), level, pos, null));
        }

        @Override
        public boolean isGrown(BlockState state) {
            return state.is(block) && block.isMaxAge(state);
        }

        @Override
        public int ageOf(BlockState state) {
            return state.is(block) ? block.getAge(state) : -1;
        }
    }

    /**
     * A tree's sapling. In crop sticks it grows (ages 0 to 3) into a sapling ready to take (its genes kept): saplings are
     * bred in sticks, and grow into trees once planted in the ground (Trees: growth genes make taller trees, yield genes
     * more leaves).
     */
    record Sapling(SaplingBlock block) implements GenePlant {
        @Override
        public int maxAge() {
            return 3;
        }

        @Override
        public BlockState stateAt(int age) {
            return block.defaultBlockState().setValue(SaplingBlock.STAGE, age >= 2 ? 1 : 0);
        }

        @Override
        public int ageAfterPicking() {
            return -1;
        }

        /** Nothing but the sapling itself (CropHarvest adds it, with its genes). */
        @Override
        public List<ItemStack> pick(ServerLevel level, BlockPos pos) {
            return new ArrayList<>();
        }

        @Override
        public boolean isGrown(BlockState state) {
            return false;
        }

        @Override
        public int ageOf(BlockState state) {
            return state.is(block) ? state.getValue(SaplingBlock.STAGE) : -1;
        }
    }

    /** Sweet berries: ages 0 to 3, picked at 2 (fewer) or 3, back to 1. */
    enum Bush implements GenePlant {
        INSTANCE;

        @Override
        public Block block() {
            return Blocks.SWEET_BERRY_BUSH;
        }

        @Override
        public int maxAge() {
            return SweetBerryBushBlock.MAX_AGE;
        }

        @Override
        public BlockState stateAt(int age) {
            return Blocks.SWEET_BERRY_BUSH.defaultBlockState().setValue(SweetBerryBushBlock.AGE, Math.min(age, maxAge()));
        }

        @Override
        public int ageAfterPicking() {
            return 1;
        }

        @Override
        public List<ItemStack> pick(ServerLevel level, BlockPos pos) {
            return pickAt(maxAge(), level.getRandom());
        }

        /** As vanilla: 1 or 2 berries, one more when fully grown. */
        public List<ItemStack> pickAt(int age, RandomSource random) {
            List<ItemStack> drops = new ArrayList<>();
            drops.add(new ItemStack(Items.SWEET_BERRIES, 1 + random.nextInt(2) + (age >= maxAge() ? 1 : 0)));
            return drops;
        }

        @Override
        public boolean isGrown(BlockState state) {
            return state.getBlock() instanceof SweetBerryBushBlock && state.getValue(SweetBerryBushBlock.AGE) > 1;
        }

        @Override
        public int ageOf(BlockState state) {
            return state.getBlock() instanceof SweetBerryBushBlock ? state.getValue(SweetBerryBushBlock.AGE) : -1;
        }
    }

    /** Glow berries: in sticks, a vine that grows (ages 0 to 3) until it has berries, and is picked back to 1. */
    enum Vine implements GenePlant {
        INSTANCE;

        @Override
        public Block block() {
            return Blocks.CAVE_VINES;
        }

        @Override
        public int maxAge() {
            return 3;
        }

        @Override
        public BlockState stateAt(int age) {
            return Blocks.CAVE_VINES.defaultBlockState().setValue(CaveVines.BERRIES, age >= maxAge());
        }

        @Override
        public int ageAfterPicking() {
            return 1;
        }

        @Override
        public List<ItemStack> pick(ServerLevel level, BlockPos pos) {
            List<ItemStack> drops = new ArrayList<>();
            drops.add(new ItemStack(Items.GLOW_BERRIES));
            return drops;
        }

        @Override
        public boolean isGrown(BlockState state) {
            return CaveVines.hasGlowBerries(state);
        }

        @Override
        public int ageOf(BlockState state) {
            return -1;
        }
    }
}
