package com.mowmaster.projectcookbook.Brewing;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.mowmaster.projectcookbook.PCReferences;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * What the boil gave a beer (Wort): hops per bucket by when they went in (at the start of the boil: bitterness; later
 * in it: hop flavour; while it cools after: aroma), the spices boiled with it (projectcookbook:brew_spices), and
 * whether it was brewed mostly from malt (or just crushed grain, which gives less sugar).
 */
public record BeerProfile(float bitter, float flavour, float aroma, List<Identifier> spices, boolean malted) {
    public static final Codec<BeerProfile> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.FLOAT.optionalFieldOf("bitter", 0.0F).forGetter(BeerProfile::bitter),
            Codec.FLOAT.optionalFieldOf("flavour", 0.0F).forGetter(BeerProfile::flavour),
            Codec.FLOAT.optionalFieldOf("aroma", 0.0F).forGetter(BeerProfile::aroma),
            Identifier.CODEC.listOf().optionalFieldOf("spices", List.of()).forGetter(BeerProfile::spices),
            Codec.BOOL.optionalFieldOf("malted", true).forGetter(BeerProfile::malted)
    ).apply(instance, BeerProfile::new));

    public static final BeerProfile NONE = new BeerProfile(0.0F, 0.0F, 0.0F, List.of(), true);

    /** How strong a hop character is: 0 none, 1 light (under 1.5 hops a bucket), 2 marked (under 3), 3 strong. */
    public static int level(float hops) {
        if (hops <= 0.0F) return 0;
        if (hops < 1.5F) return 1;
        if (hops < 3.0F) return 2;
        return 3;
    }

    public int bitterLevel() {
        return level(bitter);
    }

    public int flavourLevel() {
        return level(flavour);
    }

    public int aromaLevel() {
        return level(aroma);
    }

    /** Whether two beers taste alike (so they can share a cask): the same hop levels, spices and grain. */
    public boolean similar(BeerProfile other) {
        return bitterLevel() == other.bitterLevel() && flavourLevel() == other.flavourLevel() && aromaLevel() == other.aromaLevel()
                && Set.copyOf(spices).equals(Set.copyOf(other.spices)) && malted == other.malted;
    }

    /** This beer (this share of the mix) mixed with another: hops averaged, spices together. */
    public BeerProfile blend(BeerProfile other, float otherShare) {
        float share = 1.0F - otherShare;
        Set<Identifier> together = new LinkedHashSet<>(spices);
        together.addAll(other.spices);
        return new BeerProfile(bitter * share + other.bitter * otherShare, flavour * share + other.flavour * otherShare,
                aroma * share + other.aroma * otherShare, List.copyOf(together), malted);
    }

    /** Tooltip lines: "Bitter", "Hoppy", "Aromatic", "Spiced: Chocolate, Nutty", "Unmalted". */
    public List<Component> describe() {
        String key = "beer." + PCReferences.MODID + ".";
        List<Component> lines = new ArrayList<>();
        if (bitterLevel() > 0) lines.add(Component.translatable(key + "bitter." + bitterLevel()).withStyle(ChatFormatting.DARK_GREEN));
        if (flavourLevel() > 0) lines.add(Component.translatable(key + "flavour." + flavourLevel()).withStyle(ChatFormatting.GREEN));
        if (aromaLevel() > 0) lines.add(Component.translatable(key + "aroma." + aromaLevel()).withStyle(ChatFormatting.GREEN));
        if (!spices.isEmpty()) lines.add(Component.translatable(key + "spiced", spicesText()).withStyle(ChatFormatting.GOLD));
        if (!malted) lines.add(Component.translatable(key + "unmalted").withStyle(ChatFormatting.GRAY));
        return lines;
    }

    private MutableComponent spicesText() {
        MutableComponent text = Component.empty();
        for (int i = 0; i < spices.size(); i++) {
            if (i > 0) text.append(", ");
            BrewSpice spice = BrewSpice.of(spices.get(i));
            text.append(spice != null ? Component.translatable("flavor." + PCReferences.MODID + "." + spice.note())
                    : net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(spices.get(i)).getDefaultInstance().getHoverName());
        }
        return text;
    }
}
