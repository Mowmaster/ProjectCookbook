package com.mowmaster.projectcookbook.Brewing;

import com.mowmaster.projectcookbook.Cooking.CooktopInteractions;
import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Quality.QualityHelper;
import com.mowmaster.projectcookbook.Registry.PCBrewing;
import com.mowmaster.projectcookbook.Skills.Skill;
import com.mowmaster.projectcookbook.Skills.Skills;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A fruit press, set on a fermenting jar. Right-click with crushed fruit to load it (up to 16, projectcookbook:pressing),
 * then empty-handed to turn the screw: each turn presses one, its juice running down into the jar below (the base of a
 * cider) and its pomace (good compost) dropping out. Left-click to take the crushed fruit back (sneak: all of it).
 */
public class FruitPressBlock extends BaseEntityBlock implements com.mowmaster.projectcookbook.Clicks.LeftClickTakes {
    private static final VoxelShape SHAPE = Block.box(1.0, 0.0, 1.0, 15.0, 16.0, 15.0);

    public FruitPressBlock(Properties properties) {
        super(properties);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new FruitPressBlockEntity(pos, state);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    private static void say(Player player, String key) {
        player.sendOverlayMessage(Component.translatable("press." + PCReferences.MODID + "." + key));
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof FruitPressBlockEntity press) || FruitPressBlockEntity.juice(stack) == null) return InteractionResult.TRY_WITH_EMPTY_HAND;
        if (!press.canAdd(stack)) return InteractionResult.FAIL;
        if (!level.isClientSide()) {
            stack.consume(press.add(stack), player);
            level.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 0.8F, 0.8F);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public boolean canTake(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        return level.getBlockEntity(pos) instanceof FruitPressBlockEntity press && !press.crushed().isEmpty();
    }

    @Override
    public void take(BlockState state, net.minecraft.server.level.ServerLevel level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof FruitPressBlockEntity press) || press.crushed().isEmpty()) return;
        CooktopInteractions.give(player, player.isShiftKeyDown() ? press.takeAll() : press.takeOne(), level, pos);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof FruitPressBlockEntity press) || press.crushed().isEmpty()) return InteractionResult.PASS;
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        BrewSugar juice = FruitPressBlockEntity.juice(press.crushed());
        if (juice == null) return InteractionResult.FAIL;
        if (!(level.getBlockEntity(pos.below()) instanceof FermentingJarBlockEntity jar)) {
            say(player, "needs_jar");
            return InteractionResult.FAIL;
        }
        if (!jar.canAddBase() || jar.room() < juice.volume()) {
            say(player, "jar_full");
            return InteractionResult.FAIL;
        }
        ItemStack one = press.takeOne();
        if (!jar.addSugar(juice, QualityHelper.getLevel(one), net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(one.getItem()))) {
            press.add(one);
            say(player, "wrong_brew");
            return InteractionResult.FAIL;
        }
        Block.popResource(level, pos, new ItemStack(PCBrewing.POMACE.get()));
        Skills.award(player, Skill.BREWING, 1);
        level.playSound(null, pos, SoundEvents.HONEY_BLOCK_SLIDE, SoundSource.BLOCKS, 1.0F, 0.8F);
        return InteractionResult.SUCCESS;
    }
}
