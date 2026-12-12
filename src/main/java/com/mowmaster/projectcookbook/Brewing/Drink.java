package com.mowmaster.projectcookbook.Brewing;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.mowmaster.projectcookbook.Arborist.WoodTypes;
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
 * A finished (filtered) drink: in a fermenting jar or cask, or a bottle of it (projectcookbook:drink). What it is, its
 * alcohol (ABV %) as fermented and the sugar left in it (sweetness), the fruit it was flavoured with and how strongly,
 * its quality, the yeast it was made with, and its colour; and its ageing so far (Ageing): days in a cask and the cask's
 * wood, and days in bottles (counting on from bottledDay while it's in a bottle). A beer has what its boil gave it
 * (BeerProfile: hops and spices).
 */
public record Drink(BrewKind kind, float abv, float sugar, Optional<Identifier> fruit, Optional<FruitIntensity> intensity,
                    int quality, Yeast yeast, int color, float caskDays, Optional<Identifier> caskWood, float bottleDays, long bottledDay,
                    Optional<BeerProfile> beer, float clayDays, boolean refined, boolean waxed) {
    public static final Codec<Drink> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            BrewKind.CODEC.fieldOf("kind").forGetter(Drink::kind),
            Codec.FLOAT.fieldOf("abv").forGetter(Drink::abv),
            Codec.FLOAT.fieldOf("sugar").forGetter(Drink::sugar),
            Identifier.CODEC.optionalFieldOf("fruit").forGetter(Drink::fruit),
            FruitIntensity.CODEC.optionalFieldOf("intensity").forGetter(Drink::intensity),
            Codec.INT.optionalFieldOf("quality", 0).forGetter(Drink::quality),
            Yeast.CODEC.fieldOf("yeast").forGetter(Drink::yeast),
            Codec.INT.fieldOf("color").forGetter(Drink::color),
            Codec.FLOAT.optionalFieldOf("cask_days", 0.0F).forGetter(Drink::caskDays),
            Identifier.CODEC.optionalFieldOf("cask_wood").forGetter(Drink::caskWood),
            Codec.FLOAT.optionalFieldOf("bottle_days", 0.0F).forGetter(Drink::bottleDays),
            Codec.LONG.optionalFieldOf("bottled_day", -1L).forGetter(Drink::bottledDay),
            BeerProfile.CODEC.optionalFieldOf("beer").forGetter(Drink::beer),
            Codec.FLOAT.optionalFieldOf("clay_days", 0.0F).forGetter(Drink::clayDays),
            Codec.BOOL.optionalFieldOf("refined", false).forGetter(Drink::refined),
            Codec.BOOL.optionalFieldOf("waxed", false).forGetter(Drink::waxed)
    ).apply(instance, Drink::new));

    public static final StreamCodec<ByteBuf, Drink> STREAM_CODEC = ByteBufCodecs.fromCodec(CODEC);

    /** A freshly filtered drink (no ageing yet). */
    public static Drink fresh(BrewKind kind, float abv, float sugar, Optional<Identifier> fruit, Optional<FruitIntensity> intensity, int quality, Yeast yeast, int color,
                              Optional<BeerProfile> beer) {
        return new Drink(kind, abv, sugar, fruit, intensity, quality, yeast, color, 0.0F, Optional.empty(), 0.0F, -1L, beer, 0.0F, false, false);
    }

    /** Put in a bottle on this day: bottle ageing counts on from it. */
    public Drink bottled(long day) {
        return new Drink(kind, abv, sugar, fruit, intensity, quality, yeast, color, caskDays, caskWood, bottleDays(day), day, beer, clayDays, refined, false);
    }

    /** Poured out of a bottle (into a cask): its bottle days so far kept, no longer counting. */
    public Drink unbottled(long day) {
        return new Drink(kind, abv, sugar, fruit, intensity, quality, yeast, color, caskDays, caskWood, bottleDays(day), -1L, beer, clayDays, refined, false);
    }

    /** With more cask ageing, in a cask of this wood. */
    public Drink casked(float days, Identifier wood) {
        return new Drink(kind, abv, sugar, fruit, intensity, quality, yeast, color, caskDays + days, Optional.of(wood), bottleDays, bottledDay, beer, clayDays, refined, waxed);
    }

    /** With more rest in a sealed clay jar. */
    public Drink clayAged(float days) {
        return new Drink(kind, abv, sugar, fruit, intensity, quality, yeast, color, caskDays, caskWood, bottleDays, bottledDay, beer, clayDays + days, refined, waxed);
    }

    /** Filtered again after ageing (a wine needs it to be exquisite). */
    public Drink asRefined() {
        return new Drink(kind, abv, sugar, fruit, intensity, quality, yeast, color, caskDays, caskWood, bottleDays, bottledDay, beer, clayDays, true, waxed);
    }

    /**
     * Sealed with wax (a bottle crafted with honeycomb): it stops ageing for good. The wax goes on in crafting, where the
     * day isn't known, so the bottle is marked first and its ageing stopped on the day it's taken (sealedOn).
     */
    public Drink asWaxed() {
        return new Drink(kind, abv, sugar, fruit, intensity, quality, yeast, color, caskDays, caskWood, bottleDays, bottledDay, beer, clayDays, refined, true);
    }

    /** A waxed bottle's ageing stopped on this day (if it hasn't been yet). */
    public Drink sealedOn(long day) {
        if (!waxed || bottledDay < 0) return this;
        return new Drink(kind, abv, sugar, fruit, intensity, quality, yeast, color, caskDays, caskWood, bottleDays(day), -1L, beer, clayDays, refined, true);
    }

    /** All the days it has aged, wherever (cask, clay and bottle days, as they are). */
    public float totalDays(long day) {
        return caskDays + Math.min(clayDays, Ageing.CLAY_MAX_DAYS) + bottleDays(day);
    }

    /** The top HUD's age line (Hud: compact): every day it's aged, cask, clay and bottle together; null if not aged yet. */
    public @org.jspecify.annotations.Nullable Component compactAge(long day) {
        float days = totalDays(day);
        if (days < 1.0F) return null;
        return Component.translatable("hydrometer." + PCReferences.MODID + ".compact_aged", String.format("%.0f", days)).withStyle(ChatFormatting.DARK_AQUA);
    }

    /** Bottle days up to this day (still counting while bottled). */
    public float bottleDays(long day) {
        return bottledDay >= 0 && day > bottledDay ? bottleDays + (day - bottledDay) : bottleDays;
    }

    /** Whether two drinks are the same brew (so they can share a cask): everything but their ageing. */
    public boolean sameBrew(Drink other) {
        return kind == other.kind && Math.abs(abv - other.abv) < 0.05F && Math.abs(sugar - other.sugar) < 0.05F && fruit.equals(other.fruit)
                && intensity.equals(other.intensity) && quality == other.quality && yeast == other.yeast && beer.equals(other.beer);
    }

    /**
     * Whether two drinks can't be told apart, so they can share a cask: the same drink, fruit and fruit flavour, the
     * same sweetness and quality tier, within 1% alcohol of each other, and (beers) hopped and spiced alike. Their yeast
     * and ageing can differ.
     */
    public boolean similar(Drink other) {
        return kind == other.kind && fruit.equals(other.fruit) && intensity.equals(other.intensity)
                && sweetness(sugar).equals(sweetness(other.sugar)) && Math.abs(abv - other.abv) <= 1.0F
                && com.mowmaster.projectcookbook.Quality.QualityTier.fromLevel(quality) == com.mowmaster.projectcookbook.Quality.QualityTier.fromLevel(other.quality)
                && beer.isPresent() == other.beer.isPresent() && (beer.isEmpty() || beer.get().similar(other.beer.get()));
    }

    /**
     * This drink (this much of it) mixed with another (that much): alcohol, sugar, colour, quality and ageing averaged
     * by how much of each; the yeast, cask wood and the rest are this one's. Neither is in a bottle any more.
     */
    public Drink blend(int volume, Drink other, int otherVolume, long day) {
        float total = Math.max(1, volume + otherVolume);
        float a = volume / total, b = otherVolume / total;
        int mixedColor = mixColor(color, other.color, b);
        int mixedQuality = Math.round(quality * a + other.quality * b);
        return new Drink(kind, abv * a + other.abv * b, sugar * a + other.sugar * b, fruit, intensity, mixedQuality, yeast, mixedColor,
                caskDays * a + other.caskDays * b, caskWood.isPresent() ? caskWood : other.caskWood,
                bottleDays(day) * a + other.bottleDays(day) * b, -1L,
                beer.map(mine -> other.beer.map(theirs -> mine.blend(theirs, b)).orElse(mine)).or(() -> other.beer),
                clayDays * a + other.clayDays * b, refined && other.refined, false);
    }

    private static int mixColor(int x, int y, float share) {
        int r = Math.round((x >> 16 & 0xFF) * (1 - share) + (y >> 16 & 0xFF) * share);
        int g = Math.round((x >> 8 & 0xFF) * (1 - share) + (y >> 8 & 0xFF) * share);
        int bl = Math.round((x & 0xFF) * (1 - share) + (y & 0xFF) * share);
        return r << 16 | g << 8 | bl;
    }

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

    /** Tooltip lines as it is on this day (its ageing counted). */
    public List<Component> describe(long day) {
        Ageing.Aged aged = Ageing.of(this, day);
        String key = "drink." + PCReferences.MODID + ".";
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable(key + "abv", String.format("%.1f", aged.abv())).withStyle(ChatFormatting.GOLD));
        lines.add(Component.translatable(key + "sweetness." + sweetness(sugar)).withStyle(ChatFormatting.GRAY));
        beer.ifPresent(profile -> lines.addAll(profile.describe()));
        aged.intensity().ifPresent(level -> lines.add(Component.translatable(key + "fruit_flavour", level.displayName()).withStyle(ChatFormatting.LIGHT_PURPLE)));
        if (waxed) {
            lines.add(Component.translatable(key + "waxed", String.format("%.0f", totalDays(day))).withStyle(ChatFormatting.GOLD));
            if (aged.ageDays() > 0.0F) lines.add(Component.translatable(key + "depth." + aged.depth()).withStyle(ChatFormatting.DARK_AQUA));
        } else if (aged.ageDays() > 0.0F) {
            lines.add(Component.translatable(key + "aged", String.format("%.0f", caskDays), String.format("%.0f", bottleDays(day))).withStyle(ChatFormatting.DARK_AQUA));
            if (clayDays > 0.0F) lines.add(Component.translatable(key + "clay_aged", String.format("%.0f", Math.min(clayDays, Ageing.CLAY_MAX_DAYS))).withStyle(ChatFormatting.DARK_AQUA));
            lines.add(Component.translatable(key + "depth." + aged.depth()).withStyle(ChatFormatting.DARK_AQUA));
        }
        if (!aged.notes().isEmpty()) {
            lines.add(Component.translatable(key + "notes", caskWood.map(WoodTypes::name).orElse(Component.empty()), aged.notesText()).withStyle(ChatFormatting.GRAY));
        }
        if (refined) lines.add(Component.translatable(key + "refined").withStyle(ChatFormatting.AQUA));
        else if (aged.capped()) lines.add(Component.translatable(key + "unrefined").withStyle(ChatFormatting.YELLOW));
        if (aged.turned()) lines.add(Component.translatable(key + "turned").withStyle(ChatFormatting.RED));
        else if (aged.pastPeak()) lines.add(Component.translatable(key + "past_peak").withStyle(ChatFormatting.GOLD));
        lines.add(Component.translatable(key + "yeast", yeast.displayName()).withStyle(ChatFormatting.DARK_GRAY));
        return lines;
    }
}
