package com.mowmaster.projectcookbook.Clicks;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * A block things are taken out of with a left-click (as everywhere in MowLib mods: right-click puts in, left-click takes
 * out). LeftClickEvents asks it, after any other left-click use of the block (a measuring scoop, an axe splitting logs).
 */
public interface LeftClickTakes {
    /**
     * Whether a left-click here takes something out (or says why it can't yet). Asked on both sides: true stops the block
     * being mined, so keep it to what the client knows (synced block entity data, block state).
     */
    boolean canTake(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit);

    /** Takes it out (server). Sneaking may take more. */
    void take(BlockState state, ServerLevel level, BlockPos pos, Player player, BlockHitResult hit);
}
