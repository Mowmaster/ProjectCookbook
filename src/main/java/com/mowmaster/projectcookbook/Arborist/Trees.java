package com.mowmaster.projectcookbook.Arborist;

import com.mowmaster.projectcookbook.Farming.CropGenes;
import com.mowmaster.projectcookbook.Farming.Soil;
import com.mowmaster.projectcookbook.Farming.SoilData;
import com.mowmaster.projectcookbook.Skills.Skill;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Finding trees in the world: the logs and leaves of a tree, its trunk's base, the soil it grows from (a fertilizer
 * block, or advanced farmland), and from that its quality (as a harvest from that soil, for the sapling it grew from).
 */
public final class Trees {
    private Trees() {}

    /** Most logs and leaves felled at once. */
    private static final int MAX_LOGS = 512;
    private static final int MAX_LEAVES = 1024;

    public static boolean isLog(BlockState state) {
        return state.is(BlockTags.LOGS);
    }

    /** Leaves that grew on a tree (not placed by a player). */
    public static boolean isTreeLeaves(BlockState state) {
        return state.is(BlockTags.LEAVES) && !(state.hasProperty(LeavesBlock.PERSISTENT) && state.getValue(LeavesBlock.PERSISTENT));
    }

    /** The bottom of the trunk a log is in: straight down while there's log of the same wood (stripped or not). */
    public static BlockPos base(Level level, BlockPos log) {
        Identifier wood = WoodTypes.woodOf(level.getBlockState(log).getBlock());
        BlockPos at = log;
        for (int i = 0; i < 64 && sameWood(level.getBlockState(at.below()), wood); i++) at = at.below();
        return at;
    }

    /** Whether a block is a log (or wood, stripped or not) of this wood. */
    public static boolean sameWood(BlockState state, Identifier wood) {
        return isLog(state) && WoodTypes.woodOf(state.getBlock()).equals(wood);
    }

    /** A tree's logs and leaves, from one of its logs, and its roots (a mangrove's) if it has any. */
    public record Tree(BlockPos base, List<BlockPos> logs, List<BlockPos> leaves, List<BlockPos> roots) {
        /** Everything wooden that comes down with it: its logs and its roots. */
        public int wood() {
            return logs.size() + roots.size();
        }
    }

    /** Most roots felled with a tree. */
    private static final int MAX_ROOTS = 512;

    /** A tree's roots: a mangrove's, muddy or not. */
    public static boolean isRoots(BlockState state) {
        return state.is(Blocks.MANGROVE_ROOTS) || state.is(Blocks.MUDDY_MANGROVE_ROOTS);
    }

    /**
     * The tree a log belongs to: the logs of its wood (stripped ones too) touching it (diagonally too, as branches grow)
     * at or above its trunk's base,
     * and the tree leaves around them, out as far as leaves stay attached (their distance from a log).
     */
    public static Tree find(Level level, BlockPos log) {
        BlockPos base = base(level, log);
        Identifier wood = WoodTypes.woodOf(level.getBlockState(log).getBlock());
        List<BlockPos> logs = new ArrayList<>();
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        queue.add(log.immutable());
        seen.add(log.immutable());
        while (!queue.isEmpty() && logs.size() < MAX_LOGS) {
            BlockPos at = queue.poll();
            logs.add(at);
            for (BlockPos next : BlockPos.betweenClosed(at.offset(-1, 0, -1), at.offset(1, 1, 1))) {
                if (next.getY() < base.getY() || seen.contains(next)) continue;
                if (sameWood(level.getBlockState(next), wood)) {
                    seen.add(next.immutable());
                    queue.add(next.immutable());
                }
            }
            BlockPos below = at.below();
            if (below.getY() >= base.getY() && !seen.contains(below) && sameWood(level.getBlockState(below), wood)) {
                seen.add(below);
                queue.add(below);
            }
        }
        // Roots: any touching the logs (diagonally too), and the roots touching those, at any height (they grow down)
        List<BlockPos> roots = new ArrayList<>();
        ArrayDeque<BlockPos> rootQueue = new ArrayDeque<>();
        for (BlockPos at : logs) {
            for (BlockPos next : BlockPos.betweenClosed(at.offset(-1, -1, -1), at.offset(1, 1, 1))) {
                if (!seen.contains(next) && isRoots(level.getBlockState(next))) {
                    seen.add(next.immutable());
                    rootQueue.add(next.immutable());
                }
            }
        }
        while (!rootQueue.isEmpty() && roots.size() < MAX_ROOTS) {
            BlockPos at = rootQueue.poll();
            roots.add(at);
            for (BlockPos next : BlockPos.betweenClosed(at.offset(-1, -1, -1), at.offset(1, 1, 1))) {
                if (!seen.contains(next) && isRoots(level.getBlockState(next))) {
                    seen.add(next.immutable());
                    rootQueue.add(next.immutable());
                }
            }
        }
        // Leaves: outwards from the logs, each step one further from a log
        List<BlockPos> leaves = new ArrayList<>();
        ArrayDeque<BlockPos> leafQueue = new ArrayDeque<>();
        for (BlockPos at : logs) {
            for (Direction direction : Direction.values()) {
                BlockPos next = at.relative(direction);
                if (seen.add(next) && isTreeLeaves(level.getBlockState(next))) leafQueue.add(next);
            }
        }
        while (!leafQueue.isEmpty() && leaves.size() < MAX_LEAVES) {
            BlockPos at = leafQueue.poll();
            leaves.add(at);
            int distance = distance(level.getBlockState(at));
            for (Direction direction : Direction.values()) {
                BlockPos next = at.relative(direction);
                if (seen.contains(next)) continue;
                BlockState state = level.getBlockState(next);
                if (isTreeLeaves(state) && distance(state) > distance) {
                    seen.add(next);
                    leafQueue.add(next);
                }
            }
        }
        return new Tree(base, logs, leaves, roots);
    }

