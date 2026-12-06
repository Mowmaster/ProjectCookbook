package com.mowmaster.projectcookbook.Aquaculture;

import net.minecraft.world.level.block.IronBarsBlock;

/**
 * A fish net: hung like a glass pane or iron bars (joining up with its neighbours, and waterlogged in water), it lets
 * water through but not fish, so nets pen in a fish farm in a lake or the sea.
 */
public class FishNetBlock extends IronBarsBlock {
    public FishNetBlock(Properties properties) {
        super(properties);
    }
}
