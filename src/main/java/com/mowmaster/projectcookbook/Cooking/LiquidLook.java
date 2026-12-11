package com.mowmaster.projectcookbook.Cooking;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Registry.PCDataMaps;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import org.jspecify.annotations.Nullable;

import java.util.Map;
import java.util.Optional;

/**
 * What a liquid looks like: its colour (RGB), how see-through it is (alpha, 255 solid) and its texture (a full texture
 * path; none: the plain pot liquid, tinted). Used for liquids in a pot (PotLiquidSource.look) and for a finished pot of a
 * dish (projectcookbook:dish_looks): a soup shows as its colour, not as the bowl or bottle it's served in. Also meant for
 * the item models' liquids later.
 */
public record LiquidLook(int color, int alpha, Optional<Identifier> texture) {
    public static final Identifier DEFAULT_TEXTURE = Identifier.fromNamespaceAndPath(PCReferences.MODID, "textures/block/pot_liquid.png");

    public static final Codec<LiquidLook> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.intRange(0, 0xFFFFFF).fieldOf("color").forGetter(LiquidLook::color),
            Codec.intRange(0, 255).optionalFieldOf("alpha", 255).forGetter(LiquidLook::alpha),
            Identifier.CODEC.optionalFieldOf("texture").forGetter(LiquidLook::texture)
    ).apply(instance, LiquidLook::new));

    /** Water, when nothing says otherwise. */
    public static final LiquidLook WATER = of(0x3F76E4, 0xB0);
    /** A liquid nothing gives a look for. */
    public static final LiquidLook UNKNOWN = of(0xC8C8D0, 0xC0);
    /** A served-in-a-container dish nothing gives a look for: a brown soup. */
    public static final LiquidLook SOUP = of(0xB07A3C);

    public static LiquidLook of(int color) {
        return new LiquidLook(color, 255, Optional.empty());
    }

    public static LiquidLook of(int color, int alpha) {
        return new LiquidLook(color, alpha, Optional.empty());
    }

    public int argb() {
        return alpha << 24 | color;
    }

    public Identifier textureOrDefault() {
        return texture.orElse(DEFAULT_TEXTURE);
    }

    /** A pot liquid's look: from whatever pours it in (projectcookbook:pot_liquids), water's, or a plain grey. */
    public static LiquidLook forLiquid(@Nullable Identifier liquid) {
        if (liquid == null) return UNKNOWN;
        for (Map.Entry<ResourceKey<Item>, PotLiquidSource> entry : BuiltInRegistries.ITEM.getDataMap(PCDataMaps.POT_LIQUIDS).entrySet()) {
            PotLiquidSource source = entry.getValue();
            if (source.liquid().equals(liquid) && source.look().isPresent()) return source.look().get();
        }
        return PotLiquidSource.WATER.equals(liquid) ? WATER : UNKNOWN;
    }

    /** A finished dish's look in the pot (projectcookbook:dish_looks), or null. */
    public static @Nullable LiquidLook forDish(Item dish) {
        return dish.builtInRegistryHolder().getData(PCDataMaps.DISH_LOOKS);
    }
}
