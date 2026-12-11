package com.mowmaster.projectcookbook.Cooking;

import com.mowmaster.projectcookbook.Cookbook.CookbookItem;
import com.mowmaster.projectcookbook.Cookbook.CookbookRecipe;
import com.mowmaster.projectcookbook.PCReferences;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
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

import java.util.Map;

/**
 * A mixing bowl (MixingBowlBlockEntity): for things mixed by hand from the cookbook's mixing bowl recipes (doughs,
 * seasoning blends).
 *   right-click with an ingredient           puts one in
 *   right-click with a filled measuring tool or spice jar   pours what's in it in (Pantry/StationPantry)
 *   left-click with an empty one             scoops the last spice or flour back out
 *   right-click with water (bucket, bottle)  pours it in
 *   right-click with a cookbook              follows the recipe chosen in it (sneaking: stops)
 *   right-click empty-handed                 stirs, once it holds a recipe: after its stirs, out comes what it made
 *   left-click                               takes the last ingredient back out (MixingBowlEvents)
 */
public class MixingBowlBlock extends BaseEntityBlock {
    private static final VoxelShape SHAPE = Block.box(3, 0, 3, 13, 5, 13);

    public MixingBowlBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MixingBowlBlockEntity(pos, state);
    }

    private static void message(Player player, String key, Object... args) {
        player.sendOverlayMessage(Component.translatable("mixing_bowl." + PCReferences.MODID + "." + key, args));
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty() || !(level.getBlockEntity(pos) instanceof MixingBowlBlockEntity bowl)) return InteractionResult.TRY_WITH_EMPTY_HAND;

        // A cookbook: follow its chosen recipe (sneaking: stop)
        if (stack.getItem() instanceof CookbookItem) {
            if (!level.isClientSide()) {
                if (player.isShiftKeyDown()) {
                    bowl.setGuide(null);
                    player.sendOverlayMessage(Component.translatable("stove." + PCReferences.MODID + ".guide_cleared"));
                } else {
                    Identifier dish = CookbookItem.chosenFor(player, stack, CookbookRecipe.Station.MIXING_BOWL);
                    if (dish != null) bowl.setGuide(dish);
                }
            }
            return InteractionResult.SUCCESS;
        }

        // A measuring tool or spice jar: pours what's in it in, a unit at a time
        if (com.mowmaster.projectcookbook.Pantry.StationPantry.isMeasure(stack)) {
            ItemStack first = com.mowmaster.projectcookbook.Pantry.StationPantry.pourable(stack);
            if (first.isEmpty() || !bowl.accepts(first) || !bowl.fits(first)) return InteractionResult.FAIL;
            if (!level.isClientSide()) {
                int poured = com.mowmaster.projectcookbook.Pantry.StationPantry.pour(player, stack, one -> {
                    if (!bowl.accepts(one) || !bowl.fits(one)) return false;
                    bowl.add(one);
                    return true;
                });
                if (poured > 0) level.playSound(null, pos, SoundEvents.SAND_PLACE, SoundSource.BLOCKS, 0.5F, 1.6F);
            }
            return InteractionResult.SUCCESS;
        }

        // Water (or another liquid)
        PotLiquidSource source = Cooktop.liquidSource(stack);
        if (source != null) {
            if (!bowl.canPour(source, stack)) return InteractionResult.FAIL;
            if (!level.isClientSide()) {
                bowl.pour(source, stack);
                stack.consume(1, player);
                CooktopInteractions.give(player, source.remainder().map(net.minecraft.world.item.ItemStackTemplate::create).orElse(ItemStack.EMPTY), level, pos);
                level.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 0.6F, 1.2F);
            }
            return InteractionResult.SUCCESS;
        }

        // An empty bucket or bottle: scoops its liquid back out
        if ((stack.is(net.minecraft.world.item.Items.BUCKET) || stack.is(net.minecraft.world.item.Items.GLASS_BOTTLE)) && bowl.liquidUnits() > 0) {
            if (!level.isClientSide()) {
                ItemStack filled = bowl.scoopOut(stack);
                if (filled.isEmpty()) {
                    message(player, "cant_scoop");
                    return InteractionResult.FAIL;
                }
                stack.consume(1, player);
                CooktopInteractions.give(player, filled, level, pos);
                level.playSound(null, pos, SoundEvents.BUCKET_FILL, SoundSource.BLOCKS, 0.6F, 1.2F);
            }
            return InteractionResult.SUCCESS;
        }

        // An ingredient
        if (bowl.accepts(stack)) {
            if (!bowl.fits(stack)) {
                if (!level.isClientSide()) message(player, "full");
                return InteractionResult.FAIL;
            }
            if (!level.isClientSide()) {
                bowl.add(stack);
                // A bottle or bowl it came in comes back (tomato sauce's bottle)
                net.minecraft.world.item.ItemStackTemplate container = stack.getCraftingRemainder();
                stack.consume(1, player);
                if (container != null) CooktopInteractions.give(player, container.create(), level, pos);
                level.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 0.6F, 1.2F);
            }
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.TRY_WITH_EMPTY_HAND;
    }

    /** Stirs: what it holds must make a recipe; after the recipe's stirs, out it comes. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof MixingBowlBlockEntity bowl) || bowl.isEmpty()) return InteractionResult.PASS;
        if (!level.isClientSide()) {
            Map.Entry<Identifier, CookbookRecipe> made = bowl.recipe();
            if (made == null) {
                message(player, bowl.guide() != null ? "not_yet" : "nothing");
                return InteractionResult.SUCCESS;
            }
            boolean followed = made.getKey().equals(bowl.guide());
            if (!bowl.ingredients().isEmpty() && level instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, bowl.ingredients().getFirst()), pos.getX() + 0.5, pos.getY() + 0.3, pos.getZ() + 0.5, 4, 0.12, 0.02, 0.12, 0.03);
            }
            level.playSound(null, pos, SoundEvents.MUD_STEP, SoundSource.BLOCKS, 0.6F, 1.3F);
            ItemStack result = bowl.stir(made);
            if (!result.isEmpty()) {
                CooktopInteractions.give(player, result.copy(), level, pos);
                level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.6F, 1.0F);
                if (followed) {
                    bowl.setGuide(null);
                    CookbookItem.completed(player, made.getKey(), result);
                }
            } else {
                message(player, "stirring", bowl.stirs(), made.getValue().work());
            }
        }
        return InteractionResult.SUCCESS;
    }
}
