package com.mowmaster.projectcookbook.Pantry;

import com.mowmaster.projectcookbook.Registry.PCDataComponents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.function.Consumer;

/**
 * A spice jar (small: 8 units, large: 32): holds one spice (projectcookbook:pantry_contents), and can be labelled
 * (projectcookbook:pantry_label). Set down on a block with a right-click, as a bottle is; left-click it
 * empty-handed once it's empty to pick it up. Crafted on its own it's emptied (a label stays, but forgets its spice). Its model shows
 * how full it is (custom_model_data's first float: units) in the spice's colour (its first colour).
 */
public class SpiceJarItem extends Item {
    private final int capacity;

    public SpiceJarItem(int capacity, Properties properties) {
        super(properties);
        this.capacity = capacity;
    }

    public int capacity() {
        return capacity;
    }

    public static PantryContents contents(ItemStack stack) {
        return Pantry.contentsOf(stack);
    }

    public static @Nullable PantryLabel label(ItemStack stack) {
        return stack.get(PCDataComponents.PANTRY_LABEL.get());
    }

    public static void setContents(ItemStack stack, PantryContents contents) {
        if (contents.isEmpty()) stack.remove(PCDataComponents.PANTRY_CONTENTS.get());
        else stack.set(PCDataComponents.PANTRY_CONTENTS.get(), contents);
        refreshLook(stack);
    }

    public static void setLabel(ItemStack stack, @Nullable PantryLabel label) {
        if (label == null) stack.remove(PCDataComponents.PANTRY_LABEL.get());
        else stack.set(PCDataComponents.PANTRY_LABEL.get(), label);
    }

    public static void refreshLook(ItemStack stack) {
        PantryContents contents = contents(stack);
        if (contents.isEmpty()) stack.remove(DataComponents.CUSTOM_MODEL_DATA);
        else stack.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(List.of((float) contents.units()), List.of(), List.of(), List.of(0xFF000000 | contents.color())));
    }

    /** A jar stack as a container (for a set-down jar, or one on a rack). */
    public static PantryContainer container(ItemStack jar, Runnable changed) {
        SpiceJarItem item = (SpiceJarItem) jar.getItem();
        return new PantryContainer() {
            @Override
            public PantryContents contents() {
                return SpiceJarItem.contents(jar);
            }

            @Override
            public void setContents(PantryContents contents) {
                SpiceJarItem.setContents(jar, contents);
                changed.run();
            }

            @Override
            public int capacity() {
                return item.capacity;
            }

            @Override
            public boolean takesBulk() {
                return false;
            }

            @Override
            public @Nullable PantryLabel label() {
                return SpiceJarItem.label(jar);
            }

            @Override
            public void setLabel(@Nullable PantryLabel label) {
                SpiceJarItem.setLabel(jar, label);
                changed.run();
            }

            @Override
            public Component containerName() {
                return jar.getHoverName();
            }
        };
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        return PantryItemEntity.place(context);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, tooltip, flag);
        for (Component line : Pantry.tooltip(contents(stack), label(stack), capacity)) tooltip.accept(line);
    }
}
