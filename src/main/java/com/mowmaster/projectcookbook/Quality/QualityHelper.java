package com.mowmaster.projectcookbook.Quality;

import com.mowmaster.projectcookbook.Registry.PCDataComponents;
import com.mowmaster.projectcookbook.Registry.PCDataMaps;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

import java.util.List;

public final class QualityHelper {
    private QualityHelper() {}

    /** The stack's quality level; 0 (Poor) when it has none, so vanilla ingredients are Poor. */
    public static int getLevel(ItemStack stack) {
        Integer level = stack.get(PCDataComponents.QUALITY.get());
        return level != null ? QualityTier.clampLevel(level) : QualityTier.MIN_LEVEL;
    }

    public static QualityTier getTier(ItemStack stack) {
        return QualityTier.fromLevel(getLevel(stack));
    }

    public static ItemStack withLevel(ItemStack stack, int level) {
        if (!stack.isEmpty()) {
            stack.set(PCDataComponents.QUALITY.get(), QualityTier.clampLevel(level));
        }
        return stack;
    }

    /**
     * Copies the input's quality onto a result, for stations that don't change quality (vanilla furnaces etc.).
     * An input without a quality gives a result without one, so it still stacks with the same item from anywhere else.
     */
    public static ItemStack copyLevel(ItemStack input, ItemStack result) {
        Integer level = input.get(PCDataComponents.QUALITY.get());
        return level != null ? withLevel(result, level) : result;
    }

    public static @Nullable QualityTool getTool(ItemStack stack) {
        return stack.isEmpty() ? null : stack.typeHolder().getData(PCDataMaps.QUALITY_TOOLS);
    }

    /** Stacks that count toward a recipe's quality: anything with a quality, or with food groups. Water, salt etc. don't. */
    public static boolean isQualityIngredient(ItemStack stack) {
        return !stack.isEmpty() && (stack.has(PCDataComponents.QUALITY.get()) || stack.typeHolder().getData(PCDataMaps.FOOD_GROUPS) != null);
    }

    /**
     * Quality level of a crafted result: the rounded average of the quality ingredients (Poor if there are none),
     * plus the best tool's bonus, capped at the lowest tool cap. A tool's cap never lowers ingredients that are already
     * better than it: a basic tool just can't improve them further.
     */
    public static int computeCraftedLevel(List<ItemStack> inputs) {
        int sum = 0;
        int count = 0;
        int bonus = 0;
        int cap = QualityTier.MAX_LEVEL;

        for (ItemStack stack : inputs) {
            if (stack.isEmpty()) continue;
            QualityTool tool = getTool(stack);
            if (tool != null) {
                bonus = Math.max(bonus, tool.bonus());
                cap = Math.min(cap, tool.maxLevel());
            } else if (isQualityIngredient(stack)) {
                sum += getLevel(stack);
                count++;
            }
        }

        int average = count == 0 ? QualityTier.MIN_LEVEL : Math.round((float) sum / count);
        int improved = Math.min(average + bonus, cap);
        return QualityTier.clampLevel(Math.max(average, improved));
    }
}
