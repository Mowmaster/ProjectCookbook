package com.mowmaster.projectcookbook.Dairy;

import com.mowmaster.projectcookbook.Brewing.Ageing;
import com.mowmaster.projectcookbook.Items.FirstDraftItemRegistry;
import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Skills.Skill;
import com.mowmaster.projectcookbook.Skills.Skills;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A cheese press (CheesePressBlockEntity). Right-click with curds (one milk at a time, up to eight) and a pinch of salt
 * for a salted wheel; right-click empty-handed to turn the screw until a wheel is pressed from four curds. Left-click
 * to take the curds back. Pressing trains Ranching, which caps the wheel.
 */
public class CheesePressBlock extends BaseEntityBlock implements com.mowmaster.projectcookbook.Clicks.LeftClickTakes {
    private static final VoxelShape SHAPE = Block.box(1.0, 0.0, 1.0, 15.0, 16.0, 15.0);

    public CheesePressBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BlockStateProperties.HORIZONTAL_FACING);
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
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CheesePressBlockEntity(pos, state);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    private static void say(Player player, String key, Object... args) {
        player.sendOverlayMessage(Component.translatable("press." + PCReferences.MODID + "." + key, args));
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof CheesePressBlockEntity press)) return InteractionResult.TRY_WITH_EMPTY_HAND;
        boolean server = !level.isClientSide();
        if (stack.is(com.mowmaster.projectcookbook.Registry.PCDairy.CURDS.get())) {
            if (!press.canAddCurds(stack)) {
                if (server) say(player, "cant_add");
                return InteractionResult.FAIL;
            }
            if (server) {
                int added = press.addCurds(stack);
                if (!player.getAbilities().instabuild) stack.shrink(added);
                level.playSound(null, pos, SoundEvents.SLIME_BLOCK_PLACE, SoundSource.BLOCKS, 0.6F, 1.2F);
            }
            return InteractionResult.SUCCESS;
        }
        if (stack.is(FirstDraftItemRegistry.FIRSTDRAFT_SALT.get())) {
            if (!press.canSalt()) {
                if (server) say(player, "cant_salt");
                return InteractionResult.FAIL;
            }
            if (server) {
                press.salt();
                stack.consume(1, player);
                level.playSound(null, pos, SoundEvents.SAND_PLACE, SoundSource.BLOCKS, 0.5F, 1.4F);
            }
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.TRY_WITH_EMPTY_HAND;
    }

    /** Empty-handed: a turn of the screw. */
    @Override
    public boolean canTake(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        return level.getBlockEntity(pos) instanceof CheesePressBlockEntity press && press.curds() > 0;
    }

    @Override
    public void take(BlockState state, net.minecraft.server.level.ServerLevel level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof CheesePressBlockEntity press) || press.curds() <= 0) return;
        ItemStack curds = press.takeCurds();
        if (!player.getInventory().add(curds)) Block.popResource(level, pos.above(), curds);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof CheesePressBlockEntity press)) return InteractionResult.PASS;
        if (press.curds() < CheesePressBlockEntity.PER_WHEEL) {
            if (!level.isClientSide()) say(player, "needs_curds", CheesePressBlockEntity.PER_WHEEL);
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            ItemStack wheel = press.press(Ageing.today(level), Skills.qualityCap(player, Skill.RANCHING));
            level.playSound(null, pos, SoundEvents.WOOD_HIT, SoundSource.BLOCKS, 0.7F, 0.7F + level.getRandom().nextFloat() * 0.2F);
            if (!wheel.isEmpty()) {
                Block.popResource(level, pos.above(), wheel);
                Skills.award(player, Skill.RANCHING, 3);
                level.playSound(null, pos, SoundEvents.SLIME_BLOCK_BREAK, SoundSource.BLOCKS, 0.8F, 0.8F);
                say(player, "pressed");
            }
        }
        return InteractionResult.SUCCESS;
    }
}
