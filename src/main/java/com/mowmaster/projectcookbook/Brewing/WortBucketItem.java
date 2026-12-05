package com.mowmaster.projectcookbook.Brewing;

import com.mowmaster.projectcookbook.Quality.QualityHelper;
import com.mowmaster.projectcookbook.Registry.PCBrewing;
import com.mowmaster.projectcookbook.Registry.PCDataComponents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** A bucket of wort, boiled in a pot (served into an empty bucket) and poured into a fermenting jar to make beer. */
public class WortBucketItem extends Item {
    public WortBucketItem(Properties properties) {
        super(properties);
    }

    public static @Nullable Wort wort(ItemStack stack) {
        return stack.get(PCDataComponents.WORT.get());
    }

    public static ItemStack of(Wort wort, int quality) {
        ItemStack stack = new ItemStack(PCBrewing.WORT_BUCKET.get());
        stack.set(PCDataComponents.WORT.get(), wort);
        return QualityHelper.withLevel(stack, quality);
    }
}
