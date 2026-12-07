package com.mowmaster.projectcookbook.Foraging;

import com.mowmaster.projectcookbook.Quality.QualityHelper;
import com.mowmaster.projectcookbook.Quality.QualityTool;
import com.mowmaster.projectcookbook.Registry.PCDataMaps;
import com.mowmaster.projectcookbook.Skills.Skill;
import com.mowmaster.projectcookbook.Skills.Skills;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/**
 * Cutting wild food with a knife (ForagingKnifeItem): what a plant gives, how much, and how good.
 * <ul>
 * <li>Yield: the plant's min to max, plus a chance of one more that grows with Foraging (half a chance at the top
 *     level); breaking the plant with a knife gives one more again, but the plant is gone.</li>
 * <li>Quality: between 40% and all of the best the knife can manage (its quality tool level; better tiers higher),
 *     capped by Foraging.</li>
 * </ul>
 */
public final class Foraging {
    private Foraging() {}

    /** What a plant gives, or null. Leaves only give nuts while they grow on a tree (not placed by a player). */
    public static @Nullable Forage forage(BlockState state) {
        if (state.hasProperty(net.minecraft.world.level.block.LeavesBlock.PERSISTENT) && state.getValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT)) return null;
        return state.getBlock().builtInRegistryHolder().getData(PCDataMaps.FORAGE);
    }

    public static boolean isKnife(ItemStack stack) {
        return stack.getItem() instanceof ForagingKnifeItem;
    }

    /** The best quality this knife can cut (its quality tool level), or Poor for no data. */
    public static int knifeBest(ItemStack knife) {
        QualityTool tool = knife.typeHolder().getData(PCDataMaps.QUALITY_TOOLS);
        return tool != null ? tool.maxLevel() : 0;
    }

    /** The best quality a player can cut with this knife: the knife's best, capped by their Foraging. */
    public static int bestFor(Player player, ItemStack knife) {
        return Math.min(knifeBest(knife), Skills.qualityCap(player, Skill.FORAGING));
    }

    /** The food cut from a plant: how many, and their quality. Breaking the plant gives one more. */
    public static ItemStack cut(Forage forage, Player player, ItemStack knife, boolean breaking, RandomSource random) {
        int count = forage.min() + (forage.max() > forage.min() ? random.nextInt(forage.max() - forage.min() + 1) : 0);
        float extra = 0.5F * Skills.level(player, Skill.FORAGING) / Skills.MAX_LEVEL;
        if (random.nextFloat() < extra) count++;
        if (breaking) count++;
        int best = knifeBest(knife);
        int quality = Math.round(best * (0.4F + 0.6F * random.nextFloat()));
        ItemStack food = QualityHelper.withLevel(new ItemStack(forage.result(), count), quality);
        return Skills.cap(food, player, Skill.FORAGING);
    }
}
