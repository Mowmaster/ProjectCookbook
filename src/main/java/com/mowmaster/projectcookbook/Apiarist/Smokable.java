package com.mowmaster.projectcookbook.Apiarist;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/**
 * Blocks a smoker smokes besides hives: an apiary, which smokes the hive it serves.
 */
public final class Smokable {
    private Smokable() {}

    public static boolean is(Level level, BlockPos pos) {
        return level.getBlockState(pos).getBlock() instanceof ApiaryBlock && ApiaryBlock.hiveAbove(level, pos) != null;
    }

    /** The hive a smoked block stands for (a hive is itself; an apiary, the hive above it). */
    public static BlockPos hiveFor(Level level, BlockPos pos) {
        if (level.getBlockState(pos).getBlock() instanceof ApiaryBlock) {
            BlockPos hive = ApiaryBlock.hiveAbove(level, pos);
            if (hive != null) return hive;
        }
        return pos;
    }
}
