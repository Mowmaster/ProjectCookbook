package com.mowmaster.projectcookbook.Cooking;

import com.mowmaster.mowlib.tint.IColorableBlock;
import com.mowmaster.projectcookbook.Registry.PCBlockEntities;
import com.mowmaster.projectcookbook.Skills.Skill;
import com.mowmaster.projectcookbook.Skills.Skills;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/**
 * Ovens and oven/warmers: heated by a stove (OvenWarmerBlockEntity finds it). The doors are on the front: right-click
 * empty-handed opens or shuts one; with it open, right-click with food to put it in (something to bake in an oven,
 * projectcookbook:baking; warm food in a warmer) and left-click to take food out. Oven/warmers have a burner on top too
 * (left-click takes food off it, or the pan or pot sneaking).
 */
public abstract class OvenWarmerBlock extends BaseEntityBlock implements com.mowmaster.projectcookbook.Clicks.LeftClickTakes {
    private final StoveTier tier;

    protected OvenWarmerBlock(StoveTier tier, Properties properties) {
        super(properties);
        this.tier = tier;
        registerDefaultState(stateDefinition.any().setValue(BlockStateProperties.LIT, false).setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
    }

    public StoveTier tier() {
        return tier;
    }

    /** Whether it has a burner on top. */
    public abstract boolean hasCooktop();

    /** The box behind the door clicked on the front, or null. */
    public abstract @Nullable OvenBox boxAt(BlockState state, BlockHitResult hit, OvenWarmerBlockEntity unit);

    /** The door property for a box. */
    public abstract BooleanProperty door(OvenBox box);

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BlockStateProperties.LIT, BlockStateProperties.HORIZONTAL_FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new OvenWarmerBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, PCBlockEntities.OVEN_WARMER.get(), OvenWarmerBlockEntity::tick);
    }

    private @Nullable OvenBox frontBox(BlockState state, BlockHitResult hit, OvenWarmerBlockEntity unit) {
        if (hit.getDirection() != state.getValue(BlockStateProperties.HORIZONTAL_FACING)) return null;
        return boxAt(state, hit, unit);
    }

    private static void setDoor(Level level, BlockPos pos, BlockState state, BooleanProperty door, boolean open) {
        level.setBlock(pos, state.setValue(door, open), Block.UPDATE_ALL);
        level.playSound(null, pos, open ? SoundEvents.IRON_TRAPDOOR_OPEN : SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 0.6F, 1.3F);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty() || !(level.getBlockEntity(pos) instanceof OvenWarmerBlockEntity unit)) return InteractionResult.TRY_WITH_EMPTY_HAND;
        // Dyes (and MowLib's colour picker) on units that can be dyed
        if (this instanceof IColorableBlock colorable) {
            InteractionResult dyed = colorable.tryDyeBlock(stack, state, level, pos, player, hit);
            if (dyed != InteractionResult.TRY_WITH_EMPTY_HAND) return dyed;
        }
        OvenBox box = frontBox(state, hit, unit);
        if (box != null) {
            BooleanProperty door = door(box);
            if (!state.getValue(door)) return InteractionResult.TRY_WITH_EMPTY_HAND;
            if (box == OvenBox.OVEN && unit.oven().canBake(stack)) {
                if (!level.isClientSide()) {
                    unit.oven().add(stack);
                    stack.consume(1, player);
                    unit.changed();
                    level.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 0.5F, 0.8F);
                }
                return InteractionResult.SUCCESS;
            }
            if (box == OvenBox.WARMER && unit.warmer().accepts(stack)) {
                if (!level.isClientSide()) {
                    int moved = unit.warmer().add(stack);
                    stack.shrink(moved);
                    unit.changed();
                    level.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 0.5F, 1.0F);
                }
                return InteractionResult.SUCCESS;
            }
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        if (!hasCooktop()) return InteractionResult.TRY_WITH_EMPTY_HAND;
        return CooktopInteractions.useItem(unit, stack, level, pos, player);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof OvenWarmerBlockEntity unit)) return InteractionResult.PASS;
        OvenBox box = frontBox(state, hit, unit);
        if (box != null) {
            // Open or shut the door
            BooleanProperty door = door(box);
            if (!level.isClientSide()) setDoor(level, pos, state, door, !state.getValue(door));
            return InteractionResult.SUCCESS;
        }
        if (!hasCooktop()) return InteractionResult.PASS;
        return CooktopInteractions.useEmpty(unit, level, pos, player);
    }

    // Left-click: food out of an open door, or off the burner on top
    @Override
    public boolean canTake(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof OvenWarmerBlockEntity unit)) return false;
        OvenBox box = frontBox(state, hit, unit);
        if (box != null) return state.getValue(door(box)) && hasFood(unit, box);
        return hasCooktop() && CooktopInteractions.canTake(unit, player);
    }

    private static boolean hasFood(OvenWarmerBlockEntity unit, OvenBox box) {
        return box == OvenBox.OVEN ? !unit.oven().slots().isEmpty() : !unit.warmer().stacks().isEmpty();
    }

    @Override
    public void take(BlockState state, net.minecraft.server.level.ServerLevel level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof OvenWarmerBlockEntity unit)) return;
        OvenBox box = frontBox(state, hit, unit);
        if (box == null) {
            if (hasCooktop()) CooktopInteractions.take(unit, level, pos, player);
            return;
        }
        if (!state.getValue(door(box))) return;
        ItemStack taken = unit.takeOut(box, level);
        if (taken.isEmpty()) return;
        // Out of the oven: no better than the baker's skill allows, and experience for how well it was done
        Doneness doneness = unit.oven().takeLastDoneness();
        if (doneness != null) {
            Skills.award(player, Skill.BAKING, doneness.skillXp());
            Skills.cap(taken, player, Skill.BAKING);
        }
        CooktopInteractions.give(player, taken, level, pos);
        unit.changed();
        level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.5F, 1.0F);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!(level.getBlockEntity(pos) instanceof OvenWarmerBlockEntity unit)) return;
        if (hasCooktop() && unit.burnerHeat().isOn() && random.nextFloat() < 0.2F) {
            level.addParticle(ParticleTypes.SMALL_FLAME, pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.5, pos.getY() + 0.95, pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 0.5, 0, 0, 0);
        }
        if (hasCooktop()) CooktopInteractions.animate(unit.cooktop(), level, pos, random);
    }
}
