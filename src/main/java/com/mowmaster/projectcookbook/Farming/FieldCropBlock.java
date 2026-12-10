package com.mowmaster.projectcookbook.Farming;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import java.util.function.Supplier;

/**
 * A field crop (Registry/PCCrops: garlic, tomatoes, rice...), a vanilla-style crop planted from its seeds on farmland.
 * Some are cut down when ripe (broken: their produce and seeds, by the loot table); fruiting ones (tomatoes, peppers,
 * saffron) are picked instead: right-click a ripe one for its produce and it drops back two stages to ripen again.
 * Rice (wet) only grows in fully watered farmland.
 */
public class FieldCropBlock extends CropBlock {
    private final Supplier<? extends Item> seeds;
    private final Supplier<? extends Item> produce;
    private final boolean picked;
    private final boolean wet;

    public FieldCropBlock(Supplier<? extends Item> seeds, Supplier<? extends Item> produce, boolean picked, boolean wet, Properties properties) {
        super(properties);
        this.seeds = seeds;
        this.produce = produce;
        this.picked = picked;
        this.wet = wet;
    }

    public boolean picked() {
        return picked;
    }

    @Override
    protected ItemLike getBaseSeedId() {
        return seeds.get();
    }

    /** Rice: only in farmland that's fully watered. */
    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (wet) {
            BlockState below = level.getBlockState(pos.below());
            if (!below.hasProperty(FarmlandBlock.MOISTURE) || below.getValue(FarmlandBlock.MOISTURE) < FarmlandBlock.MAX_MOISTURE) return;
        }
        super.randomTick(state, level, pos, random);
    }

    /** A ripe fruiting crop is picked: 1 to 3 of its produce, and it drops back two stages. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!picked || !isMaxAge(state)) return InteractionResult.PASS;
        if (!level.isClientSide()) {
            Block.popResource(level, pos, new ItemStack(produce.get(), 1 + level.getRandom().nextInt(3)));
            level.setBlock(pos, getStateForAge(getMaxAge() - 2), Block.UPDATE_CLIENTS);
            level.playSound(null, pos, SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES, SoundSource.BLOCKS, 0.8F, 1.0F);
        }
        return InteractionResult.SUCCESS;
    }
}
