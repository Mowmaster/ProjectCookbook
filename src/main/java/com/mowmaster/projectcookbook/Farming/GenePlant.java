package com.mowmaster.projectcookbook.Farming;

import net.minecraft.server.level.ServerLevel;
import com.mowmaster.projectcookbook.Brewing.ClimbingVineBlock;
import com.mowmaster.projectcookbook.Registry.PCBrewing;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CaveVines;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * A plant that can have genes and grow in crop sticks: crops (wheat, carrots...), saplings, sweet berry bushes, and
 * glow berry and hops vines. Says how it ages, what it looks like at an age, whether it's ready to pick, and what's left after picking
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

    /** The plant a block is, or null if it can't have genes. Vine bodies (glow berries, hops) count as the vine. */
    static @Nullable GenePlant of(Block block) {
        if (block instanceof CropBlock crop) return new Crop(crop);
        if (block instanceof SaplingBlock sapling) return new Sapling(sapling);
        if (block instanceof SweetBerryBushBlock) return Bush.INSTANCE;
        Vine vine = Vine.of(block);
        if (vine != null) return vine;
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

    /**
     * Vines that grow fruit on their blocks, picked by right-click: glow berries (hanging from the block they're planted
     * under), and hops and grapes (climbing up from the soil). In sticks, a vine grows (ages 0 to 3) until it has fruit, and is picked
     * back to 1. Its genes stay with the block it was planted at (toRoot leads there from the rest of the vine).
     */
    enum Vine implements GenePlant {
        GLOW_BERRIES(() -> Blocks.CAVE_VINES, () -> Blocks.CAVE_VINES_PLANT, CaveVines.BERRIES, () -> Items.GLOW_BERRIES, Direction.UP),
        HOPS(() -> PCBrewing.HOPS.get(), () -> PCBrewing.HOPS_PLANT.get(), ClimbingVineBlock.RIPE, () -> PCBrewing.HOP_CONES.get(), Direction.DOWN),
        RED_GRAPES(() -> PCBrewing.RED_GRAPE_VINE.get(), () -> PCBrewing.RED_GRAPE_VINE_PLANT.get(), ClimbingVineBlock.RIPE, () -> PCBrewing.RED_GRAPES.get(), Direction.DOWN),
        WHITE_GRAPES(() -> PCBrewing.WHITE_GRAPE_VINE.get(), () -> PCBrewing.WHITE_GRAPE_VINE_PLANT.get(), ClimbingVineBlock.RIPE, () -> PCBrewing.WHITE_GRAPES.get(), Direction.DOWN);

        private final Supplier<Block> head;
        private final Supplier<Block> body;
        private final BooleanProperty fruitProperty;
        private final Supplier<Item> fruit;
        private final Direction toRoot;

        Vine(Supplier<Block> head, Supplier<Block> body, BooleanProperty fruitProperty, Supplier<Item> fruit, Direction toRoot) {
            this.head = head;
            this.body = body;
            this.fruitProperty = fruitProperty;
            this.fruit = fruit;
            this.toRoot = toRoot;
        }

        /** The vine a block is part of, or null. */
        public static @Nullable Vine of(Block block) {
            for (Vine vine : values()) {
                if (block == vine.head.get() || block == vine.body.get()) return vine;
            }
            return null;
        }

        @Override
        public Block block() {
            return head.get();
        }

        public Block body() {
            return body.get();
        }

        /** The property for whether a block of it has fruit (glow berries, hop cones). */
        public BooleanProperty fruitProperty() {
            return fruitProperty;
        }

        /** Which way to go along the vine to the block it was planted at (glow berries: up; hops: down). */
        public Direction toRoot() {
            return toRoot;
        }

        @Override
        public int maxAge() {
            return 3;
        }

        @Override
        public BlockState stateAt(int age) {
            return head.get().defaultBlockState().setValue(fruitProperty, age >= maxAge());
        }

        @Override
        public int ageAfterPicking() {
            return 1;
        }

        @Override
        public List<ItemStack> pick(ServerLevel level, BlockPos pos) {
            List<ItemStack> drops = new ArrayList<>();
            drops.add(new ItemStack(fruit.get(), head.get() instanceof ClimbingVineBlock climbing ? climbing.picked(level.getRandom()) : 1));
            return drops;
        }

        @Override
        public boolean isGrown(BlockState state) {
            return state.hasProperty(fruitProperty) && state.getValue(fruitProperty);
        }

        @Override
        public int ageOf(BlockState state) {
            return -1;
        }
    }
}
