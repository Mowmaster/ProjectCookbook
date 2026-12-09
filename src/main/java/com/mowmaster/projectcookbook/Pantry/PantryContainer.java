package com.mowmaster.projectcookbook.Pantry;

import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

/**
 * A kitchen container (a spice jar placed or on a rack, a canister, a storage bag): it holds units of one ingredient,
 * may be labelled, and works with measuring tools and the rest through Pantry.
 */
public interface PantryContainer {
    PantryContents contents();

    void setContents(PantryContents contents);

    int capacity();

    /** Whether bulk ingredients (flour, sugar) go in, as well as spices. */
    boolean takesBulk();

    @Nullable PantryLabel label();

    /** Sets or (null) removes its label. */
    void setLabel(@Nullable PantryLabel label);

    Component containerName();
}
