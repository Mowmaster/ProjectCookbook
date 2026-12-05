package com.mowmaster.projectcookbook.Apiarist;

import com.mowmaster.projectcookbook.Quality.QualityHelper;
import com.mowmaster.projectcookbook.Quality.QualityTier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DefaultDispenseItemBehavior;
import net.minecraft.core.dispenser.DispenseItemBehavior;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BeehiveBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.entity.BeehiveBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;

/**
 * Dispensers harvesting hives and apiaries: glass bottles and shears give the usual amounts (no Apiarist extras), with
 * the hive's honey kind and quality, up to the top of common (an Apiarist's hand does better). Anything else a
 * dispenser does with them is left to vanilla. A dispenser with a smoker smokes the hive or apiary in front of it.
 */
public final class HiveDispensing {
    private HiveDispensing() {}

    /** The best quality a dispenser's harvest has. */
    public static final int AUTOMATED_CAP = QualityTier.COMMON.lastLevel();

    /** Wraps vanilla's glass bottle and shears behaviours (call once, after vanilla's are registered). */
    public static void register() {
        wrap(Items.GLASS_BOTTLE, true);
        wrap(Items.SHEARS, false);
        SmokerItem.registerDispensing();
    }

    private static void wrap(net.minecraft.world.item.Item item, boolean bottle) {
        DispenseItemBehavior original = DispenserBlock.DISPENSER_REGISTRY.getOrDefault(item, new DefaultDispenseItemBehavior());
        DispenserBlock.registerBehavior(item, (source, stack) -> {
            ItemStack result = bottle ? bottle(source, stack) : shears(source, stack);
            return result != null ? result : original.dispense(source, stack);
        });
    }

    private static BlockPos target(BlockSource source) {
        return source.pos().relative(source.state().getValue(DispenserBlock.FACING));
    }

    private static int quality(HiveConditions conditions) {
        return Math.min(conditions.quality(), AUTOMATED_CAP);
    }

    private static ItemStack honey(HiveConditions conditions) {
        ItemStack honey = new ItemStack(Items.HONEY_BOTTLE);
        Identifier flower = conditions.flower();
        if (flower != null) FlowerHoney.withFlower(honey, flower);
        return QualityHelper.withLevel(honey, quality(conditions));
    }

    /** A bottle into a full hive or an apiary with honey: the honey back into the dispenser (or out of it). Null if neither. */
    private static ItemStack bottle(BlockSource source, ItemStack stack) {
        ServerLevel level = source.level();
        BlockPos pos = target(source);
        BlockState state = level.getBlockState(pos);
        ItemStack honey;
        if (state.getBlock() instanceof BeehiveBlock hive && state.getValue(BeehiveBlock.HONEY_LEVEL) >= BeehiveBlock.MAX_HONEY_LEVELS) {
            HiveConditions conditions = HiveConditions.of(level, pos);
            honey = honey(conditions);
            release(level, pos, state, hive, conditions);
        } else if (state.getBlock() instanceof ApiaryBlock && state.getValue(ApiaryBlock.HONEY) > 0 && ApiaryBlock.hiveAbove(level, pos) != null) {
            honey = honey(HiveConditions.of(level, ApiaryBlock.hiveAbove(level, pos)));
            level.setBlock(pos, state.setValue(ApiaryBlock.HONEY, state.getValue(ApiaryBlock.HONEY) - 1), Block.UPDATE_ALL);
        } else {
            return null;
        }
        level.gameEvent(null, GameEvent.FLUID_PICKUP, pos);
        level.playSound(null, pos, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 1.0F, 1.0F);
        stack.shrink(1);
        if (stack.isEmpty()) return honey;
        ItemStack left = source.blockEntity().insertItem(honey);
        if (!left.isEmpty()) {
            Direction facing = source.state().getValue(DispenserBlock.FACING);
            DefaultDispenseItemBehavior.spawnItem(level, left, 6, facing, DispenserBlock.getDispensePosition(source));
        }
        return stack;
    }

    /** Shears into a full hive or full apiary: its combs. Null if neither. */
    private static ItemStack shears(BlockSource source, ItemStack stack) {
        ServerLevel level = source.level();
        BlockPos pos = target(source);
        BlockState state = level.getBlockState(pos);
        HiveConditions conditions;
        if (state.getBlock() instanceof BeehiveBlock hive && state.getValue(BeehiveBlock.HONEY_LEVEL) >= BeehiveBlock.MAX_HONEY_LEVELS) {
            conditions = HiveConditions.of(level, pos);
            release(level, pos, state, hive, conditions);
        } else if (state.getBlock() instanceof ApiaryBlock && state.getValue(ApiaryBlock.HONEY) >= ApiaryBlock.MAX_HONEY && ApiaryBlock.hiveAbove(level, pos) != null) {
            conditions = HiveConditions.of(level, ApiaryBlock.hiveAbove(level, pos));
            level.setBlock(pos, state.setValue(ApiaryBlock.HONEY, 0), Block.UPDATE_ALL);
        } else {
            return null;
        }
        Block.popResource(level, pos, QualityHelper.withLevel(new ItemStack(Items.HONEYCOMB, ApiaristEvents.COMBS), quality(conditions)));
        level.playSound(null, pos, SoundEvents.BEEHIVE_SHEAR, SoundSource.BLOCKS, 1.0F, 1.0F);
        level.gameEvent(null, GameEvent.SHEAR, pos);
        stack.hurtAndBreak(1, level, null, item -> {});
        return stack;
    }

    /** As vanilla: a hive's honey reset, its bees let out unless it's smoked. */
    private static void release(ServerLevel level, BlockPos pos, BlockState state, BeehiveBlock hive, HiveConditions conditions) {
        if (conditions.smoked()) hive.resetHoneyLevel(level, state, pos);
        else hive.releaseBeesAndResetHoneyLevel(level, state, pos, null, BeehiveBlockEntity.BeeReleaseStatus.BEE_RELEASED);
    }
}
