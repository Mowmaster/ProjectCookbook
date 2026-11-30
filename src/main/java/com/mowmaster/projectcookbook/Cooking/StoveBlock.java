package com.mowmaster.projectcookbook.Cooking;

import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Registry.PCBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/**
 * A kitchen stove. Right-click with fuel to light it, with a frying pan or cooking pot to set it on top, then with
 * food to cook. Empty-handed takes food out of the pan (or a pot dish that needs no bowl); a bowl serves stew from the
 * pot. Sneak empty-handed to take an empty pan or pot off.
 */
public class StoveBlock extends BaseEntityBlock {
    public StoveBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(BlockStateProperties.LIT, false).setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BlockStateProperties.LIT, BlockStateProperties.HORIZONTAL_FACING);
    }

    /** The oven door faces the player placing it, like a furnace. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new StoveBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, PCBlockEntities.STOVE.get(), StoveBlockEntity::tick);
    }

    private static void message(Player player, String key, Object... args) {
        player.sendOverlayMessage(Component.translatable("stove." + PCReferences.MODID + "." + key, args));
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty() || !(level.getBlockEntity(pos) instanceof StoveBlockEntity stove)) return InteractionResult.TRY_WITH_EMPTY_HAND;

        // Fuel
        if (StoveBlockEntity.fuelTicksFor(stack) > 0) {
            if (stove.fuelTicks() >= StoveBlockEntity.MAX_FUEL_TICKS) return InteractionResult.FAIL;
            if (!level.isClientSide()) {
                boolean wasLit = stove.isLit();
                stove.addFuel(stack);
                stack.consume(1, player);
                level.playSound(null, pos, wasLit ? SoundEvents.FIRECHARGE_USE : SoundEvents.FLINTANDSTEEL_USE, SoundSource.BLOCKS, 0.6F, 1.2F);
            }
            return InteractionResult.SUCCESS;
        }

        // Set a pan or pot on the stove
        if (stack.getItem() instanceof CookwareItem cookware) {
            if (stove.cookware() != null) return InteractionResult.FAIL;
            if (!level.isClientSide()) {
                // The handle points toward whoever set it down
                stove.setCookware(cookware.type(), stack, player.getDirection().getOpposite());
                stack.consume(1, player);
                level.playSound(null, pos, SoundEvents.LANTERN_PLACE, SoundSource.BLOCKS, 0.8F, 1.0F);
            }
            return InteractionResult.SUCCESS;
        }

        // Fry
        if (stove.canFry(stack)) {
            if (!level.isClientSide()) {
                stove.addToPan(stack);
                stack.consume(1, player);
                level.playSound(null, pos, SoundEvents.GENERIC_EXTINGUISH_FIRE, SoundSource.BLOCKS, 0.3F, 1.8F);
            }
            return InteractionResult.SUCCESS;
        }

        // Pour water (or another liquid) into the pot
        if (stove.canPourIn(stack)) {
            if (!level.isClientSide()) {
                ItemStack leftover = stove.pourIn(stack);
                stack.consume(1, player);
                give(player, leftover, level, pos);
                level.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 0.8F, 1.0F);
            }
            return InteractionResult.SUCCESS;
        }

        // Scoop water back out (empty bucket or glass bottle)
        if (stove.cookware() == CookwareType.POT && (stack.is(Items.BUCKET) || stack.is(Items.GLASS_BOTTLE)) && !stove.isPotReady()) {
            if (!level.isClientSide()) {
                ItemStack filled = stove.scoopOut(stack);
                if (filled.isEmpty()) return InteractionResult.FAIL;
                stack.consume(1, player);
                give(player, filled, level, pos);
                level.playSound(null, pos, SoundEvents.BUCKET_FILL, SoundSource.BLOCKS, 0.8F, 1.0F);
            }
            return InteractionResult.SUCCESS;
        }

        // Serve stew into a bowl
        if (stove.isPotReady() && !stove.potContainer().isEmpty() && ItemStack.isSameItem(stack, stove.potContainer())) {
            if (!level.isClientSide()) {
                ItemStack served = stove.servePot();
                stack.consume(1, player);
                give(player, served, level, pos);
                level.playSound(null, pos, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 0.8F, 0.8F);
            }
            return InteractionResult.SUCCESS;
        }

        // Add to the pot
        if (stove.canAddToPot(stack)) {
            if (!level.isClientSide()) {
                stove.addToPot(stack);
                stack.consume(1, player);
                level.playSound(null, pos, SoundEvents.GENERIC_SPLASH, SoundSource.BLOCKS, 0.3F, 1.4F);
            }
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.TRY_WITH_EMPTY_HAND;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof StoveBlockEntity stove) || stove.cookware() == null) return InteractionResult.PASS;

        // Sneak: take the pan or pot off (only when empty, so nothing's lost)
        if (player.isSecondaryUseActive()) {
            if (!stove.isCookwareEmpty()) {
                if (!level.isClientSide()) message(player, "empty_first");
                return InteractionResult.FAIL;
            }
            if (!level.isClientSide()) give(player, stove.removeCookware(), level, pos);
            return InteractionResult.SUCCESS;
        }

        if (stove.cookware() == CookwareType.PAN) {
            if (stove.pan().isEmpty()) return InteractionResult.PASS;
            if (!level.isClientSide()) {
                give(player, stove.takeFromPan(), level, pos);
                level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.5F, 1.0F);
            }
            return InteractionResult.SUCCESS;
        }

        // Pot: a dish without a container, or burnt mess, is taken by hand; before it's done, the last ingredient comes back out
        if (stove.isPotReady()) {
            if (!stove.potContainer().isEmpty() && stove.potDoneness() != Doneness.BURNT) {
                if (!level.isClientSide()) message(player, "need_container", stove.potContainer().getHoverName());
                return InteractionResult.FAIL;
            }
            if (!level.isClientSide()) give(player, stove.servePot(), level, pos);
            return InteractionResult.SUCCESS;
        }
        if (!stove.potIngredients().isEmpty()) {
            if (!level.isClientSide()) give(player, stove.takeLastIngredient(), level, pos);
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    static void give(Player player, ItemStack stack, Level level, BlockPos pos) {
        if (stack.isEmpty()) return;
        if (!player.getInventory().add(stack)) Block.popResource(level, pos.above(), stack);
    }

    /** Flames when lit; steam, sparkles or smoke from the food depending on how it's doing; sizzling and bubbling. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(BlockStateProperties.LIT)) return;
        double x = pos.getX() + 0.5, y = pos.getY() + 1.0, z = pos.getZ() + 0.5;
        if (random.nextFloat() < 0.3F) {
            level.addParticle(ParticleTypes.SMALL_FLAME, x + (random.nextDouble() - 0.5) * 0.5, pos.getY() + 0.95, z + (random.nextDouble() - 0.5) * 0.5, 0, 0, 0);
        }
        if (!(level.getBlockEntity(pos) instanceof StoveBlockEntity stove)) return;
        Doneness doneness = stove.worstDoneness();
        if (doneness == null) return;
        double top = y + 0.15;
        switch (doneness) {
            case COOKING -> {
                level.addParticle(ParticleTypes.WHITE_SMOKE, x + (random.nextDouble() - 0.5) * 0.3, top, z + (random.nextDouble() - 0.5) * 0.3, 0, 0.03, 0);
                if (random.nextFloat() < 0.15F) {
                    level.playLocalSound(x, y, z, stove.cookware() == CookwareType.POT ? SoundEvents.BUBBLE_COLUMN_BUBBLE_POP : SoundEvents.FURNACE_FIRE_CRACKLE,
                            SoundSource.BLOCKS, 0.5F, 1.4F + random.nextFloat() * 0.3F, false);
                }
            }
            case PERFECT -> level.addParticle(ParticleTypes.HAPPY_VILLAGER, x + (random.nextDouble() - 0.5) * 0.5, top + 0.1, z + (random.nextDouble() - 0.5) * 0.5, 0, 0, 0);
            case OVERCOOKED -> level.addParticle(ParticleTypes.SMOKE, x + (random.nextDouble() - 0.5) * 0.3, top, z + (random.nextDouble() - 0.5) * 0.3, 0, 0.04, 0);
            case BURNT -> level.addParticle(ParticleTypes.LARGE_SMOKE, x + (random.nextDouble() - 0.5) * 0.3, top, z + (random.nextDouble() - 0.5) * 0.3, 0, 0.05, 0);
        }
    }
}
