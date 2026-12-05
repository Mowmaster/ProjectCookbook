package com.mowmaster.projectcookbook.Farming;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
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

/**
 * The genes of plants (GenePlant) planted in the world from seeds that have genes (crop blocks have no block entity, so
 * they're kept per chunk: a chunk attachment, PCAttachments.CROP_GENES; server only, saved with the chunk). Each entry
 * remembers which crop it's for, so it's ignored (and cleared) once something else is there. Crops from seeds without
 * genes have no entry and grow as plain crops.
 */
public final class PlantedGenes {
    private record Entry(long pos, Block crop, CropGenes genes) {
        static final Codec<Entry> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.LONG.fieldOf("pos").forGetter(Entry::pos),
                BuiltInRegistries.BLOCK.byNameCodec().fieldOf("crop").forGetter(Entry::crop),
                CropGenes.CODEC.fieldOf("genes").forGetter(Entry::genes)
        ).apply(instance, Entry::new));
    }

    /** One chunk's planted crops' genes. */
    public static class ChunkGenes {
        public static final Codec<ChunkGenes> CODEC = Entry.CODEC.listOf().xmap(ChunkGenes::new, ChunkGenes::entries);

        private final Map<Long, Entry> entries = new HashMap<>();

        public ChunkGenes() {
        }

        private ChunkGenes(List<Entry> list) {
            for (Entry entry : list) entries.put(entry.pos(), entry);
        }

        private List<Entry> entries() {
            return new ArrayList<>(entries.values());
        }
    }

    private PlantedGenes() {}

    /** Whether the block at a position is still the plant an entry was made for (a glow berry vine's head or body). */
    private static boolean stillThere(Level level, BlockPos pos, Block plant) {
        GenePlant there = GenePlant.of(level.getBlockState(pos));
        return there != null && there.block() == plant;
    }

    /** The genes of the plant at a position, if it was planted from a seed with genes (and is still that plant). */
    public static @Nullable CropGenes get(Level level, BlockPos pos) {
        Entry entry = level.getChunkAt(pos).getData(PCAttachments.CROP_GENES).entries.get(pos.asLong());
        return entry != null && stillThere(level, pos, entry.crop()) ? entry.genes() : null;
    }

    /** The genes stored for a position, whatever is there now (a sapling's, as it turns into a tree). */
    public static @Nullable CropGenes stored(Level level, BlockPos pos) {
        Entry entry = level.getChunkAt(pos).getData(PCAttachments.CROP_GENES).entries.get(pos.asLong());
        return entry == null ? null : entry.genes();
    }

    /** As get, and for vines (glow berries, hops), the genes of the vine they grew from (along the vine to where it was planted). */
    public static @Nullable CropGenes find(Level level, BlockPos pos) {
        GenePlant plant = GenePlant.of(level.getBlockState(pos));
        if (plant == null) return null;
        BlockPos at = pos;
        for (int i = 0; i < 32 && plant.equals(GenePlant.of(level.getBlockState(at))); i++) {
            CropGenes genes = get(level, at);
            if (genes != null || !(plant instanceof GenePlant.Vine vine)) return genes;
            at = at.relative(vine.toRoot());
        }
        return null;
    }

    public static void put(Level level, BlockPos pos, GenePlant plant, CropGenes genes) {
        LevelChunk chunk = level.getChunkAt(pos);
        chunk.getData(PCAttachments.CROP_GENES).entries.put(pos.asLong(), new Entry(pos.asLong(), plant.block(), genes));
        chunk.markUnsaved();
    }

    public static void remove(Level level, BlockPos pos) {
        LevelChunk chunk = level.getChunkAt(pos);
        if (chunk.getData(PCAttachments.CROP_GENES).entries.remove(pos.asLong()) != null) chunk.markUnsaved();
    }

    /**
     * Clears entries whose crop is gone (the once-a-minute pass). A sapling that has grown into a tree (a log where it
     * was) is left for saplingsGrown to pick up.
     */
    public static void prune(Level level, LevelChunk chunk) {
        ChunkGenes genes = chunk.getData(PCAttachments.CROP_GENES);
        if (genes.entries.values().removeIf(entry -> !stillThere(level, BlockPos.of(entry.pos()), entry.crop()) && !grewIntoTree(level, entry))) chunk.markUnsaved();
    }

    private static boolean grewIntoTree(Level level, Entry entry) {
        return entry.crop() instanceof net.minecraft.world.level.block.SaplingBlock && level.getBlockState(BlockPos.of(entry.pos())).is(net.minecraft.tags.BlockTags.LOGS);
    }

    /** A sapling with genes that has grown into a tree. */
    public record GrownSapling(BlockPos pos, Block sapling, CropGenes genes) {}

    /** The saplings in a chunk that have grown into trees since they were planted (their entries are taken out). */
    public static List<GrownSapling> saplingsGrown(Level level, LevelChunk chunk) {
        ChunkGenes genes = chunk.getData(PCAttachments.CROP_GENES);
        List<GrownSapling> grown = new ArrayList<>();
        genes.entries.values().removeIf(entry -> {
            if (!grewIntoTree(level, entry)) return false;
            grown.add(new GrownSapling(BlockPos.of(entry.pos()), entry.crop(), entry.genes()));
            return true;
        });
        if (!grown.isEmpty()) chunk.markUnsaved();
        return grown;
    }
}
