package com.mowmaster.projectcookbook.Smoking;

import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

/**
 * Smoke where something hangs: how hot it is (smoke blocks and smoke-logged blocks hold that), and what it tastes of,
 * from the firebox that put it there (server side: fireboxes record which smoke is theirs here).
 */
public final class Smoke {
    private Smoke() {}

    /** Smoke at a place: its heat, and the wood chips flavouring it (empty: plain smoke). */
    public record At(SmokeHeat heat, Map<Identifier, Integer> woods) {}

    /** Smoke position -> the firebox that made it, per dimension. */
    private static final Map<ResourceKey<Level>, Long2LongOpenHashMap> SOURCES = new HashMap<>();

    static void claim(Level level, long smoke, BlockPos firebox) {
        SOURCES.computeIfAbsent(level.dimension(), key -> new Long2LongOpenHashMap()).put(smoke, firebox.asLong());
    }

    static void release(Level level, long smoke, BlockPos firebox) {
        Long2LongOpenHashMap map = SOURCES.get(level.dimension());
        if (map != null && map.containsKey(smoke) && map.get(smoke) == firebox.asLong()) map.remove(smoke);
    }

    public static @Nullable SmokeHeat heat(BlockState state) {
        if (state.getBlock() instanceof SmokeBlock) return state.getValue(SmokeBlock.HEAT);
        return SmokeLoggable.heat(state);
    }

    /** The smoke at a place, or null if there's none. */
    public static @Nullable At at(Level level, BlockPos pos) {
        SmokeHeat heat = heat(level.getBlockState(pos));
        if (heat == null) return null;
        Map<Identifier, Integer> woods = Map.of();
        Long2LongOpenHashMap map = SOURCES.get(level.dimension());
        if (map != null && map.containsKey(pos.asLong())) {
            BlockPos source = BlockPos.of(map.get(pos.asLong()));
            if (level.isLoaded(source) && level.getBlockEntity(source) instanceof SmokerFireboxBlockEntity firebox) woods = firebox.woods();
        }
        return new At(heat, woods);
    }
}
