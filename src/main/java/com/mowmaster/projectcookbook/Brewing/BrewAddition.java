package com.mowmaster.projectcookbook.Brewing;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.Identifier;
import net.minecraft.util.StringRepresentable;

/**
 * Something added to a boiling wort in a pot (Cooktop): hops, by when they went in, or a spice.
 */
public record BrewAddition(Identifier item, Timing timing) {
    public static final Codec<BrewAddition> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Identifier.CODEC.fieldOf("item").forGetter(BrewAddition::item),
            Timing.CODEC.fieldOf("timing").forGetter(BrewAddition::timing)
    ).apply(instance, BrewAddition::new));

    /** Most hops and spices a pot of wort takes (per batch). */
    public static final int MAX = 6;
    /** Hops in before this share of the boil are bittering hops. */
    public static final float BITTER_UNTIL = 0.4F;

    public enum Timing implements StringRepresentable {
        /** Hops at the start of the boil. */
        BITTER("bitter"),
        /** Hops later in the boil. */
        FLAVOUR("flavour"),
        /** Hops once it's done, while it cools. */
        AROMA("aroma"),
        /** A spice, any time in the boil. */
        SPICE("spice");

        public static final Codec<Timing> CODEC = StringRepresentable.fromEnum(Timing::values);
        private final String name;

        Timing(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }
}
