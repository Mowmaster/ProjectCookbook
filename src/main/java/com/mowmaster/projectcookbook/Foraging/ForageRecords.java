package com.mowmaster.projectcookbook.Foraging;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.mowmaster.projectcookbook.Registry.PCAttachments;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Wild plants cut with a knife, and when each will have regrown (game time), kept per chunk (PCAttachments.FORAGED;
 * saved with the chunk and synced to players, so the knife can show how long is left).
 */
public final class ForageRecords {
    private ForageRecords() {}

    private record Entry(long pos, long readyAt) {
        static final Codec<Entry> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.LONG.fieldOf("pos").forGetter(Entry::pos),
                Codec.LONG.fieldOf("ready_at").forGetter(Entry::readyAt)
        ).apply(instance, Entry::new));
    }

    /** A chunk's cut plants. */
    public static final class ChunkForage {
        public static final Codec<ChunkForage> CODEC = Entry.CODEC.listOf().xmap(ChunkForage::new, ChunkForage::entries);
        private final Map<Long, Long> readyAt = new HashMap<>();

        public ChunkForage() {
        }

        private ChunkForage(List<Entry> entries) {
            for (Entry entry : entries) readyAt.put(entry.pos(), entry.readyAt());
        }

        private List<Entry> entries() {
            List<Entry> entries = new ArrayList<>();
            for (var entry : readyAt.entrySet()) entries.add(new Entry(entry.getKey(), entry.getValue()));
            return entries;
        }
    }

    /** Game time a plant here has regrown by (0: it hasn't been cut). */
    public static long readyAt(Level level, BlockPos pos) {
        return level.getChunkAt(pos).getData(PCAttachments.FORAGED).readyAt.getOrDefault(pos.asLong(), 0L);
    }

    /** Whether it can be cut now. */
    public static boolean ready(Level level, BlockPos pos) {
        return level.getGameTime() >= readyAt(level, pos);
    }

    /** Ticks until it has regrown (0 if it's ready). */
    public static long ticksLeft(Level level, BlockPos pos) {
        return Math.max(0, readyAt(level, pos) - level.getGameTime());
    }

    /** Cut: it regrows in this many ticks. Old records in the chunk that have regrown are dropped. */
    public static void cut(Level level, BlockPos pos, int regrowTicks) {
        LevelChunk chunk = level.getChunkAt(pos);
        ChunkForage forage = chunk.getData(PCAttachments.FORAGED);
        long now = level.getGameTime();
        forage.readyAt.values().removeIf(ready -> ready <= now);
        forage.readyAt.put(pos.asLong(), now + regrowTicks);
        chunk.markUnsaved();
        chunk.syncData(PCAttachments.FORAGED);
    }

    /** The plant is gone (broken): forget it. */
    public static void forget(Level level, BlockPos pos) {
        LevelChunk chunk = level.getChunkAt(pos);
        if (chunk.getData(PCAttachments.FORAGED).readyAt.remove(pos.asLong()) != null) {
            chunk.markUnsaved();
            chunk.syncData(PCAttachments.FORAGED);
        }
    }
}
