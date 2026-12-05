package com.mowmaster.projectcookbook.Brewing;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.mowmaster.projectcookbook.Registry.PCDataMaps;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffect;
import org.jspecify.annotations.Nullable;

import java.util.Optional;

/**
 * Data map value (projectcookbook:brew_spices), on things boiled with a beer's wort: the flavour note it gives
 * (flavor.projectcookbook.&lt;note&gt;), and an effect it adds to drinking the beer.
 */
public record BrewSpice(String note, Optional<Holder<MobEffect>> effect) {
    public static final Codec<BrewSpice> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.fieldOf("note").forGetter(BrewSpice::note),
            BuiltInRegistries.MOB_EFFECT.holderByNameCodec().optionalFieldOf("effect").forGetter(BrewSpice::effect)
    ).apply(instance, BrewSpice::new));

    public static @Nullable BrewSpice of(Identifier item) {
        return BuiltInRegistries.ITEM.getValue(item).builtInRegistryHolder().getData(PCDataMaps.BREW_SPICES);
    }
}
