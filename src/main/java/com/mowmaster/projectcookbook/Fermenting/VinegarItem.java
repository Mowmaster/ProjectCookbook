package com.mowmaster.projectcookbook.Fermenting;

import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Quality.QualityHelper;
import com.mowmaster.projectcookbook.Registry.PCDataComponents;
import com.mowmaster.projectcookbook.Registry.PCFermenting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DyedItemColor;
import org.jspecify.annotations.Nullable;

/** A bottle of vinegar (projectcookbook:vinegar_kind): named and coloured for its kind ("Cider Vinegar"). */
public class VinegarItem extends Item {
    public VinegarItem(Properties properties) {
        super(properties);
    }

    public static @Nullable VinegarKind kind(ItemStack stack) {
        return stack.get(PCDataComponents.VINEGAR_KIND.get());
    }

    public static ItemStack of(VinegarKind kind, int quality) {
        ItemStack bottle = new ItemStack(PCFermenting.VINEGAR.get());
        bottle.set(PCDataComponents.VINEGAR_KIND.get(), kind);
        // Its colour, for the item model's liquid layer
        bottle.set(DataComponents.DYED_COLOR, new DyedItemColor(kind.color()));
        return com.mowmaster.projectcookbook.Food.Prepared.mark(QualityHelper.withLevel(bottle, quality));
    }

    @Override
    public Component getName(ItemStack stack) {
        VinegarKind kind = kind(stack);
        return kind == null ? super.getName(stack) : Component.translatable("item." + PCReferences.MODID + ".vinegar.named", kind.displayName());
    }
}
