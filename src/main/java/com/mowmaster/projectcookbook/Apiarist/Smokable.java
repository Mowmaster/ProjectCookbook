package com.mowmaster.projectcookbook.Apiarist;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/**
 * Blocks a smoker smokes besides hives: an apiary, which smokes the hive it serves. And campfire smoke, which rises
 * through a hive's apiaries.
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

    /**
     * Whether a campfire smokes a hive: one under it (as vanilla), or under the bottom of the apiaries stacked under it
     * (their smoke rises through them).
     */
    public static boolean campfireSmoked(Level level, BlockPos hive) {
        BlockPos bottom = hive;
        for (int i = 0; i < ApiaryBlock.MAX_STACK && level.getBlockState(bottom.below()).getBlock() instanceof ApiaryBlock; i++) bottom = bottom.below();
        return net.minecraft.world.level.block.CampfireBlock.isSmokeyPos(level, bottom);
    }
}
