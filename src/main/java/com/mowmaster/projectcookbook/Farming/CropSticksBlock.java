package com.mowmaster.projectcookbook.Farming;

import com.mowmaster.projectcookbook.Registry.PCDataComponents;
import com.mowmaster.projectcookbook.Skills.Skill;
import com.mowmaster.projectcookbook.Skills.Skills;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Crop sticks and breeder sticks, on farmland or a fertilizer block (CropSticksBlockEntity holds the plant). Right-click with a seed (or a
 * carrot, potato, sweet or glow berries...) to plant it; a seed with no genes gets random ones. Right-click a grown plant to pick it: the
 * seed it gives keeps its genes (berry plants stay and grow again). A crop in breeder sticks is crossbred from the crops in the crop sticks around it.
 */
public class CropSticksBlock extends BaseEntityBlock {
    private static final VoxelShape SHAPE = Block.box(2.0, 0.0, 2.0, 14.0, 16.0, 14.0);
    private final boolean breeder;

    public CropSticksBlock(boolean breeder, Properties properties) {
        super(properties);
        this.breeder = breeder;
    }

    public boolean isBreeder() {
        return breeder;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CropSticksBlockEntity(pos, state);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.empty();
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return Soil.isSoil(level.getBlockState(pos.below()));
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction direction, BlockPos neighborPos, BlockState neighborState, RandomSource random) {
        if (direction == Direction.DOWN && !canSurvive(state, level, pos)) return Blocks.AIR.defaultBlockState();
        return super.updateShape(state, level, ticks, pos, direction, neighborPos, neighborState, random);
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return true;
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (level.getBlockEntity(pos) instanceof CropSticksBlockEntity sticks) sticks.randomTick(level, random);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof CropSticksBlockEntity sticks) || sticks.crop() != null) return InteractionResult.TRY_WITH_EMPTY_HAND;
        GenePlant plant = StickCrops.plantFor(stack);
        if (plant == null) return InteractionResult.TRY_WITH_EMPTY_HAND;
        if (!level.isClientSide()) {
            CropGenes genes = stack.get(PCDataComponents.SEED_GENES.get());
            sticks.plant(plant, genes != null ? genes : CropGenes.wild(level.getRandom()), 0);
            stack.consume(1, player);
            level.playSound(null, pos, SoundEvents.CROP_PLANTED, SoundSource.BLOCKS, 1.0F, 1.0F);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof CropSticksBlockEntity sticks) || !sticks.isGrown()) return InteractionResult.PASS;
        if (level instanceof ServerLevel server) {
            for (ItemStack drop : sticks.harvest(server, player)) {
                if (!player.getInventory().add(drop)) Block.popResource(level, pos, drop);
            }
            Skills.award(player, Skill.FARMING, 1);
            level.playSound(null, pos, SoundEvents.CROP_BREAK, SoundSource.BLOCKS, 1.0F, 1.0F);
        }
        return InteractionResult.SUCCESS;
    }
}
