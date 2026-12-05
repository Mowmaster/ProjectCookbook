package com.mowmaster.projectcookbook.Brewing;

import com.mowmaster.projectcookbook.Arborist.WoodTypes;
import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Quality.QualityTier;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.util.List;

/**
 * What ageing does to a drink:
 * <ul>
 * <li>In a cask: every 6 days adds 4% alcohol (up to the drink's most, BrewKind.maxAbv) and brings out another of the
 *     cask wood's notes (WoodTypes).</li>
 * <li>In bottles: 4 times slower, and it only deepens the flavour.</li>
 * <li>Flavour depth (0 to 4): a level per 6 days of ageing (cask days, plus bottle days over 4). Each level adds a
 *     quality star, and deeper drinks have richer effects (DrinkEffects).</li>
 * <li>Past its peak (BrewKind.peakDays) it loses a star every 12 days; past BrewKind.turnDays it has turned.</li>
 * <li>Cider: a cask turns it amber (over 24 days) and softens its fruit (a step every 12 days); bottles keep it fresh.</li>
 * </ul>
 */
public final class Ageing {
    private Ageing() {}

    public static final float DAYS_PER_STEP = 6.0F;
    public static final float ABV_PER_STEP = 4.0F;
    public static final float BOTTLE_SLOWER = 4.0F;
    public static final int MAX_DEPTH = 4;

    /** A drink as it is now: its alcohol, flavour depth, quality, the cask notes it has, and whether it's past its best. */
    public record Aged(float abv, float ageDays, int depth, int quality, List<String> notes, boolean pastPeak, boolean turned,
                       int color, java.util.Optional<FruitIntensity> intensity) {
        public MutableComponent notesText() {
            MutableComponent text = Component.empty();
            for (int i = 0; i < notes.size(); i++) {
                if (i > 0) text.append(", ");
                text.append(Component.translatable("flavor." + PCReferences.MODID + "." + notes.get(i)));
            }
            return text;
        }
    }

    /** Today's day number (the day clock, so sleeping counts). */
    public static long today(net.minecraft.world.level.Level level) {
        return level.getOverworldClockTime() / 24000L;
    }

    public static Aged of(Drink drink, long day) {
        float cask = drink.caskDays();
        float age = cask + drink.bottleDays(day) / BOTTLE_SLOWER;
        float abv = Math.min(Math.max(drink.abv(), drink.kind().maxAbv()), drink.abv() + ABV_PER_STEP * cask / DAYS_PER_STEP);
        int depth = Math.min(MAX_DEPTH, (int) (age / DAYS_PER_STEP));
        List<String> wood = drink.caskWood().map(id -> WoodTypes.profile(id).caskNotes()).orElse(List.of());
        List<String> notes = wood.subList(0, Math.min(wood.size(), (int) Math.ceil(cask / DAYS_PER_STEP)));
        boolean turned = age >= drink.kind().turnDays();
        boolean pastPeak = age > drink.kind().peakDays();
        int quality = drink.quality() + depth;
        if (pastPeak) quality -= (int) ((age - drink.kind().peakDays()) / 12.0F);
        if (turned) quality -= 3;
        // Cider: a cask ambers it and softens its fruit; bottles keep it as it was
        int color = drink.color();
        java.util.Optional<FruitIntensity> intensity = drink.intensity();
        if (drink.kind().caskColor() >= 0) color = mix(color, drink.kind().caskColor(), Math.min(1.0F, cask / 24.0F));
        if (drink.kind().caskSoftensFruit() && intensity.isPresent()) {
            int softened = Math.max(0, intensity.get().ordinal() - (int) (cask / 12.0F));
            intensity = java.util.Optional.of(FruitIntensity.values()[softened]);
        }
        return new Aged(abv, age, depth, QualityTier.clampLevel(quality), notes, pastPeak, turned, color, intensity);
    }

    private static int mix(int x, int y, float share) {
        int r = Math.round((x >> 16 & 0xFF) * (1 - share) + (y >> 16 & 0xFF) * share);
        int g = Math.round((x >> 8 & 0xFF) * (1 - share) + (y >> 8 & 0xFF) * share);
        int b = Math.round((x & 0xFF) * (1 - share) + (y & 0xFF) * share);
        return r << 16 | g << 8 | b;
    }
}
