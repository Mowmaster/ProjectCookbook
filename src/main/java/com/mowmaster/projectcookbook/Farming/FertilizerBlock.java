package com.mowmaster.projectcookbook.Farming;

import com.mowmaster.projectcookbook.Quality.QualityTier;
import com.mowmaster.projectcookbook.Skills.Skill;
import com.mowmaster.projectcookbook.Skills.Skills;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.TriState;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BambooSaplingBlock;
import net.minecraft.world.level.block.BambooStalkBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CactusBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.KelpBlock;
import net.minecraft.world.level.block.KelpPlantBlock;
import net.minecraft.world.level.block.StemBlock;
import net.minecraft.world.level.block.SugarCaneBlock;
import net.minecraft.world.level.block.VegetationBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/**
 * Fertilizer block (compost and dirt): rich ground that plants which don't grow on farmland can be planted on, needing
 * nothing else (no water for sugar cane, no soul sand for nether wart): sweet berries, sugar cane, kelp, nether wart,
 * cactus, bamboo, saplings, flowers... Glow berry vines can hang from it. What grows on it (or hangs from it) is
 * harvested at Fine quality (as far as the harvester's Farming skill allows). Crops still need farmland.
 */
public class FertilizerBlock extends Block {
    /** The quality of harvests from plants on it: Fine, 3 stars. */
    public static final int QUALITY = QualityTier.FINE.lastLevel();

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

    /**
     * Whether the plant at a position grows from a fertilizer block: the block under its stem (sugar cane, cactus, bamboo
     * and kelp are followed down to their base), or for glow berry vines, the block they hang from.
     */
    public static boolean grownOnFertilizer(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        boolean vine = state.is(Blocks.CAVE_VINES) || state.is(Blocks.CAVE_VINES_PLANT);
        BlockPos at = pos;
        for (int i = 0; i < 32; i++) {
            BlockPos next = vine ? at.above() : at.below();
            BlockState nextState = level.getBlockState(next);
            if (nextState.getBlock() instanceof FertilizerBlock) return true;
            if (!sameStem(state, nextState)) return false;
            at = next;
        }
        return false;
    }

    private static boolean sameStem(BlockState plant, BlockState other) {
        if (plant.getBlock() == other.getBlock()) return true;
        if ((plant.is(Blocks.CAVE_VINES) || plant.is(Blocks.CAVE_VINES_PLANT)) && (other.is(Blocks.CAVE_VINES) || other.is(Blocks.CAVE_VINES_PLANT))) return true;
        if ((plant.is(Blocks.KELP) || plant.is(Blocks.KELP_PLANT)) && (other.is(Blocks.KELP) || other.is(Blocks.KELP_PLANT))) return true;
        return (plant.is(Blocks.BAMBOO) || plant.is(Blocks.BAMBOO_SAPLING)) && (other.is(Blocks.BAMBOO) || other.is(Blocks.BAMBOO_SAPLING));
    }

    /** The quality a harvest from fertilizer gives this player (or no one: Poor 3 stars at best). */
    public static int quality(@Nullable Player player) {
        return Math.min(QUALITY, player != null ? Skills.qualityCap(player, Skill.FARMING) : SoilData.DEFAULT_TILTH);
    }
}
