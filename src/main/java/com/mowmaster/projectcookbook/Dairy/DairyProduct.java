package com.mowmaster.projectcookbook.Dairy;

import com.mojang.serialization.Codec;
import com.mowmaster.projectcookbook.Registry.PCDairy;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

import java.util.function.Supplier;

/**
 * What a jar of milk or cream becomes (DairyBatch): served into bowls or bottles, a serving (250 mB) at a time; some
 * strain (a filter cloth) into something thicker. Curdled milk strains into curds, for the cheese press.
 */
public enum DairyProduct implements StringRepresentable {
    YOGURT("yogurt", () -> PCDairy.YOGURT.get(), true, 0xF2EFE6),
    FILMJOLK("filmjolk", () -> PCDairy.FILMJOLK.get(), false, 0xF0EDE2),
    AMASI("amasi", () -> PCDairy.AMASI.get(), false, 0xEDE8D8),
    KEFIR("kefir", () -> PCDairy.KEFIR.get(), false, 0xF3F1EA),
    KUMIS("kumis", () -> PCDairy.KUMIS.get(), false, 0xEDEDE4),
    SOUR_CREAM("sour_cream", () -> PCDairy.SOUR_CREAM.get(), true, 0xF6F1DE),
    CREME_FRAICHE("creme_fraiche", () -> PCDairy.CREME_FRAICHE.get(), true, 0xF5EBC8),
    CURDLED("curdled", () -> PCDairy.CURDS.get(), true, 0xEFE9D2),
    // Strained
    SKYR("skyr", () -> PCDairy.SKYR.get(), true, 0xF4F2EC),
    LABNEH("labneh", () -> PCDairy.LABNEH.get(), true, 0xF1EBDC),
    QUARK("quark", () -> PCDairy.QUARK.get(), true, 0xF3EEDF),
    COTTAGE_CHEESE("cottage_cheese", () -> PCDairy.COTTAGE_CHEESE.get(), true, 0xF2ECD8);

    public static final Codec<DairyProduct> CODEC = StringRepresentable.fromEnum(DairyProduct::values);

    private final String name;
    private final Supplier<Item> item;
    private final boolean bowl;
    private final int color;

    DairyProduct(String name, Supplier<Item> item, boolean bowl, int color) {
        this.name = name;
        this.item = item;
        this.bowl = bowl;
        this.color = color;
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    public Item item() {
        return item.get();
    }

    /** What it's served into: a bowl, or a glass bottle. */
    public Item container() {
        return bowl ? Items.BOWL : Items.GLASS_BOTTLE;
    }

    public int color() {
        return color;
    }

    /** What straining it (a filter cloth) makes, salted or not; null if it doesn't strain. Curdled milk strains into curds (DairyBatch). */
    public @Nullable DairyProduct strained(boolean salted) {
        return switch (this) {
            case YOGURT -> salted ? LABNEH : SKYR;
            case FILMJOLK, AMASI -> salted ? COTTAGE_CHEESE : QUARK;
            default -> null;
        };
    }
}
