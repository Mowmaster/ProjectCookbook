package com.mowmaster.projectcookbook.Farming;

import com.mowmaster.projectcookbook.Quality.QualityTier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.TriState;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BambooSaplingBlock;
import net.minecraft.world.level.block.BambooStalkBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CactusBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.KelpBlock;
import net.minecraft.world.level.block.KelpPlantBlock;
import net.minecraft.world.level.block.StemBlock;
import net.minecraft.world.level.block.SugarCaneBlock;
import net.minecraft.world.level.block.VegetationBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Fertilizer block (compost and dirt): rich ground for plants that don't grow on farmland, needing nothing else (no
 * water next to sugar cane, no soul sand for nether wart): sweet berries, sugar cane, kelp, nether wart, cactus,
 * bamboo, saplings, flowers... Glow berry vines can hang from it. It's soil like advanced farmland (Soil): it has
 * nutrients and water, which what grows on it (or hangs from it) uses up, and which set the quality of the harvest (up
 * to Fine 3 stars). Compost, watering cans and rain feed it as they do farmland. Crops still need farmland.
 */
public class FertilizerBlock extends Block {
    /** The best quality it lets a harvest be (its tilth): Fine, 3 stars. */
    public static final int TILTH = QualityTier.FINE.lastLevel();

    public FertilizerBlock(Properties properties) {
        super(properties);
    }

    /** Plants it holds up: anything that grows from the ground but crops (and melon or pumpkin stems). */
    public static boolean supports(BlockState plant) {
        Block block = plant.getBlock();
        if (block instanceof CropBlock || block instanceof StemBlock) return false;
        return block instanceof VegetationBlock || block instanceof SugarCaneBlock || block instanceof KelpBlock || block instanceof KelpPlantBlock
                || block instanceof CactusBlock || block instanceof BambooStalkBlock || block instanceof BambooSaplingBlock;
    }

    @Override
    public TriState canSustainPlant(BlockState state, BlockGetter level, BlockPos soilPosition, Direction facing, BlockState plant) {
        return facing == Direction.UP && supports(plant) ? TriState.TRUE : TriState.DEFAULT;
    }

    /** Placed: fresh soil, as freshly tilled farmland (or what it had, if it was here before). */
    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (!level.isClientSide() && !oldState.is(this)) Soil.till(level, pos, TILTH);
    }

    /** Removed: its soil goes with it. */
    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
        if (!(level.getBlockState(pos).getBlock() instanceof FertilizerBlock)) Soil.clear(level, pos);
    }
}
