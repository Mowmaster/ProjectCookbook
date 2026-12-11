package com.mowmaster.projectcookbook.Dairy;

import com.mojang.serialization.Codec;
import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Registry.PCDataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.ItemStack;

/**
 * Whose milk it is (projectcookbook:milk_kind on a milk bucket; none is cow's). Mare's milk makes kumis; sheep's milk makes
 * the best Romano (CheesePressBlockEntity).
 */
public enum MilkKind implements StringRepresentable {
    COW("cow"),
    GOAT("goat"),
    MARE("mare"),
    SHEEP("sheep");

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

    /**
     * What dairy from this milk does when eaten (Food/FoodEffects): butter, cheese and the rest from one milk all share it,
     * stronger the more refined. Cow's milk toughens you (Resistance), goat's keeps out fire (Fire Resistance), mare's
     * keeps out sickness (Fungal), sheep's keeps out the cold
     * (Warmed).
     */
    public net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> foodEffect() {
        return switch (this) {
            case COW -> net.minecraft.world.effect.MobEffects.RESISTANCE;
            case GOAT -> net.minecraft.world.effect.MobEffects.FIRE_RESISTANCE;
            case MARE -> com.mowmaster.projectcookbook.Registry.PCMobEffects.FUNGAL;
            case SHEEP -> com.mowmaster.projectcookbook.Registry.PCMobEffects.WARMED;
        };
    }

    public static MilkKind of(ItemStack stack) {
        return stack.getOrDefault(PCDataComponents.MILK_KIND.get(), COW);
    }
}
