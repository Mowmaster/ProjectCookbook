package com.mowmaster.projectcookbook.Arborist;

import com.mowmaster.projectcookbook.Farming.CropGenes;
import com.mowmaster.projectcookbook.Farming.CropNeeds;
import com.mowmaster.projectcookbook.Farming.Gene;
import com.mowmaster.projectcookbook.Farming.PlantedGenes;
import com.mowmaster.projectcookbook.Farming.Soil;
import com.mowmaster.projectcookbook.Farming.SoilData;
import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Quality.QualityHelper;
import com.mowmaster.projectcookbook.Registry.PCDataComponents;
import com.mowmaster.projectcookbook.Skills.Skill;
import com.mowmaster.projectcookbook.Skills.Skills;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.event.level.BlockGrowFeatureEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Trees in advanced farming:
 * <ul>
 * <li>A sapling on advanced soil (a fertilizer block, or advanced farmland) only grows into a tree while the soil's
 *     water, climate and nutrients suit it, and growing uses up nutrients and water.</li>
 * <li>A tree grown from a sapling is remembered (TreeRecords), with the sapling's genes: growth genes make it taller
 *     (a log more on the trunk each), yield genes give it more leaves.</li>
 * <li>A Cookbook axe fells a whole tree from one log, leaves and all (sneak to chop one log).</li>
 * <li>Leaves drop their fruit (apples...) with the tree's quality from its soil, and their saplings with its genes.</li>
 * </ul>
 */
@EventBusSubscriber(modid = PCReferences.MODID)
public final class TreeEvents {
    private TreeEvents() {}

    // ---- Growing ----

    private record Growing(ResourceKey<Level> dimension, BlockPos pos, Block sapling, @Nullable CropGenes genes, long time) {}

