package com.mowmaster.projectcookbook.Dairy;

import com.mojang.serialization.Codec;
import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Registry.PCDataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.ItemStack;

/** Whose milk it is (projectcookbook:milk_kind on a milk bucket; none is cow's). Mare's milk makes kumis. */
public enum MilkKind implements StringRepresentable {
    COW("cow"),
    GOAT("goat"),
    MARE("mare");

    public static final Codec<MilkKind> CODEC = StringRepresentable.fromEnum(MilkKind::values);
    private final String name;

    MilkKind(String name) {
        this.name = name;
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    public Component displayName() {
        return Component.translatable("milk." + PCReferences.MODID + "." + name);
    }

    public static MilkKind of(ItemStack stack) {
        return stack.getOrDefault(PCDataComponents.MILK_KIND.get(), COW);
    }
}
