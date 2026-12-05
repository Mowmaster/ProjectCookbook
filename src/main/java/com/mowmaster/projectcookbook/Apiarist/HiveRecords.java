package com.mowmaster.projectcookbook.Apiarist;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.mowmaster.projectcookbook.Registry.PCAttachments;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * What we remember about each beehive (any hive, vanilla or ours), kept per chunk (PCAttachments.HIVES; server only,
 * saved with the chunk): the flowers its bees have brought nectar from lately, how well cared for its tagged bees are,
 * and until when it's smoked (a smoker).
 */
public final class HiveRecords {
    private HiveRecords() {}

    /** Recent nectar trips remembered per hive (the oldest is forgotten first). */
    public static final int TRIPS = 20;

    public static final class Hive {
        private final List<Identifier> trips = new ArrayList<>();
        /** Care quality of the tagged bees on recent trips home. */
        private final List<Integer> care = new ArrayList<>();
        private long smokedUntil;

        public List<Integer> care() {
            return care;
        }

        void addCare(int quality) {
            care.add(quality);
            while (care.size() > TRIPS) care.removeFirst();
        }

        public List<Identifier> trips() {
            return trips;
        }

        public long smokedUntil() {
            return smokedUntil;
        }

        void addTrip(Identifier flower) {
            trips.add(flower);
            while (trips.size() > TRIPS) trips.removeFirst();
        }
    }

    private record Entry(long pos, List<Identifier> trips, List<Integer> care, long smokedUntil) {
        static final Codec<Entry> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.LONG.fieldOf("pos").forGetter(Entry::pos),
                Identifier.CODEC.listOf().optionalFieldOf("trips", List.of()).forGetter(Entry::trips),
                Codec.INT.listOf().optionalFieldOf("care", List.of()).forGetter(Entry::care),
                Codec.LONG.optionalFieldOf("smoked_until", 0L).forGetter(Entry::smokedUntil)
        ).apply(instance, Entry::new));
    }

    /** A chunk's hives. */
    public static final class ChunkHives {
        public static final Codec<ChunkHives> CODEC = Entry.CODEC.listOf().xmap(ChunkHives::new, ChunkHives::entries);
        private final Map<Long, Hive> hives = new HashMap<>();

        public ChunkHives() {
        }

        private ChunkHives(List<Entry> entries) {
            for (Entry entry : entries) {
                Hive hive = new Hive();
                hive.trips.addAll(entry.trips());
                hive.care.addAll(entry.care());
                hive.smokedUntil = entry.smokedUntil();
                hives.put(entry.pos(), hive);
            }
        }

        private List<Entry> entries() {
            List<Entry> list = new ArrayList<>();
            hives.forEach((pos, hive) -> list.add(new Entry(pos, List.copyOf(hive.trips), List.copyOf(hive.care), hive.smokedUntil)));
            return list;
        }
    }

    public static @Nullable Hive get(Level level, BlockPos pos) {
        return level.getChunkAt(pos).getData(PCAttachments.HIVES).hives.get(pos.asLong());
    }

    private static Hive getOrCreate(Level level, BlockPos pos) {
        LevelChunk chunk = level.getChunkAt(pos);
        chunk.markUnsaved();
        return chunk.getData(PCAttachments.HIVES).hives.computeIfAbsent(pos.asLong(), key -> new Hive());
    }

    /** A bee came home with nectar from this flower. */
    public static void addTrip(Level level, BlockPos hive, Identifier flower) {
        getOrCreate(level, hive).addTrip(flower);
    }

    /** A tagged bee came home: its care quality counts towards the hive's honey. */
    public static void addCare(Level level, BlockPos hive, int quality) {
        getOrCreate(level, hive).addCare(quality);
    }

    /** The average care quality of the tagged bees coming home lately, or -1 if none are tagged. */
    public static float averageCare(Level level, BlockPos pos) {
        Hive hive = get(level, pos);
        if (hive == null || hive.care.isEmpty()) return -1;
        float sum = 0;
        for (int quality : hive.care) sum += quality;
        return sum / hive.care.size();
    }

    /** Smoked (a smoker) until this game time. */
    public static void smoke(Level level, BlockPos hive, long until) {
        Hive record = getOrCreate(level, hive);
        record.smokedUntil = Math.max(record.smokedUntil, until);
    }

    public static boolean isSmokedBySmoker(Level level, BlockPos hive) {
        Hive record = get(level, hive);
        return record != null && record.smokedUntil > level.getGameTime();
    }

    /** Forgets a hive (it was broken). */
    public static void remove(Level level, BlockPos pos) {
        LevelChunk chunk = level.getChunkAt(pos);
        if (chunk.getData(PCAttachments.HIVES).hives.remove(pos.asLong()) != null) chunk.markUnsaved();
    }

    /**
     * The flower its honey is from: one kind making up most (60%) of at least 6 recent trips. Null for wildflower honey
     * (mixed flowers, or too few trips to tell).
     */
    public static @Nullable Identifier dominantFlower(Level level, BlockPos pos) {
        Hive hive = get(level, pos);
        if (hive == null || hive.trips.size() < 6) return null;
        Map<Identifier, Integer> counts = new HashMap<>();
        for (Identifier flower : hive.trips) counts.merge(flower, 1, Integer::sum);
        Identifier best = null;
        int most = 0;
        for (Map.Entry<Identifier, Integer> entry : counts.entrySet()) {
            if (entry.getValue() > most) {
                best = entry.getKey();
                most = entry.getValue();
            }
        }
        return most * 10 >= hive.trips.size() * 6 ? best : null;
    }
}
