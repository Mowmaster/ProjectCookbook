package com.mowmaster.projectcookbook.Cooking;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/** A block entity with a burner on top (stoves, oven/warmers), for the shared interactions and the renderer. */
public interface CooktopHolder {
    Cooktop cooktop();

    /** Whether a pan or pot can go on it (a poor stove with an oven on top can't take one). */
    boolean cooktopUsable();

    /** How hot the burner is. */
    Heat burnerHeat();

    /** Saves and tells clients. */
    void changed();

    @Nullable Level getLevel();

    BlockPos getBlockPos();
}
