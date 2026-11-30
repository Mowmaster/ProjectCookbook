package com.mowmaster.projectcookbook.Husbandry;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/**
 * Only for MowLib guide scenes, which can place blocks but not mobs: an invisible block whose block entity
 * (GuideAnimalBlockEntity) shows an animal standing on it. No item, not in any creative tab. In a scene:
 * {"type": "show", "pos": [2, 1, 2], "state": "projectcookbook:guide_animal", "data": {"mob": {"type": "minecraft:cow"}}}
 */
public class GuideAnimalBlock extends BaseEntityBlock {
    public GuideAnimalBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new GuideAnimalBlockEntity(pos, state);
    }
}
