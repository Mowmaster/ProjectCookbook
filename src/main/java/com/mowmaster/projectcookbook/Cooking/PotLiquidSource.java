package com.mowmaster.projectcookbook.Cooking;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStackTemplate;

import java.util.Optional;

/**
 * Data map value (projectcookbook:pot_liquids), keyed by an item that pours a liquid into a cooking pot: which liquid
 * (an id, e.g. minecraft:water, or later projectcookbook:broth), how many units of it it adds (a bucket BUCKET, a
 * bottle BOTTLE; how much a pot holds depends on it, CookwareType.liquidUnits), and what's left in hand (bucket -> empty
 * bucket), and what the liquid looks like in a pot (LiquidLook; the first source of a liquid with a look gives it). Water
 * bottles are handled in code, since they're potions.
 */
public record PotLiquidSource(Identifier liquid, int units, Optional<ItemStackTemplate> remainder, Optional<LiquidLook> look) {
    /** Units of liquid in a bucket, and in a bottle. */
    public static final int BUCKET = 16;
    public static final int BOTTLE = 4;
    public static final Identifier WATER = Identifier.withDefaultNamespace("water");

    public static final Codec<PotLiquidSource> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Identifier.CODEC.fieldOf("liquid").forGetter(PotLiquidSource::liquid),
            Codec.intRange(1, 256).optionalFieldOf("units", BOTTLE).forGetter(PotLiquidSource::units),
            ItemStackTemplate.CODEC.optionalFieldOf("remainder").forGetter(PotLiquidSource::remainder),
            LiquidLook.CODEC.optionalFieldOf("look").forGetter(PotLiquidSource::look)
    ).apply(instance, PotLiquidSource::new));

    /** What an empty container scooped out of a pot or bowl becomes, and how many units of the liquid it takes. */
    public record Scooped(net.minecraft.world.item.ItemStack filled, int units) {}

    /**
     * Scooping a liquid out with an empty container: whatever pours this liquid in and leaves this container behind (an
     * empty bucket a bucket of water, milk, broth or blood; a glass bottle a bottle of water or blood). Null if nothing does.
     */
    public static @org.jspecify.annotations.Nullable Scooped scoop(@org.jspecify.annotations.Nullable Identifier liquid, net.minecraft.world.item.ItemStack container) {
        if (liquid == null || container.isEmpty()) return null;
        // Water bottles are potions, so they're not in the data map
        if (container.is(net.minecraft.world.item.Items.GLASS_BOTTLE) && WATER.equals(liquid)) {
            return new Scooped(net.minecraft.world.item.alchemy.PotionContents.createItemStack(net.minecraft.world.item.Items.POTION, net.minecraft.world.item.alchemy.Potions.WATER), BOTTLE);
        }
        for (java.util.Map.Entry<net.minecraft.resources.ResourceKey<net.minecraft.world.item.Item>, PotLiquidSource> entry
                : net.minecraft.core.registries.BuiltInRegistries.ITEM.getDataMap(com.mowmaster.projectcookbook.Registry.PCDataMaps.POT_LIQUIDS).entrySet()) {
            PotLiquidSource source = entry.getValue();
            if (!source.liquid().equals(liquid) || source.remainder().isEmpty() || !source.remainder().get().item().value().equals(container.getItem())) continue;
            return new Scooped(new net.minecraft.world.item.ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.getValueOrThrow(entry.getKey())), source.units());
        }
        return null;
    }

    public PotLiquidSource(Identifier liquid, int units, Optional<ItemStackTemplate> remainder) {
        this(liquid, units, remainder, Optional.empty());
    }
}
