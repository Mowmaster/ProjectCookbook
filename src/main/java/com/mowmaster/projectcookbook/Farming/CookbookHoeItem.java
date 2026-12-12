package com.mowmaster.projectcookbook.Farming;

import com.mowmaster.mowlib.reading.IReadableItem;
import com.mowmaster.mowlib.reading.ReadingPaper;
import com.mowmaster.projectcookbook.Quality.QualityHelper;
import com.mowmaster.projectcookbook.Quality.QualityTool;
import com.mowmaster.projectcookbook.Skills.Skill;
import com.mowmaster.projectcookbook.Skills.Skills;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/**
 * A Cookbook hoe (wood to netherite; no durability). Tilling dirt, grass or a path with it makes advanced farmland
 * (Soil), whose crops get a quality; vanilla hoes make vanilla farmland. Used on vanilla farmland, it makes it advanced.
 * Used on farmland with compost (or a compost bag) in the off hand, it spreads one compost on each block of advanced soil in an area
 * (1x1 wood, 3x3 stone, 5x5 copper, 7x7 iron, 9x9 gold and netherite; netherite also adds 5 to each nutrient), skipping
 * soil already full of what the compost adds. Held, it shows the soil being looked at on the reading HUD.
 */
public class CookbookHoeItem extends Item implements IReadableItem, com.mowmaster.projectcookbook.Hud.IToolHud {
    private final int radius;
    private final int bonus;

    public CookbookHoeItem(int radius, int bonus, Properties properties) {
        super(properties);
        this.radius = radius;
        this.bonus = bonus;
    }

    public int radius() {
        return radius;
    }

    public int bonus() {
        return bonus;
    }

    /** The best crop quality soil tilled with this allows (its quality cap, projectcookbook:quality_tools). */
    public static int tilth(ItemStack hoe) {
        QualityTool tool = QualityHelper.getTool(hoe);
        return tool != null ? tool.maxLevel() : SoilData.DEFAULT_TILTH;
    }

    private static boolean isTillable(BlockState state) {
        return state.is(Blocks.DIRT) || state.is(Blocks.GRASS_BLOCK) || state.is(Blocks.DIRT_PATH);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Player player = context.getPlayer();
        ItemStack hoe = context.getItemInHand();
        BlockPos farmland = Soil.farmlandAt(level, pos);

        // Compost from the off hand, over an area
        if (farmland != null && player != null && context.getHand() == InteractionHand.MAIN_HAND) {
            ItemStack offhand = player.getOffhandItem();
            if (offhand.getItem() instanceof CompostItem || offhand.getItem() instanceof CompostBagItem) {
                if (level.isClientSide()) return InteractionResult.SUCCESS;
                int used = spreadCompost(level, farmland, offhand, player);
                if (used > 0) {
                    level.playSound(null, farmland, SoundEvents.COMPOSTER_FILL_SUCCESS, SoundSource.BLOCKS, 1.0F, 1.0F);
                    Skills.award(player, Skill.FARMING, Math.min(5, used));
                }
                return used > 0 ? InteractionResult.SUCCESS : InteractionResult.FAIL;
            }
        }

        // A fertilizer block: its soil allows up to this hoe's quality (as far as the player's Farming skill reaches)
        if (farmland != null && farmland.equals(pos) && level.getBlockState(pos).getBlock() instanceof FertilizerBlock) {
            if (!level.isClientSide()) {
                int tilth = player != null ? Math.min(tilth(hoe), Skills.qualityCap(player, Skill.FARMING)) : tilth(hoe);
                Soil.till(level, farmland, tilth);
                level.playSound(null, farmland, SoundEvents.HOE_TILL.value(), SoundSource.BLOCKS, 1.0F, 1.0F);
            }
            return InteractionResult.SUCCESS;
        }

        // Vanilla farmland: make it advanced
        if (farmland != null && farmland.equals(pos) && !Soil.isAdvanced(level, farmland)) {
            if (!level.isClientSide()) {
                Soil.till(level, farmland, tilth(hoe));
                level.playSound(null, farmland, SoundEvents.HOE_TILL.value(), SoundSource.BLOCKS, 1.0F, 1.0F);
            }
            return InteractionResult.SUCCESS;
        }

        // Tilling dirt, grass or a path into advanced farmland
        BlockState state = level.getBlockState(pos);
        if (context.getClickedFace() != Direction.DOWN && isTillable(state) && level.getBlockState(pos.above()).isAir()) {
            if (!level.isClientSide()) {
                level.setBlock(pos, Blocks.FARMLAND.defaultBlockState(), Block.UPDATE_ALL_IMMEDIATE);
                Soil.till(level, pos, tilth(hoe));
                level.playSound(null, pos, SoundEvents.HOE_TILL.value(), SoundSource.BLOCKS, 1.0F, 1.0F);
            }
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    /**
     * One compost per block of advanced soil in the area that can take it, from a compost stack or a compost bag (which
     * may hold more than one kind). Returns how many were used.
     */
    private int spreadCompost(Level level, BlockPos center, ItemStack source, Player player) {
        boolean bag = source.getItem() instanceof CompostBagItem;
        int used = 0;
        for (BlockPos pos : WateringCanItem.area(level, center, radius)) {
            CompostContents contents = bag ? CompostBagItem.next(source) : source.isEmpty() ? null : CompostItem.contents(source);
            if (contents == null) return used;
            if (CompostItem.apply(level, pos, contents, bonus)) {
                if (bag) CompostBagItem.useOne(source);
                else source.consume(1, player);
                used++;
            }
        }
        return used;
    }

    // ---- Reading the soil (no instructions: the guide has those) ----

    @Override
    public @Nullable ReadingPaper read(ItemStack stack, Level level, Player player) {
        if (com.mowmaster.projectcookbook.Hud.ToolHud.compact(player, HUD_KEY)) return null;
        return ReadingPaper.of(SoilReadings.lookedAtLines(player));
    }

    @Override
    public boolean readWhenHeld(ItemStack stack) {
        // Not in compact mode: then nothing of it on the left (not even its tooltip)
        return com.mowmaster.projectcookbook.Hud.ToolHud.paperShown(HUD_KEY);
    }

    // ---- Compact HUD (Hud/ToolHud: MowLib's activate key flips this kind of tool between the paper and the top HUD) ----

    public static final String HUD_KEY = "farming";

    @Override
    public String hudKey() {
        return HUD_KEY;
    }

    @Override
    public java.util.@Nullable List<com.mowmaster.projectcookbook.Hud.HudLine> compact(ItemStack stack, Level level, Player player) {
        var soil = SoilReadings.lookedAtCompactLines(player);
        return soil.isEmpty() ? null : soil;
    }
}
