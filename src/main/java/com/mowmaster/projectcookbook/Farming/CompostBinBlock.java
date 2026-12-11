package com.mowmaster.projectcookbook.Farming;

import com.mowmaster.projectcookbook.Registry.PCBlockEntities;
import com.mowmaster.projectcookbook.Skills.Skill;
import com.mowmaster.projectcookbook.Skills.Skills;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/**
 * The compost bin (CompostBinBlockEntity). Right-click with something compostable to add a layer; with a shovel to
 * take a layer of finished compost out; left-click to take all of it.
 */
public class CompostBinBlock extends BaseEntityBlock implements com.mowmaster.projectcookbook.Clicks.LeftClickTakes {
    public CompostBinBlock(Properties properties) {
        super(properties);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CompostBinBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, PCBlockEntities.COMPOST_BIN.get(), CompostBinBlockEntity::tick);
    }

    private static void give(Player player, ItemStack stack, Level level, BlockPos pos) {
        if (!player.getInventory().add(stack)) Block.popResource(level, pos.above(), stack);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof CompostBinBlockEntity bin)) return InteractionResult.TRY_WITH_EMPTY_HAND;
        if (stack.is(ItemTags.SHOVELS)) {
            if (bin.phase() != CompostBinBlockEntity.Phase.DONE) return InteractionResult.FAIL;
            if (!level.isClientSide()) {
                for (ItemStack compost : bin.takeCompost(false)) give(player, compost, level, pos);
                level.playSound(null, pos, SoundEvents.COMPOSTER_EMPTY, SoundSource.BLOCKS, 1.0F, 1.0F);
            }
            return InteractionResult.SUCCESS;
        }
        if (bin.canAdd(stack)) {
            if (!level.isClientSide()) {
                bin.add(stack);
                stack.consume(1, player);
                Skills.award(player, Skill.FARMING, 1);
                level.playSound(null, pos, SoundEvents.COMPOSTER_FILL, SoundSource.BLOCKS, 1.0F, 1.0F);
            }
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.TRY_WITH_EMPTY_HAND;
    }

    // Left-click takes the finished compost out
    @Override
    public boolean canTake(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        return level.getBlockEntity(pos) instanceof CompostBinBlockEntity bin && bin.phase() == CompostBinBlockEntity.Phase.DONE;
    }

    @Override
    public void take(BlockState state, net.minecraft.server.level.ServerLevel level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof CompostBinBlockEntity bin) || bin.phase() != CompostBinBlockEntity.Phase.DONE) return;
        for (ItemStack compost : bin.takeCompost(true)) give(player, compost, level, pos);
        level.playSound(null, pos, SoundEvents.COMPOSTER_EMPTY, SoundSource.BLOCKS, 1.0F, 1.0F);
    }

    /** Finished compost sparkles, like a well seasoned pan. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (level.getBlockEntity(pos) instanceof CompostBinBlockEntity bin && bin.phase() == CompostBinBlockEntity.Phase.DONE && random.nextFloat() < 0.4F) {
            level.addParticle(ParticleTypes.WAX_ON, pos.getX() + 0.2 + random.nextDouble() * 0.6, pos.getY() + 0.95, pos.getZ() + 0.2 + random.nextDouble() * 0.6, 0, 0.02, 0);
        }
    }
}
