package com.mowmaster.projectcookbook.Apiarist;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/**
 * Blocks a smoker smokes besides hives (an apiary, which smokes the hive it serves). For now only hives; the apiary
 * comes next.
 */
public final class Smokable {
    private Smokable() {}

    public static boolean is(Level level, BlockPos pos) {
        return false;
    }

    /** The hive a smoked block stands for (a hive is itself). */
    public static BlockPos hiveFor(Level level, BlockPos pos) {
        return pos;
    }
}
