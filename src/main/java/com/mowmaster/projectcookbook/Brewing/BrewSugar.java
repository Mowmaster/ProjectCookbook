package com.mowmaster.projectcookbook.Brewing;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.Identifier;

import java.util.Optional;

/**
 * Data map value (projectcookbook:brew_sugars), on items that go into a fermenting jar as its base: the brew they make,
 * the volume (mB) and sugar they add (sugar % is sugar over volume, as a hydrometer reads it). A honey bottle: mead,
 * 100 mB, 80 sugar; four in a bucket of water reads about 23% sugar, for about 12.5% alcohol. A fruit wine's must
 * names the fruit it's from (the wine is named for it, and gets its effect).
 */
public record BrewSugar(BrewKind kind, int volume, int sugar, Optional<Identifier> fruit) {
    public static final Codec<BrewSugar> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            BrewKind.CODEC.fieldOf("brew").forGetter(BrewSugar::kind),
            Codec.intRange(0, 4000).fieldOf("volume").forGetter(BrewSugar::volume),
            Codec.intRange(0, 4000).fieldOf("sugar").forGetter(BrewSugar::sugar),
            Identifier.CODEC.optionalFieldOf("fruit").forGetter(BrewSugar::fruit)
    ).apply(instance, BrewSugar::new));

    public BrewSugar(BrewKind kind, int volume, int sugar) {
        this(kind, volume, sugar, Optional.empty());
    }
}
