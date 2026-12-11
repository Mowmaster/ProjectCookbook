package com.mowmaster.projectcookbook.Food;

import com.mowmaster.projectcookbook.Dairy.MilkKind;
import com.mowmaster.projectcookbook.Registry.PCDataComponents;
import com.mowmaster.projectcookbook.Registry.PCDataMaps;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Whose milk is in what's cooked, so cow's and goat's (and mare's and sheep's) keep their own food effects through a pot
 * or bowl: the pot and bowl remember whose milk their liquid is, and what they make is marked with it
 * (projectcookbook:dish_milk), and with its liquid (projectcookbook:dish_liquid) so the liquid's effect counts too. A dairy
 * food made (mozzarella, ricotta) simply becomes that milk's, as curds and cheese are. Cow's milk isn't marked: it's what
 * anything unmarked is.
 */
public final class DishMilk {
    private DishMilk() {}

    /** Whose milk a poured liquid is (a milk bucket, or anything marked with a milk kind), or null if it isn't milk. */
    public static @Nullable MilkKind ofLiquid(ItemStack stack) {
        return stack.has(PCDataComponents.MILK_KIND.get()) || stack.is(Items.MILK_BUCKET) ? MilkKind.of(stack) : null;
    }

    /** Marks a liquid scooped back out (a bucket of goat's milk). */
    public static ItemStack withMilk(ItemStack filled, @Nullable MilkKind milk) {
        if (milk != null && milk != MilkKind.COW) filled.set(PCDataComponents.MILK_KIND.get(), milk);
        return filled;
    }

    /** Whose milk a batch's dairy is: its liquid's if that's milk, else most of its dairy ingredients' (null: no dairy in it). */
    public static @Nullable MilkKind of(@Nullable MilkKind liquid, List<ItemStack> ingredients) {
        if (liquid != null) return liquid;
        Map<MilkKind, Integer> counts = new EnumMap<>(MilkKind.class);
        for (ItemStack stack : ingredients) {
            FoodEffect entry = FoodEffects.entry(stack.getItem());
            if (stack.has(PCDataComponents.MILK_KIND.get()) || (entry != null && entry.milk())) counts.merge(MilkKind.of(stack), 1, Integer::sum);
        }
        MilkKind best = null;
        int most = 0;
        for (Map.Entry<MilkKind, Integer> count : counts.entrySet()) {
            if (count.getValue() > most) {
                best = count.getKey();
                most = count.getValue();
            }
        }
        return best;
    }

    /** The milk a dish's dairy is (projectcookbook:dish_milk), or its own milk kind (cow's if neither). */
    public static MilkKind of(ItemStack dish) {
        MilkKind marked = dish.get(PCDataComponents.DISH_MILK.get());
        return marked != null ? marked : MilkKind.of(dish);
    }

    /**
     * Marks a dish made with this milk and liquid: a dairy food becomes that milk's; anything else remembers the milk for
     * its dairy's effects. Its liquid is remembered when it has an effect of its own (milk, broth), by the bucket that
     * pours it.
     */
    public static void mark(ItemStack dish, @Nullable MilkKind milk, @Nullable Identifier liquid) {
        if (dish.isEmpty()) return;
        FoodEffect entry = FoodEffects.entry(dish.getItem());
        if (milk != null && milk != MilkKind.COW) {
            if (entry != null && entry.milk()) dish.set(PCDataComponents.MILK_KIND.get(), milk);
            else dish.set(PCDataComponents.DISH_MILK.get(), milk);
        }
        if (liquid == null || entry != null) return;
        com.mowmaster.projectcookbook.Cooking.PotLiquidSource.Scooped bucket = com.mowmaster.projectcookbook.Cooking.PotLiquidSource.scoop(liquid, new ItemStack(Items.BUCKET));
        if (bucket == null) return;
        Item poured = bucket.filled().getItem();
        if (FoodEffects.entry(poured) != null || poured.builtInRegistryHolder().getData(PCDataMaps.COOKBOOK) != null) {
            dish.set(PCDataComponents.DISH_LIQUID.get(), BuiltInRegistries.ITEM.getKey(poured));
        }
    }
}
