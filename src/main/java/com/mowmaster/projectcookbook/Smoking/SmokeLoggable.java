package com.mowmaster.projectcookbook.Smoking;

import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import org.jspecify.annotations.Nullable;

/**
 * A block that can stand in smoke, as some blocks stand in water: smoke from a smoker firebox spreads through it, and
 * it holds the smoke's heat (SMOKE: 0 for none, else 1 + the SmokeHeat). A block implementing this adds SMOKE to its
 * states, with 0 the default. Hanging meat and racks smoke what they hold this way.
 */
public interface SmokeLoggable {
    IntegerProperty SMOKE = IntegerProperty.create("smoke", 0, 4);

    static @Nullable SmokeHeat heat(BlockState state) {
        if (!(state.getBlock() instanceof SmokeLoggable) || !state.hasProperty(SMOKE)) return null;
        int smoke = state.getValue(SMOKE);
        return smoke == 0 ? null : SmokeHeat.values()[smoke - 1];
    }

    static BlockState withSmoke(BlockState state, @Nullable SmokeHeat heat) {
        return state.hasProperty(SMOKE) ? state.setValue(SMOKE, heat == null ? 0 : heat.ordinal() + 1) : state;
    }
}