    /** Saplings that are about to grow into trees; looked at the next tick, once the tree is there. */
    private static final List<Growing> GROWING = new ArrayList<>();

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onTreeGrow(BlockGrowFeatureEvent event) {
        if (event.isCanceled() || !(event.getLevel() instanceof ServerLevel level)) return;
        BlockPos pos = event.getPos();
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof SaplingBlock)) return;
        CropGenes genes = PlantedGenes.stored(level, pos);
        BlockPos soilPos = Soil.rootSoil(level, pos);
        SoilData soil = soilPos != null ? Soil.get(level, soilPos) : null;
        if (soil != null) {
            CropNeeds needs = genes != null ? genes.adjust(Soil.needs(state.getBlock())) : Soil.needs(state.getBlock());
            if (!Soil.growthStatus(level, soilPos, soil, needs).grows()) {
                event.setCanceled(true);
                return;
            }
            // Growing a tree takes a harvest's worth of nutrients, and its water
            Soil.update(level, soilPos, current -> current.add(-needs.nitrogen(), -needs.phosphorus(), -needs.potassium()).addWater(-needs.waterUse()));
        }
        GROWING.add(new Growing(level.dimension(), pos.immutable(), state.getBlock(), genes, level.getGameTime()));
    }

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        GROWING.removeIf(growing -> {
            if (growing.dimension() != level.dimension()) return false;
            if (level.getGameTime() > growing.time() && Trees.isLog(level.getBlockState(growing.pos()))) grown(level, growing);
            return level.getGameTime() > growing.time();
        });
        // Saplings with genes that grew into trees (however they grew: bone meal, random ticks, other mods)
        if (level.getGameTime() % 20 == 0) {
            Set<Long> done = new HashSet<>();
            for (var player : level.players()) {
                int cx = player.blockPosition().getX() >> 4, cz = player.blockPosition().getZ() >> 4;
                for (int x = cx - 6; x <= cx + 6; x++) {
                    for (int z = cz - 6; z <= cz + 6; z++) {
                        if (!done.add(net.minecraft.world.level.ChunkPos.pack(x, z))) continue;
                        var chunk = level.getChunkSource().getChunkNow(x, z);
                        if (chunk == null) continue;
                        for (PlantedGenes.GrownSapling sapling : PlantedGenes.saplingsGrown(level, chunk)) {
                            grown(level, new Growing(level.dimension(), sapling.pos(), sapling.sapling(), sapling.genes(), level.getGameTime()));
                        }
                    }
                }
            }
        }
        if (level.getGameTime() % (20 * 60) == 0) {
            for (var player : level.players()) {
                var chunk = level.getChunkSource().getChunkNow(player.blockPosition().getX() >> 4, player.blockPosition().getZ() >> 4);
                if (chunk != null) TreeRecords.prune(level, chunk);
            }
        }
    }

    /** A tree just grew from a sapling: remember it, and let its genes shape it. */
    private static void grown(ServerLevel level, Growing growing) {
        BlockPos base = Trees.base(level, growing.pos());
        CropGenes genes = growing.genes() != null ? growing.genes() : PlantedGenes.stored(level, growing.pos());
        // Already seen (the growth event and the check for grown saplings can both find it): only genes it lacked are added
        TreeRecords.Tree known = TreeRecords.get(level, base);
        if (known != null && (known.genes().isPresent() || genes == null)) return;
        TreeRecords.put(level, base, new TreeRecords.Tree(growing.sapling(), java.util.Optional.ofNullable(genes)));
        PlantedGenes.remove(level, growing.pos());
        if (genes == null) return;
        growing = new Growing(growing.dimension(), growing.pos(), growing.sapling(), genes, growing.time());
        RandomSource random = level.getRandom();
        int growth = growing.genes().count(Gene.G);
        int yield = growing.genes().count(Gene.Y);
        if (growth > 0) taller(level, base, growth);
        if (yield > 0) leafier(level, Trees.find(level, base).leaves(), yield, random);
    }

    /** Growth genes: a log more on top of the trunk for each, with leaves around the new top. */
    private static void taller(ServerLevel level, BlockPos base, int logs) {
        BlockState log = level.getBlockState(base);
        BlockPos top = base;
        while (level.getBlockState(top.above()).is(log.getBlock()) && top.getY() - base.getY() < 64) top = top.above();
        BlockState leaves = null;
        for (Direction direction : Direction.values()) {
            BlockState next = level.getBlockState(top.relative(direction));
            if (Trees.isTreeLeaves(next)) {
                leaves = next;
                break;
            }
        }
        for (int i = 0; i < logs; i++) {
            BlockPos next = top.above();
            BlockState there = level.getBlockState(next);
            if (!there.isAir() && !there.is(BlockTags.LEAVES)) break;
            level.setBlock(next, log, Block.UPDATE_ALL);
            top = next;
        }
        if (leaves == null) return;
        for (Direction direction : new Direction[] {Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST, Direction.UP}) {
            BlockPos at = top.relative(direction);
            if (level.getBlockState(at).isAir()) level.setBlock(at, leaves, Block.UPDATE_ALL);
        }
    }

    /** Yield genes: the canopy grows outwards, a pass for each (a quarter of the open sides of its leaves fill in). */
    private static void leafier(ServerLevel level, List<BlockPos> leaves, int passes, RandomSource random) {
        List<BlockPos> edge = new ArrayList<>(leaves);
        Set<BlockPos> placed = new HashSet<>(leaves);
        for (int pass = 0; pass < passes; pass++) {
            List<BlockPos> grown = new ArrayList<>();
            for (BlockPos at : edge) {
                BlockState leaf = level.getBlockState(at);
                if (!Trees.isTreeLeaves(leaf)) continue;
                for (Direction direction : Direction.values()) {
                    if (direction == Direction.DOWN && random.nextBoolean()) continue;
                    BlockPos next = at.relative(direction);
                    if (placed.contains(next) || !level.getBlockState(next).isAir() || random.nextFloat() >= 0.25F) continue;
                    level.setBlock(next, leaf, Block.UPDATE_ALL);
                    placed.add(next);
                    grown.add(next);
                    if (grown.size() >= 96) break;
                }
                if (grown.size() >= 96) break;
            }
            edge = grown;
        }
    }

    // ---- Felling ----

    /** The tree being felled right now (its leaves' drops take its quality and genes). */
    private record Felling(@Nullable Integer quality, @Nullable CropGenes genes) {}

    private static @Nullable Felling felling;

    // ---- Felling takes longer for a bigger tree ----

    /** Trees up to this many logs fell at the axe's own speed. */
    private static final int EASY_LOGS = 5;
    /** A tree this big (or bigger) takes as long to fell as obsidian takes to break. */
    private static final int HARDEST_LOGS = 200;

    /** The last tree each player was chopping at (looking it up is a search, so it's kept for a second). */
    private record Chopping(BlockPos pos, long time, int logs) {}

    private static final java.util.Map<Player, Chopping> CHOPPING = java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());

    /**
     * A Cookbook axe felling a tree (not sneaking) chops slower the more wood the tree has (logs, and a mangrove's roots): its own speed up to 5 logs,
     * then slower in a straight line up to 300 logs, which take as long as breaking obsidian (its hardness over the log's).
     * Runs on both sides, so the crack animation matches.
     */
    @SubscribeEvent
    public static void onBreakSpeed(net.neoforged.neoforge.event.entity.player.PlayerEvent.BreakSpeed event) {
        Player player = event.getEntity();
        BlockState state = event.getState();
        if (player.isShiftKeyDown() || !(player.getMainHandItem().getItem() instanceof CookbookAxeItem) || !Trees.isLog(state)) return;
        BlockPos pos = event.getPosition().orElse(null);
        if (pos == null) return;
        Level level = player.level();
        long now = level.getGameTime();
        Chopping last = CHOPPING.get(player);
        int logs;
        if (last != null && last.pos().equals(pos) && now - last.time() < 20) {
            logs = last.logs();
        } else {
            logs = Trees.find(level, pos).wood();
            CHOPPING.put(player, new Chopping(pos.immutable(), now, logs));
        }
        if (logs <= EASY_LOGS) return;
        float logHardness = state.getBlock().defaultDestroyTime();
        if (logHardness <= 0.0F) return;
        // How many times longer than one log: 1 at EASY_LOGS, obsidian's hardness over the log's at HARDEST_LOGS
        float hardest = net.minecraft.world.level.block.Blocks.OBSIDIAN.defaultDestroyTime() / logHardness;
        float share = Math.min(1.0F, (logs - EASY_LOGS) / (float) (HARDEST_LOGS - EASY_LOGS));
        float slower = 1.0F + (hardest - 1.0F) * share;
        if (slower > 1.0F) event.setNewSpeed(event.getNewSpeed() / slower);
    }

    /** A Cookbook axe on a log fells the whole tree (sneaking: just that log). */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onBreak(BreakBlockEvent event) {
        if (event.isCanceled() || !(event.getLevel() instanceof ServerLevel level)) return;
        Player player = event.getPlayer();
        BlockState state = event.getState();
        if (player == null || player.isShiftKeyDown() || !(player.getMainHandItem().getItem() instanceof CookbookAxeItem) || !Trees.isLog(state)) return;
        BlockPos pos = event.getPos();
        Trees.Tree tree = Trees.find(level, pos);
        if (tree.logs().size() <= 1 && tree.leaves().isEmpty()) return;
        felling = new Felling(Trees.quality(level, tree.base(), player), Trees.genesOf(level, tree.base()));
        try {
            for (BlockPos leaves : tree.leaves()) level.destroyBlock(leaves, true, player);
            for (BlockPos log : tree.logs()) {
                if (!log.equals(pos)) level.destroyBlock(log, true, player);
            }
            // A mangrove's roots come up with it
            for (BlockPos root : tree.roots()) level.destroyBlock(root, true, player);
        } finally {
            felling = null;
        }
        TreeRecords.remove(level, tree.base());
        Skills.award(player, Skill.ARBORIST, Math.min(10, 1 + tree.wood() / 4));
    }

    // ---- Leaves' drops ----

    /** One in this many vanilla leaves drops a sapling of one of our trees that grows where that tree does. */
    private static final int NEW_SAPLING_CHANCE = 150;

    /** Our trees' saplings, from the vanilla leaves of trees like them: oak, birch, spruce, acacia and jungle. */
    private static void newSapling(BlockDropsEvent event, ServerLevel level) {
        BlockState state = event.getState();
        if (!Trees.isTreeLeaves(state) || level.getRandom().nextInt(NEW_SAPLING_CHANCE) != 0) return;
        // Only for a player who has found the mod (the cookbook, or one of its tools): who broke them, or for leaves
        // decaying, the nearest player
        net.minecraft.world.entity.Entity who = event.getBreaker() != null ? event.getBreaker()
                : level.getNearestPlayer(event.getPos().getX() + 0.5, event.getPos().getY() + 0.5, event.getPos().getZ() + 0.5, 32.0, false);
        if (!com.mowmaster.projectcookbook.Hud.Discovery.foundBy(who)) return;
        List<com.mowmaster.projectcookbook.Registry.PCTrees.Tree> kin;
        if (state.is(net.minecraft.world.level.block.Blocks.OAK_LEAVES) || state.is(net.minecraft.world.level.block.Blocks.DARK_OAK_LEAVES)) {
            kin = List.of(com.mowmaster.projectcookbook.Registry.PCTrees.HICKORY, com.mowmaster.projectcookbook.Registry.PCTrees.APPLE,
                    com.mowmaster.projectcookbook.Registry.PCTrees.PECAN, com.mowmaster.projectcookbook.Registry.PCTrees.CHESTNUT);
        } else if (state.is(net.minecraft.world.level.block.Blocks.BIRCH_LEAVES)) {
            kin = List.of(com.mowmaster.projectcookbook.Registry.PCTrees.ALDER, com.mowmaster.projectcookbook.Registry.PCTrees.MAPLE);
        } else if (state.is(net.minecraft.world.level.block.Blocks.SPRUCE_LEAVES)) {
            kin = List.of(com.mowmaster.projectcookbook.Registry.PCTrees.JUNIPER, com.mowmaster.projectcookbook.Registry.PCTrees.MAPLE);
        } else if (state.is(net.minecraft.world.level.block.Blocks.ACACIA_LEAVES)) {
            kin = List.of(com.mowmaster.projectcookbook.Registry.PCTrees.MESQUITE);
        } else if (state.is(net.minecraft.world.level.block.Blocks.JUNGLE_LEAVES)) {
            kin = List.of(com.mowmaster.projectcookbook.Registry.PCTrees.MULBERRY);
        } else {
            return;
        }
        ItemStack sapling = new ItemStack(kin.get(level.getRandom().nextInt(kin.size())).sapling().get());
        BlockPos pos = event.getPos();
        ItemEntity entity = new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, sapling);
        entity.setDefaultPickUpDelay();
        event.getDrops().add(entity);
    }

    /** Leaves drop their fruit with the tree's quality (from its soil), and their saplings with its genes. */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onLeavesDrop(BlockDropsEvent event) {
        if (event.isCanceled() || !event.getState().is(BlockTags.LEAVES)) return;
        ServerLevel level = event.getLevel();
        newSapling(event, level);
        if (event.getDrops().isEmpty()) return;
        Integer quality;
        CropGenes genes;
        if (felling != null) {
            quality = felling.quality();
            genes = felling.genes();
        } else {
            BlockPos base = Trees.baseOfLeaves(level, event.getPos());
            if (base == null) return;
            Player player = event.getBreaker() instanceof Player breaker ? breaker : null;
            quality = Trees.quality(level, base, player);
            genes = Trees.genesOf(level, base);
        }
        if (quality == null && genes == null) return;
        for (ItemEntity drop : event.getDrops()) {
            ItemStack stack = drop.getItem();
            if (genes != null && stack.getItem() instanceof BlockItem blockItem && blockItem.getBlock() instanceof SaplingBlock) {
                ItemStack sapling = stack.copy();
                sapling.set(PCDataComponents.SEED_GENES.get(), genes);
                drop.setItem(sapling);
            } else if (quality != null && stack.is(Tags.Items.FOODS)) {
                drop.setItem(QualityHelper.withLevel(stack.copy(), quality));
            }
        }
    }
}
