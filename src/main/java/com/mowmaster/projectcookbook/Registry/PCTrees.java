package com.mowmaster.projectcookbook.Registry;

import com.mowmaster.projectcookbook.Arborist.PCSaplingBlock;
import com.mowmaster.projectcookbook.PCReferences;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BlockStateProviders;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.random.WeightedList;
import net.minecraft.util.valueproviders.ConstantInt;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.TintedParticleLeavesBlock;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.TreeFeature;
import net.minecraft.world.level.levelgen.feature.featuresize.TwoLayersFeatureSize;
import net.minecraft.world.level.levelgen.feature.foliageplacers.AcaciaFoliagePlacer;
import net.minecraft.world.level.levelgen.feature.foliageplacers.BlobFoliagePlacer;
import net.minecraft.world.level.levelgen.feature.foliageplacers.FoliagePlacer;
import net.minecraft.world.level.levelgen.feature.foliageplacers.SpruceFoliagePlacer;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;
import net.minecraft.world.level.levelgen.feature.trunkplacers.ForkingTrunkPlacer;
import net.minecraft.world.level.levelgen.feature.trunkplacers.StraightTrunkPlacer;
import net.minecraft.world.level.levelgen.feature.trunkplacers.TrunkPlacer;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.List;

/**
 * Trees that vanilla doesn't have, for casks and for smoking: hickory, maple, mesquite, apple, alder, pecan, chestnut,
 * mulberry and juniper. Each has logs, wood (and stripped ones), planks, leaves and a sapling, and a tree feature
 * (made by datagen: bootstrap). They work in advanced farming as vanilla trees do (soil, quality, genes, breeding);
 * their saplings turn up now and then in vanilla leaves (Arborist/TreeEvents).
 */