    private static int distance(BlockState leaves) {
        return leaves.hasProperty(LeavesBlock.DISTANCE) ? leaves.getValue(LeavesBlock.DISTANCE) : 1;
    }

    /** The trunk base of the tree some leaves grow on (following them back to a log), or null if they hang free. */
    public static @Nullable BlockPos baseOfLeaves(Level level, BlockPos leaves) {
        BlockPos at = leaves;
        for (int i = 0; i < 8; i++) {
            int distance = distance(level.getBlockState(at));
            BlockPos closer = null;
            for (Direction direction : Direction.values()) {
                BlockPos next = at.relative(direction);
                BlockState state = level.getBlockState(next);
                if (isLog(state)) return base(level, next);
                if (isTreeLeaves(state) && distance(state) < distance) closer = next;
            }
            if (closer == null) return null;
            at = closer;
        }
        return null;
    }

    /** The soil a tree grows from (fertilizer or advanced farmland under its trunk), or null. */
    public static @Nullable BlockPos soilUnder(Level level, BlockPos base) {
        BlockPos below = base.below();
        return Soil.isSoil(level.getBlockState(below)) && Soil.get(level, below) != null ? below : null;
    }

    /** The sapling a tree grew from: its record's, or worked out from its log's name (oak_log: oak_sapling). */
    public static Block saplingOf(Level level, BlockPos base) {
        TreeRecords.Tree tree = TreeRecords.get(level, base);
        if (tree != null) return tree.sapling();
        Identifier log = BuiltInRegistries.BLOCK.getKey(level.getBlockState(base).getBlock());
        String wood = WoodTypes.woodOf(log).getPath();
        Identifier sapling = Identifier.fromNamespaceAndPath(log.getNamespace(), wood + "_sapling");
        if (wood.equals("mangrove")) return Blocks.MANGROVE_PROPAGULE;
        return BuiltInRegistries.BLOCK.getOptional(sapling).orElse(Blocks.OAK_SAPLING);
    }

    /** The genes of a tree grown from a sapling with genes, or null. */
    public static @Nullable CropGenes genesOf(Level level, BlockPos base) {
        TreeRecords.Tree tree = TreeRecords.get(level, base);
        return tree == null ? null : tree.genes().orElse(null);
    }

    /** The soil HUD's lines for a tree (looking at one of its logs): its wood, sapling, genes, quality and soil. */
    public static List<net.minecraft.network.chat.Component> describe(Level level, BlockPos log, Player player) {
        String key = "tree." + com.mowmaster.projectcookbook.PCReferences.MODID + ".";
        List<net.minecraft.network.chat.Component> lines = new ArrayList<>();
        BlockPos base = base(level, log);
        Identifier wood = WoodTypes.woodOf(level.getBlockState(log).getBlock());
        lines.add(net.minecraft.network.chat.Component.translatable(key + "title", WoodTypes.name(wood)).withStyle(net.minecraft.ChatFormatting.BOLD));
        TreeRecords.Tree tree = TreeRecords.get(level, base);
        if (tree == null) {
            lines.add(net.minecraft.network.chat.Component.translatable(key + "wild").withStyle(net.minecraft.ChatFormatting.GRAY));
        } else {
            lines.add(net.minecraft.network.chat.Component.translatable(key + "grown_from", tree.sapling().getName()).withStyle(net.minecraft.ChatFormatting.GRAY));
            lines.add(tree.genes().isPresent()
                    ? net.minecraft.network.chat.Component.translatable(key + "genes", tree.genes().get().describe())
                    : net.minecraft.network.chat.Component.translatable(key + "no_genes").withStyle(net.minecraft.ChatFormatting.DARK_GRAY));
        }
        BlockPos soilPos = soilUnder(level, base);
        if (soilPos == null) {
            lines.add(net.minecraft.network.chat.Component.translatable(key + "no_soil").withStyle(net.minecraft.ChatFormatting.DARK_GRAY));
            return lines;
        }
        Integer quality = quality(level, base, player);
        if (quality != null) lines.add(net.minecraft.network.chat.Component.translatable(key + "quality", com.mowmaster.projectcookbook.Quality.QualityTier.describe(quality)));
        lines.add(net.minecraft.network.chat.Component.empty());
        lines.addAll(Soil.describe(level, soilPos, player));
        return lines;
    }

    /** A tree's quality: a harvest from the soil it grows from (null if it grows from none). */
    public static @Nullable Integer quality(Level level, BlockPos base, @Nullable Player player) {
        BlockPos soilPos = soilUnder(level, base);
        if (soilPos == null) return null;
        SoilData soil = Soil.get(level, soilPos);
        return soil == null ? null : Soil.harvestQuality(soil, saplingOf(level, base), Soil.water(level, soilPos, soil), player, Skill.ARBORIST);
    }
}
