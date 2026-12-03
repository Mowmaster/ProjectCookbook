package com.mowmaster.projectcookbook.Farming;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Every tracked block of soil in a chunk (a chunk attachment, PCAttachments.SOIL; server only, saved with the chunk).
 * Soil not in it is fresh (SoilData.FRESH).
 */
public class SoilMap {
    private record Entry(long pos, SoilData soil) {
        static final Codec<Entry> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.LONG.fieldOf("pos").forGetter(Entry::pos),
                SoilData.CODEC.fieldOf("soil").forGetter(Entry::soil)
        ).apply(instance, Entry::new));
    }

    public static final Codec<SoilMap> CODEC = Entry.CODEC.listOf().xmap(SoilMap::new, SoilMap::entries);

    private final Map<Long, SoilData> soil = new HashMap<>();

    public SoilMap() {
    }

    private SoilMap(List<Entry> entries) {
        for (Entry entry : entries) soil.put(entry.pos(), entry.soil());
    }

    private List<Entry> entries() {
        List<Entry> entries = new ArrayList<>();
        soil.forEach((pos, data) -> entries.add(new Entry(pos, data)));
        return entries;
    }

    public SoilData get(BlockPos pos) {
        return soil.getOrDefault(pos.asLong(), SoilData.FRESH);
    }

    public void put(BlockPos pos, SoilData data) {
        soil.put(pos.asLong(), data);
    }
}
