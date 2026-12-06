package com.mowmaster.projectcookbook.Dairy;

import com.mojang.serialization.Codec;
import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Registry.PCDairy;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * What sets milk or cream (DairyBatch). Dairy is kept going by backslopping: a spoon of the last batch starts the next.
 * <ul>
 * <li>Natural: nothing added; left 2 days, milk sours on its own (a little rougher; once in a while it grows kefir grains).</li>
 * <li>Yogurt (a bowl of yogurt): warm cultures, a day, for yogurt.</li>
 * <li>Buttermilk (buttermilk, soured milk or sour cream): mild cultures, a day, for soured milks and sour cream.</li>
 * <li>Kefir grains: a day, for kefir; the grains come back (and sometimes grow).</li>
 * <li>Rennet: curdles milk in a few hours, for curds and cheese.</li>
 * </ul>
 */
public enum DairyCulture implements StringRepresentable {
    NATURAL("natural", 2.0F, -1),
    YOGURT("yogurt", 1.0F, 0),
    BUTTERMILK("buttermilk", 1.0F, 0),
    KEFIR("kefir", 1.0F, 0),
    RENNET("rennet", 0.25F, 0);

    public static final Codec<DairyCulture> CODEC = StringRepresentable.fromEnum(DairyCulture::values);

    private final String name;
    private final float days;
    private final int qualityChange;

    DairyCulture(String name, float days, int qualityChange) {
        this.name = name;
        this.days = days;
        this.qualityChange = qualityChange;
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    /** Days it takes to set. */
    public float days() {
        return days;
    }

    public int qualityChange() {
        return qualityChange;
    }

    public Component displayName() {
        return Component.translatable("culture." + PCReferences.MODID + "." + name);
    }

    /** The culture an item adds, or null. */
    public static @Nullable DairyCulture of(ItemStack stack) {
        if (stack.is(PCDairy.YOGURT.get())) return YOGURT;
        if (stack.is(PCDairy.BUTTERMILK.get()) || stack.is(PCDairy.FILMJOLK.get()) || stack.is(PCDairy.AMASI.get()) || stack.is(PCDairy.SOUR_CREAM.get())) return BUTTERMILK;
        if (stack.is(PCDairy.KEFIR_GRAINS.get())) return KEFIR;
        if (stack.is(PCDairy.RENNET.get())) return RENNET;
        return null;
    }
}
