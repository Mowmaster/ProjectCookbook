package com.mowmaster.projectcookbook.Cooking;

import com.mowmaster.mowlib.tint.IColorableBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * The fine (syn gas) and exquisite (bottled lightning) stoves: right-click the front empty-handed to turn the dial
 * (off, High, Medium, Low). Fuel goes in by hand or hopper; one oven/warmer fits on each side. The body can be dyed
 * (MowLib tinting: model tintindex 0; colours kept by StoveBlockEntity).
 */
public class DialStoveBlock extends StoveBlock implements IColorableBlock {
    public static final EnumProperty<StoveDial> DIAL = EnumProperty.create("dial", StoveDial.class);

    public DialStoveBlock(StoveTier tier, Properties properties) {
        super(tier, properties);
        registerDefaultState(defaultBlockState().setValue(DIAL, StoveDial.OFF));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(DIAL);
    }

    @Override
    public boolean usesTintBlockEntity() {
        return false;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (isFront(state, hit)) {
            if (!level.isClientSide()) {
                StoveDial next = state.getValue(DIAL).next();
                level.setBlock(pos, state.setValue(DIAL, next), Block.UPDATE_ALL);
                level.playSound(null, pos, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.5F, next == StoveDial.OFF ? 0.8F : 1.1F);
            }
            return InteractionResult.SUCCESS;
        }
        return super.useWithoutItem(state, level, pos, player, hit);
    }
}
