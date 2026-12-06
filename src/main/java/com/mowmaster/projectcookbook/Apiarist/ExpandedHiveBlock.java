package com.mowmaster.projectcookbook.Apiarist;

import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Registry.PCApiarist;
import com.mowmaster.projectcookbook.Registry.PCBlockEntities;
import com.mowmaster.projectcookbook.Skills.Skill;
import com.mowmaster.projectcookbook.Skills.Skills;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BeehiveBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BeehiveBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/**
 * An expanded beehive: a beehive that houses more bees (ExpandedHiveBlockEntity). You don't craft one: smoke a beehive
 * with a smoker better than wooden, if your Apiarist level is high enough for it, and it becomes one (bees, honey and
 * all), housing 3 bees plus one per smoker tier above wooden (up to 8 with netherite). Smoking it later with a better
 * smoker expands it again. Its top shows how far: stone, copper, iron, gold or netherite (TIER).
 */
public class ExpandedHiveBlock extends BeehiveBlock {
    /** How expanded it is (1 stone to 5 netherite: one more bee each), shown as a metal top. */
    public static final net.minecraft.world.level.block.state.properties.IntegerProperty TIER = net.minecraft.world.level.block.state.properties.IntegerProperty.create("tier", 1, 5);

    public ExpandedHiveBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(TIER, 1));
    }

    @Override
    protected void createBlockStateDefinition(net.minecraft.world.level.block.state.StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(TIER);
    }

    /** The tier a hive housing this many bees shows. */
    public static int tierFor(int capacity) {
        return Math.max(1, Math.min(5, capacity - ExpandedHiveBlockEntity.BASE_CAPACITY));
    }

    /** Placed from an item: its top shows the size it kept. */
    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, net.minecraft.world.entity.@Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level.getBlockEntity(pos) instanceof ExpandedHiveBlockEntity hive) {
            int tier = tierFor(hive.capacity());
            if (state.getValue(TIER) != tier) level.setBlock(pos, state.setValue(TIER, tier), Block.UPDATE_ALL);
        }
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ExpandedHiveBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, PCBlockEntities.EXPANDED_HIVE.get(), ExpandedHiveBlockEntity::tick);
    }

    @Override
    protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
        return new ItemStack(PCApiarist.EXPANDED_HIVE_ITEM.get());
    }

    /** How many bees a smoker of this tier lets a hive house: 3, plus one per tier above wooden. */
    public static int capacityFor(SmokerTier tier) {
        return ExpandedHiveBlockEntity.BASE_CAPACITY + tier.ordinal();
    }

    /** The Apiarist level a smoker tier needs to expand a hive: 2 per tier above wooden. */
    public static int levelFor(SmokerTier tier) {
        return tier.ordinal() * 2;
    }

    /**
     * Smoking a hive with a smoker: if the smoker can make it bigger than it is and the player is good enough, it
     * expands (a vanilla beehive becomes an expanded one, its bees and honey kept). Tells the player either way.
     */
    public static void upgrade(Level level, BlockPos pos, Player player, SmokerTier tier) {
        BlockState state = level.getBlockState(pos);
        int target = capacityFor(tier);
        int current = level.getBlockEntity(pos) instanceof ExpandedHiveBlockEntity expanded ? expanded.capacity() : ExpandedHiveBlockEntity.BASE_CAPACITY;
        if (target <= current || !(state.is(Blocks.BEEHIVE) || state.getBlock() instanceof ExpandedHiveBlock)) return;
        String key = "hive." + PCReferences.MODID + ".";
        if (Skills.level(player, Skill.APIARIST) < levelFor(tier)) {
            player.sendOverlayMessage(Component.translatable(key + "expand_needs", levelFor(tier), target));
            return;
        }
        if (state.is(Blocks.BEEHIVE) && level.getBlockEntity(pos) instanceof BeehiveBlockEntity vanilla) {
            // Swap the vanilla hive for an expanded one, carrying its bees (and saved flower) across as components
            DataComponentMap components = vanilla.collectComponents();
            BlockState expandedState = PCApiarist.EXPANDED_HIVE.get().defaultBlockState()
                    .setValue(FACING, state.getValue(FACING)).setValue(HONEY_LEVEL, state.getValue(HONEY_LEVEL)).setValue(TIER, tierFor(target));
            level.removeBlockEntity(pos);
            level.setBlock(pos, expandedState, Block.UPDATE_ALL);
            if (level.getBlockEntity(pos) instanceof ExpandedHiveBlockEntity expanded) expanded.applyComponents(components, DataComponentPatch.EMPTY);
        }
        if (level.getBlockEntity(pos) instanceof ExpandedHiveBlockEntity expanded) {
            expanded.setCapacity(target);
            BlockState now = level.getBlockState(pos);
            if (now.hasProperty(TIER) && now.getValue(TIER) != tierFor(target)) level.setBlock(pos, now.setValue(TIER, tierFor(target)), Block.UPDATE_ALL);
            player.sendOverlayMessage(Component.translatable(key + "expanded", target));
        }
    }
}
