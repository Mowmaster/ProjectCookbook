package com.mowmaster.projectcookbook.Brewing;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.mowmaster.projectcookbook.PCReferences;
import io.netty.buffer.ByteBuf;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * A finished (filtered) drink: in a fermenting jar, or a bottle of it (projectcookbook:drink). What it is, its alcohol
 * (ABV %) and the sugar left in it (sweetness), the fruit it was flavoured with and how strongly, its quality, the
 * yeast it was made with, and its colour.
 */
public record Drink(BrewKind kind, float abv, float sugar, Optional<Identifier> fruit, Optional<FruitIntensity> intensity,
                    int quality, Yeast yeast, int color) {
    public static final Codec<Drink> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            BrewKind.CODEC.fieldOf("kind").forGetter(Drink::kind),
            Codec.FLOAT.fieldOf("abv").forGetter(Drink::abv),
            Codec.FLOAT.fieldOf("sugar").forGetter(Drink::sugar),
            Identifier.CODEC.optionalFieldOf("fruit").forGetter(Drink::fruit),
            FruitIntensity.CODEC.optionalFieldOf("intensity").forGetter(Drink::intensity),
            Codec.INT.optionalFieldOf("quality", 0).forGetter(Drink::quality),
            Yeast.CODEC.fieldOf("yeast").forGetter(Drink::yeast),
            Codec.INT.fieldOf("color").forGetter(Drink::color)
    ).apply(instance, Drink::new));

    public static final StreamCodec<ByteBuf, Drink> STREAM_CODEC = ByteBufCodecs.fromCodec(CODEC);

    /** How sweet it is, from the sugar left in it. */
    public static String sweetness(float sugar) {
        if (sugar < 1.0F) return "dry";
        if (sugar < 3.0F) return "off_dry";
        if (sugar < 6.0F) return "semi_sweet";
        return "sweet";
    }

    /** "Mead", or "Sweet Berries Mead". */
    public Component name() {
        Component base = kind.displayName();
        return fruit.<Component>map(id -> Component.translatable("drink." + PCReferences.MODID + ".with_fruit",
                BuiltInRegistries.ITEM.getValue(id).getDefaultInstance().getHoverName(), base)).orElse(base);
    }

    public List<Component> describe() {
        String key = "drink." + PCReferences.MODID + ".";
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable(key + "abv", String.format("%.1f", abv)).withStyle(ChatFormatting.GOLD));
        lines.add(Component.translatable(key + "sweetness." + sweetness(sugar)).withStyle(ChatFormatting.GRAY));
        intensity.ifPresent(level -> lines.add(Component.translatable(key + "fruit_flavour", level.displayName()).withStyle(ChatFormatting.LIGHT_PURPLE)));
        lines.add(Component.translatable(key + "yeast", yeast.displayName()).withStyle(ChatFormatting.DARK_GRAY));
        return lines;
    }
}
