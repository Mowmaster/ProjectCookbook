package com.mowmaster.projectcookbook.Apiarist;

import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Quality.QualityHelper;
import com.mowmaster.projectcookbook.Skills.Skill;
import com.mowmaster.projectcookbook.Skills.Skills;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BeehiveBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BeehiveBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/**
 * An apiary: a box under a beehive (or under another apiary, up to MAX_STACK of them) that the bees fill with extra
 * honey (HONEY, 0 to 5): each nectar trip home has a chance to add a level once the hive has 2 or more honey, and
 * always does once the hive is full (ApiaristEvents). The top apiary fills first.
 *
 * Harvest it like a hive: a glass bottle takes a level of honey (the hive's flower honey, at the hive's quality), shears
 * take the combs when it's full. Unless the hive is smoked (smoke the hive or the apiary), its bees come out angry.
 */
public class ApiaryBlock extends Block {
    public static final IntegerProperty HONEY = IntegerProperty.create("honey", 0, 5);
    public static final int MAX_HONEY = 5;
    /** How many apiaries can stack under one hive. */
    public static final int MAX_STACK = 3;

    public ApiaryBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(HONEY, 0).setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(HONEY, BlockStateProperties.HORIZONTAL_FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(BlockStateProperties.HORIZONTAL_FACING, rotation.rotate(state.getValue(BlockStateProperties.HORIZONTAL_FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(BlockStateProperties.HORIZONTAL_FACING)));
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction direction) {
        return state.getValue(HONEY) * 3;
    }

    // ---- The hive it serves ----

    /** The hive above an apiary (through up to MAX_STACK - 1 apiaries above it), or null. */
    public static @Nullable BlockPos hiveAbove(Level level, BlockPos pos) {
        BlockPos at = pos.above();
        for (int i = 0; i < MAX_STACK; i++) {
            BlockState state = level.getBlockState(at);
            if (state.getBlock() instanceof BeehiveBlock) return at;
            if (!(state.getBlock() instanceof ApiaryBlock)) return null;
            at = at.above();
        }
        return null;
    }

    /** The first apiary under a hive that isn't full (the top one first), or null. */
    public static @Nullable BlockPos fillable(Level level, BlockPos hive) {
        BlockPos at = hive.below();
        for (int i = 0; i < MAX_STACK; i++) {
            BlockState state = level.getBlockState(at);
            if (!(state.getBlock() instanceof ApiaryBlock)) return null;
            if (state.getValue(HONEY) < MAX_HONEY) return at;
            at = at.below();
        }
        return null;
    }

    /** A bee came home to the hive with nectar: maybe a level of honey for its apiaries. */
    public static void onNectar(Level level, BlockPos hive, BlockState hiveState, RandomSource random) {
        int hiveHoney = hiveState.getValue(BeehiveBlock.HONEY_LEVEL);
        if (hiveHoney < 2) return;
        if (hiveHoney < BeehiveBlock.MAX_HONEY_LEVELS && !random.nextBoolean()) return;
        BlockPos apiary = fillable(level, hive);
        if (apiary == null) return;
        BlockState state = level.getBlockState(apiary);
        level.setBlock(apiary, state.setValue(HONEY, state.getValue(HONEY) + 1), Block.UPDATE_ALL);
    }

    // ---- Harvesting ----

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        boolean bottle = stack.is(Items.GLASS_BOTTLE);
        boolean shears = stack.is(Items.SHEARS);
        if (!bottle && !shears) return InteractionResult.TRY_WITH_EMPTY_HAND;
        int honey = state.getValue(HONEY);
        if (bottle ? honey < 1 : honey < MAX_HONEY) return InteractionResult.TRY_WITH_EMPTY_HAND;
        BlockPos hive = hiveAbove(level, pos);
        if (hive == null) {
            if (!level.isClientSide()) player.sendOverlayMessage(Component.translatable("apiary." + PCReferences.MODID + ".no_hive"));
            return InteractionResult.FAIL;
        }
        if (level instanceof ServerLevel server) {
            HiveConditions conditions = HiveConditions.of(level, hive);
            int quality = conditions.quality();
            if (bottle) {
                ItemStack out = new ItemStack(Items.HONEY_BOTTLE);
                Identifier flower = conditions.flower();
                if (flower != null) FlowerHoney.withFlower(out, flower);
                out = Skills.cap(QualityHelper.withLevel(out, quality), player, Skill.APIARIST);
                stack.consume(1, player);
                if (!player.getInventory().add(out)) Block.popResource(level, pos.above(), out);
                level.setBlock(pos, state.setValue(HONEY, honey - 1), Block.UPDATE_ALL);
                level.playSound(null, pos, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 1.0F, 1.0F);
                level.gameEvent(player, GameEvent.FLUID_PICKUP, pos);
                Skills.award(player, Skill.APIARIST, 1);
            } else {
                int extra = 0;
                if (conditions.calm()) {
                    int chances = Skills.level(player, Skill.APIARIST) / 3;
                    for (int i = 0; i < chances; i++) if (server.getRandom().nextBoolean()) extra++;
                }
                ItemStack combs = Skills.cap(QualityHelper.withLevel(new ItemStack(Items.HONEYCOMB, ApiaristEvents.COMBS + extra), quality), player, Skill.APIARIST);
                Block.popResource(level, pos, combs);
                stack.hurtAndBreak(1, player, hand);
                level.setBlock(pos, state.setValue(HONEY, 0), Block.UPDATE_ALL);
                level.playSound(null, pos, SoundEvents.BEEHIVE_SHEAR, SoundSource.BLOCKS, 1.0F, 1.0F);
                level.gameEvent(player, GameEvent.SHEAR, pos);
                Skills.award(player, Skill.APIARIST, 2);
            }
            // Unsmoked (or in a storm), the hive's bees come out after you
            if (conditions.angry() && level.getBlockEntity(hive) instanceof BeehiveBlockEntity hiveEntity) {
                hiveEntity.emptyAllLivingFromHive(player, level.getBlockState(hive), BeehiveBlockEntity.BeeReleaseStatus.EMERGENCY);
            }
        }
        return InteractionResult.SUCCESS;
    }
}
