package com.mowmaster.projectcookbook.Arborist;

import com.mowmaster.projectcookbook.Quality.QualityHelper;
import com.mowmaster.projectcookbook.Registry.PCArborist;
import com.mowmaster.projectcookbook.Skills.Skill;
import com.mowmaster.projectcookbook.Skills.Skills;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.gameevent.GameEvent;
import org.jspecify.annotations.Nullable;

/**
 * A Cookbook axe (wood to netherite): no durability, but it chops at half the speed of an ordinary axe. Chopping a
 * log fells the whole tree, leaves and all (sneak to chop just the one log; TreeEvents), taking longer the bigger the
 * tree: over 5 logs it slows, up to obsidian's breaking time at 300 logs (TreeEvents.onBreakSpeed). Right-click a log to strip it:
 * it gives wood chips of that wood, with the tree's quality.
 */
public class CookbookAxeItem extends Item implements com.mowmaster.mowlib.reading.IReadableItem, com.mowmaster.projectcookbook.Hud.IToolHud {
    public CookbookAxeItem(Properties properties) {
        super(properties);
    }

    /** Held: the tree (or soil) being looked at, on the reading HUD, as the Cookbook hoes show it. */
    @Override
    public com.mowmaster.mowlib.reading.@Nullable ReadingPaper read(ItemStack stack, Level level, Player player) {
        if (com.mowmaster.projectcookbook.Hud.ToolHud.compact(player, HUD_KEY)) return null;
        return com.mowmaster.mowlib.reading.ReadingPaper.of(com.mowmaster.projectcookbook.Farming.SoilReadings.lookedAtLines(player));
    }

    @Override
    public boolean readWhenHeld(ItemStack stack) {
        // Not in compact mode: then nothing of it on the left (not even its tooltip)
        return com.mowmaster.projectcookbook.Hud.ToolHud.paperShown(HUD_KEY);
    }

    /** The stripped form of a log or wood block (stripped_ + its name, if there is one), or null. */
    public static @Nullable Block stripped(Block block) {
        Identifier id = BuiltInRegistries.BLOCK.getKey(block);
        if (id.getPath().startsWith("stripped_")) return null;
        return BuiltInRegistries.BLOCK.getOptional(Identifier.fromNamespaceAndPath(id.getNamespace(), "stripped_" + id.getPath())).orElse(null);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockState state = level.getBlockState(pos);
        if (!Trees.isLog(state)) return InteractionResult.PASS;
        Block stripped = stripped(state.getBlock());
        if (stripped == null) return InteractionResult.PASS;
        if (!level.isClientSide()) {
            Player player = context.getPlayer();
            // The tree's quality, before the log is changed
            Integer quality = Trees.quality(level, Trees.base(level, pos), player);
            BlockState strippedState = stripped.defaultBlockState();
            if (state.hasProperty(BlockStateProperties.AXIS) && strippedState.hasProperty(BlockStateProperties.AXIS)) {
                strippedState = strippedState.setValue(BlockStateProperties.AXIS, state.getValue(BlockStateProperties.AXIS));
            }
            level.setBlock(pos, strippedState, Block.UPDATE_ALL_IMMEDIATE);
            level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(player, strippedState));
            level.playSound(null, pos, SoundEvents.AXE_STRIP.value(), SoundSource.BLOCKS, 1.0F, 1.0F);            ItemStack chips = WoodChipsItem.of(PCArborist.WOOD_CHIPS.get(), WoodTypes.woodOf(state.getBlock()), 1 + level.getRandom().nextInt(2));
            if (quality != null) chips = QualityHelper.withLevel(chips, quality);
            Block.popResourceFromFace(level, pos, context.getClickedFace(), chips);
            if (player != null) Skills.award(player, Skill.ARBORIST, 1);
        }
        return InteractionResult.SUCCESS;
    }

    // ---- Compact HUD (Hud/ToolHud: MowLib's activate key flips this kind of tool between the paper and the top HUD) ----

    public static final String HUD_KEY = "farming";

    @Override
    public String hudKey() {
        return HUD_KEY;
    }

    @Override
    public java.util.@Nullable List<com.mowmaster.projectcookbook.Hud.HudLine> compact(ItemStack stack, Level level, Player player) {
        var soil = com.mowmaster.projectcookbook.Farming.SoilReadings.lookedAtCompactLines(player);
        return soil.isEmpty() ? null : soil;
    }
}
