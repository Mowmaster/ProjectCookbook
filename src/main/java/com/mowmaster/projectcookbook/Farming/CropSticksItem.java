package com.mowmaster.projectcookbook.Farming;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Crop sticks or breeder sticks. Placed on farmland, or on a crop or sweet berry bush already growing there: the
 * sticks go around it, keeping its age and genes (or giving it random ones if it has none).
 */
public class CropSticksItem extends BlockItem {
    public CropSticksItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockState state = level.getBlockState(pos);
        GenePlant plant = GenePlant.of(state);
        if (plant != null && plant.ageOf(state) >= 0 && Soil.isFarmland(level.getBlockState(pos.below()))) {
            if (!level.isClientSide()) {
                int age = plant.ageOf(state);
                CropGenes planted = PlantedGenes.get(level, pos);
                level.setBlock(pos, getBlock().defaultBlockState(), Block.UPDATE_ALL);
                if (level.getBlockEntity(pos) instanceof CropSticksBlockEntity sticks) sticks.plant(plant, planted != null ? planted : CropGenes.wild(level.getRandom()), age);
                level.playSound(null, pos, SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 1.0F, 1.0F);
                context.getItemInHand().consume(1, context.getPlayer());
            }
            return InteractionResult.SUCCESS;
        }
        return super.useOn(context);
    }
}