public class PCTrees {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(PCReferences.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(PCReferences.MODID);

    /** How a tree grows. */
    public enum Shape {
        /** A tall straight trunk, a small round crown (hickory, pecan). */
        TALL,
        /** A broad round crown (maple, chestnut). */
        ROUND,
        /** A short tree with a small crown (apple, mulberry). */
        SMALL,
        /** Slim, like a birch (alder). */
        SLIM,
        /** A forked trunk with flat crowns, like an acacia (mesquite). */
        FORKING,
        /** A conifer, like a spruce (juniper). */
        CONIFER
    }

    public record Tree(String name, Shape shape, boolean apples, MapColor bark, MapColor wood,
                       DeferredBlock<RotatedPillarBlock> log, DeferredBlock<RotatedPillarBlock> strippedLog,
                       DeferredBlock<RotatedPillarBlock> logWood, DeferredBlock<RotatedPillarBlock> strippedWood,
                       DeferredBlock<Block> planks, DeferredBlock<TintedParticleLeavesBlock> leaves, DeferredBlock<PCSaplingBlock> sapling,
                       ResourceKey<Feature> feature) {
        /** Every block of this tree. */
        public List<DeferredBlock<? extends Block>> blocks() {
            return List.of(log, strippedLog, logWood, strippedWood, planks, leaves, sapling);
        }

        public Identifier woodId() {
            return Identifier.fromNamespaceAndPath(PCReferences.MODID, name);
        }
    }

    public static final List<Tree> TREES = new ArrayList<>();

    public static final Tree HICKORY = tree("hickory", Shape.TALL, false, MapColor.TERRACOTTA_GRAY, MapColor.TERRACOTTA_WHITE);
    public static final Tree MAPLE = tree("maple", Shape.ROUND, false, MapColor.TERRACOTTA_BROWN, MapColor.SAND);
    public static final Tree MESQUITE = tree("mesquite", Shape.FORKING, false, MapColor.TERRACOTTA_BROWN, MapColor.TERRACOTTA_RED);
    public static final Tree APPLE = tree("apple", Shape.SMALL, true, MapColor.TERRACOTTA_BROWN, MapColor.TERRACOTTA_WHITE);
    public static final Tree ALDER = tree("alder", Shape.SLIM, false, MapColor.TERRACOTTA_LIGHT_GRAY, MapColor.TERRACOTTA_ORANGE);
    public static final Tree PECAN = tree("pecan", Shape.TALL, false, MapColor.TERRACOTTA_BROWN, MapColor.TERRACOTTA_YELLOW);
    public static final Tree CHESTNUT = tree("chestnut", Shape.ROUND, false, MapColor.TERRACOTTA_BROWN, MapColor.TERRACOTTA_BROWN);
    public static final Tree MULBERRY = tree("mulberry", Shape.SMALL, false, MapColor.TERRACOTTA_BROWN, MapColor.TERRACOTTA_YELLOW);
    public static final Tree JUNIPER = tree("juniper", Shape.CONIFER, false, MapColor.TERRACOTTA_RED, MapColor.TERRACOTTA_PINK);

    private static Tree tree(String name, Shape shape, boolean apples, MapColor bark, MapColor wood) {
        ResourceKey<Feature> feature = ResourceKey.create(Registries.FEATURE, Identifier.fromNamespaceAndPath(PCReferences.MODID, name));
        DeferredBlock<RotatedPillarBlock> log = pillar(name + "_log", bark);
        DeferredBlock<RotatedPillarBlock> strippedLog = pillar("stripped_" + name + "_log", wood);
        DeferredBlock<RotatedPillarBlock> logWood = pillar(name + "_wood", bark);
        DeferredBlock<RotatedPillarBlock> strippedWood = pillar("stripped_" + name + "_wood", wood);
        DeferredBlock<Block> planks = BLOCKS.registerBlock(name + "_planks", Block::new,
                properties -> properties.mapColor(wood).strength(2.0F, 3.0F).sound(SoundType.WOOD).ignitedByLava());
        DeferredBlock<TintedParticleLeavesBlock> leaves = BLOCKS.registerBlock(name + "_leaves", properties -> new TintedParticleLeavesBlock(0.01F, properties),
                properties -> properties.mapColor(MapColor.PLANT).strength(0.2F).randomTicks().sound(SoundType.GRASS).noOcclusion()
                        .isValidSpawn((state, level, pos, type) -> false).isSuffocating((state, level, pos) -> false)
                        .isViewBlocking((state, level, pos, box) -> false).isRedstoneConductor((state, level, pos) -> false)
                        .ignitedByLava().pushReaction(PushReaction.POPPED));
        TreeGrower grower = new TreeGrower(PCReferences.MODID + ":" + name, WeightedList.of(feature), WeightedList.of(), WeightedList.of(feature), feature);
        DeferredBlock<PCSaplingBlock> sapling = BLOCKS.registerBlock(name + "_sapling", properties -> new PCSaplingBlock(grower, properties),
                properties -> properties.mapColor(MapColor.PLANT).noCollision().randomTicks().instabreak().sound(SoundType.GRASS).pushReaction(PushReaction.POPPED));
        Tree tree = new Tree(name, shape, apples, bark, wood, log, strippedLog, logWood, strippedWood, planks, leaves, sapling, feature);
        for (DeferredBlock<? extends Block> block : tree.blocks()) ITEMS.registerSimpleBlockItem(block);
        TREES.add(tree);
        return tree;
    }

    private static DeferredBlock<RotatedPillarBlock> pillar(String name, MapColor color) {
        return BLOCKS.registerBlock(name, RotatedPillarBlock::new, properties -> properties.mapColor(color).strength(2.0F).sound(SoundType.WOOD).ignitedByLava());
    }

    // ---- Tree features (datagen: PCDataGenerator adds this bootstrap for Registries.FEATURE) ----

    public static void bootstrap(BootstrapContext<Feature> context) {
        HolderGetter<BlockStateProvider> providers = context.lookup(Registries.BLOCK_STATE_PROVIDER);
        Holder<BlockStateProvider> belowTrunk = providers.getOrThrow(BlockStateProviders.SOIL_BENEATH_TREE);
        for (Tree tree : TREES) {
            TrunkPlacer trunk = switch (tree.shape()) {
                case TALL -> new StraightTrunkPlacer(6, 2, 1);
                case ROUND -> new StraightTrunkPlacer(5, 2, 0);
                case SMALL -> new StraightTrunkPlacer(3, 1, 0);
                case SLIM -> new StraightTrunkPlacer(5, 2, 0);
                case FORKING -> new ForkingTrunkPlacer(4, 2, 2);
                case CONIFER -> new StraightTrunkPlacer(5, 2, 1);
            };
            FoliagePlacer foliage = switch (tree.shape()) {
                case TALL, SLIM -> new BlobFoliagePlacer(ConstantInt.of(2), ConstantInt.of(0), 3);
                case ROUND -> new BlobFoliagePlacer(ConstantInt.of(3), ConstantInt.of(0), 3);
                case SMALL -> new BlobFoliagePlacer(ConstantInt.of(2), ConstantInt.of(0), 2);
                case FORKING -> new AcaciaFoliagePlacer(ConstantInt.of(2), ConstantInt.of(0));
                case CONIFER -> new SpruceFoliagePlacer(UniformInt.of(2, 3), UniformInt.of(0, 2), UniformInt.of(1, 2));
            };
            TreeFeature.Builder builder = new TreeFeature.Builder(BlockStateProvider.of(tree.log().get()), trunk,
                    BlockStateProvider.of(tree.leaves().get()), foliage, new TwoLayersFeatureSize(1, 0, 1), belowTrunk);
            context.register(tree.feature(), builder.ignoreVines().build());
        }
    }

    public static void register(IEventBus eventBus) {
        BLOCKS.register(eventBus);
        ITEMS.register(eventBus);
    }
}
