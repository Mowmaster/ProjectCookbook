package com.mowmaster.projectcookbook.Arborist;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.mowmaster.projectcookbook.Farming.CropGenes;
import com.mowmaster.projectcookbook.Registry.PCAttachments;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Trees grown from saplings, by the position of their trunk's base (a chunk attachment, PCAttachments.TREES; server
 * only, saved with the chunk): the sapling each grew from, and its genes if the sapling had any. Wild trees have no
 * record. A record is dropped once its trunk is gone.
 */
public final class TreeRecords {
    public record Tree(Block sapling, Optional<CropGenes> genes) {
        static final Codec<Tree> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                BuiltInRegistries.BLOCK.byNameCodec().fieldOf("sapling").forGetter(Tree::sapling),
                CropGenes.CODEC.optionalFieldOf("genes").forGetter(Tree::genes)
        ).apply(instance, Tree::new));
    }

    private record Entry(long pos, Tree tree) {
        static final Codec<Entry> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.LONG.fieldOf("pos").forGetter(Entry::pos),
                Tree.CODEC.fieldOf("tree").forGetter(Entry::tree)
        ).apply(instance, Entry::new));
    }

    /** One chunk's trees. */
    public static class ChunkTrees {
        public static final Codec<ChunkTrees> CODEC = Entry.CODEC.listOf().xmap(ChunkTrees::new, ChunkTrees::entries);

        private final Map<Long, Tree> trees = new HashMap<>();

        public ChunkTrees() {
        }

        private ChunkTrees(List<Entry> list) {
            for (Entry entry : list) trees.put(entry.pos(), entry.tree());
        }

        private List<Entry> entries() {
            List<Entry> list = new ArrayList<>();
            trees.forEach((pos, tree) -> list.add(new Entry(pos, tree)));
            return list;
        }
    }

    private TreeRecords() {}

    public static void put(Level level, BlockPos base, Tree tree) {
        LevelChunk chunk = level.getChunkAt(base);
        chunk.getData(PCAttachments.TREES).trees.put(base.asLong(), tree);
        chunk.markUnsaved();
    }

    /** The tree whose trunk's base is here (or beside it: the four trunks of a big tree), or null. */
    public static @Nullable Tree get(Level level, BlockPos base) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                BlockPos at = base.offset(dx, 0, dz);
                Tree tree = level.getChunkAt(at).getData(PCAttachments.TREES).trees.get(at.asLong());
                if (tree != null) return tree;
            }
        }
        return null;
    }

    public static void remove(Level level, BlockPos base) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                BlockPos at = base.offset(dx, 0, dz);
                LevelChunk chunk = level.getChunkAt(at);
                if (chunk.getData(PCAttachments.TREES).trees.remove(at.asLong()) != null) chunk.markUnsaved();
            }
        }
    }

    /** Drops records whose trunk is gone (the once-a-minute pass). */
    public static void prune(Level level, LevelChunk chunk) {
        if (chunk.getData(PCAttachments.TREES).trees.keySet().removeIf(pos -> !Trees.isLog(level.getBlockState(BlockPos.of(pos))))) chunk.markUnsaved();
    }
}
