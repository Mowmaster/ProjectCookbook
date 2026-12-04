package com.mowmaster.projectcookbook.Farming;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;

import java.util.function.Supplier;

/**
 * Seeds for crops whose fruit is normally what's planted (carrots, potatoes, sweet berries, glow berries), crafted from
 * the crop. Plants the crop on top of what it's used on, or for hanging plants (glow berry vines) under it.
 */
public class PlantSeedItem extends Item {
    private final Supplier<Block> plant;
    private final boolean hanging;

    public PlantSeedItem(Supplier<Block> plant, boolean hanging, Properties properties) {
        super(properties);
        this.plant = plant;
        this.hanging = hanging;
    }

    public Block plant() {
        return plant.get();
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (context.getClickedFace() != (hanging ? Direction.DOWN : Direction.UP)) return InteractionResult.PASS;
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos().relative(context.getClickedFace());
        BlockState state = plant.get().defaultBlockState();
        if (!level.getBlockState(pos).canBeReplaced() || !state.canSurvive(level, pos)) return InteractionResult.FAIL;
        if (!level.isClientSide()) {
            Player player = context.getPlayer();
            level.setBlock(pos, state, Block.UPDATE_ALL);
            level.gameEvent(player, GameEvent.BLOCK_PLACE, pos);
            level.playSound(null, pos, SoundEvents.CROP_PLANTED, SoundSource.BLOCKS, 1.0F, 1.0F);
            context.getItemInHand().consume(1, player);
        }
        return InteractionResult.SUCCESS;
    }
}
