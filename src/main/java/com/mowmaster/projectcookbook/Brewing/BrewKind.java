package com.mowmaster.projectcookbook.Brewing;

import com.mojang.serialization.Codec;
import com.mowmaster.projectcookbook.PCReferences;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;

/**
 * What a brew is, from its sugar (BrewSugar): mead from honey, cider from pressed apples, beer from wort, and red, white and fruit wines from grape and berry must. Each ferments for its
 * own time: primary fermentation is done enough to move on after primaryMinDays, and has turned all the sugar it can
 * into alcohol by primaryFullDays (stopping sooner leaves a sweeter, weaker drink). Ageing: the strongest a cask can
 * take it, how long it improves, and when it turns (Ageing).
 */
public enum BrewKind implements StringRepresentable {
    MEAD("mead", 2, 6, 0xE3A93B, 20.0F, 48, 96),
    /** From pressed apple juice. A cask softens its fruit and turns it amber; bottles keep it fresh. */
    CIDER("cider", 1, 4, 0xE8D58A, 12.0F, 36, 72),
    /** From wort (boiled crushed malt or grain, with hops and spices): see BeerProfile. Barrel ageing suits it for 4 to 24 days. */
    BEER("beer", 2, 5, 0xD9A441, 10.0F, 24, 40),
    /** From red grapes crushed into must, fermented on their skins. Ages long. */
    RED_WINE("red_wine", 1, 4, 0x7A1E2C, 16.0F, 72, 160),
    /** From white grapes, crushed and pressed. */
    WHITE_WINE("white_wine", 1, 4, 0xE6D47E, 14.0F, 48, 110),
    /** From berries crushed into must (named for its fruit). */
    FRUIT_WINE("fruit_wine", 1, 4, 0xB0305A, 14.0F, 40, 90),
    // Spirits, from the alcohol still (Spirits): distilled from a finished brew, they don't ferment; casks colour and
    // deepen them slowly, and they keep a long time
    /** From beer. */
    WHISKEY("whiskey", 1, 1, Spirits.CLEAR, 40.0F, 120, 600),
    /** From red or white wine. */
    BRANDY("brandy", 1, 1, Spirits.CLEAR, 40.0F, 120, 600),
    /** From cider. */
    APPLE_BRANDY("apple_brandy", 1, 1, Spirits.CLEAR, 40.0F, 100, 500),
    /** From mead. */
    HONEY_SPIRIT("honey_spirit", 1, 1, Spirits.CLEAR, 40.0F, 100, 500),
    /** From fruit wine (named for its fruit). */
    FRUIT_BRANDY("fruit_brandy", 1, 1, Spirits.CLEAR, 40.0F, 80, 400),
    /** From pomace and water. */
    GRAPPA("grappa", 1, 1, Spirits.CLEAR, 40.0F, 60, 400);

    public static final Codec<BrewKind> CODEC = StringRepresentable.fromEnum(BrewKind::values);

    private final String name;
    private final int primaryMinDays;
    private final int primaryFullDays;
    private final int color;
    private final float maxAbv;
    private final int peakDays;
    private final int turnDays;

    BrewKind(String name, int primaryMinDays, int primaryFullDays, int color, float maxAbv, int peakDays, int turnDays) {
        this.name = name;
        this.primaryMinDays = primaryMinDays;
        this.primaryFullDays = primaryFullDays;
        this.color = color;
        this.maxAbv = maxAbv;
        this.peakDays = peakDays;
        this.turnDays = turnDays;
    }

    /** The strongest cask ageing can take it (ABV %). */
    public float maxAbv() {
        return maxAbv;
    }

    /** Days of ageing (cask days, or bottle days over 4) it keeps improving for; after that it slowly declines. */
    public int peakDays() {
        return peakDays;
    }

    /** Days of ageing after which it has turned (gone off). */
    public int turnDays() {
        return turnDays;
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    /**
     * Whether its effects build on the effects food gave (Food/FoodEffects.enhance): fruit and grain drinks and their
     * spirits do; mead and honey spirit keep their flower's effects as they are.
     */
    public boolean enhancesFood() {
        return this != MEAD && this != HONEY_SPIRIT;
    }

    public int primaryMinDays() {
        return primaryMinDays;
    }

    public int primaryFullDays() {
        return primaryFullDays;
    }

    public int color() {
        return color;
    }

    /** The colour cask ageing takes it towards (over 24 days), or -1 if it keeps its own (cider and brown spirits amber). */
    public int caskColor() {
        if (this == CIDER) return 0xB8742A;
        if (this == WHISKEY || this == BRANDY || this == APPLE_BRANDY || this == HONEY_SPIRIT) return Spirits.CASK_AMBER;
        return -1;
    }

    /** Whether a cask softens its fruit flavour (a step every 12 days) where bottles keep it (cider). */
    public boolean caskSoftensFruit() {
        return this == CIDER;
    }

    /** What drinking it mainly does (DrinkEffects): mead regenerates, cider quickens, beer strengthens; red wine Health Boost, white Speed, fruit Jump Boost. */
    public net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> baseEffect() {
        return switch (this) {
            case MEAD -> net.minecraft.world.effect.MobEffects.REGENERATION;
            case CIDER -> net.minecraft.world.effect.MobEffects.HASTE;
            case BEER -> net.minecraft.world.effect.MobEffects.STRENGTH;
            case RED_WINE -> net.minecraft.world.effect.MobEffects.HEALTH_BOOST;
            case WHITE_WINE -> net.minecraft.world.effect.MobEffects.SPEED;
            case FRUIT_WINE -> net.minecraft.world.effect.MobEffects.JUMP_BOOST;
            case WHISKEY -> net.minecraft.world.effect.MobEffects.FIRE_RESISTANCE;
            case BRANDY -> net.minecraft.world.effect.MobEffects.ABSORPTION;
            case APPLE_BRANDY -> net.minecraft.world.effect.MobEffects.HASTE;
            case HONEY_SPIRIT -> net.minecraft.world.effect.MobEffects.REGENERATION;
            case FRUIT_BRANDY -> net.minecraft.world.effect.MobEffects.SPEED;
            case GRAPPA -> net.minecraft.world.effect.MobEffects.RESISTANCE;
        };
    }

    /**
     * Wines: they can rest in a sealed clay jar, a whole batch of one grape (or berry) at one quality is better for it,
     * fermenting on skins leaves pomace when filtered (red and fruit wines), and they need filtering again after ageing
     * to reach exquisite quality.
     */
    public boolean isWine() {
        return this == RED_WINE || this == WHITE_WINE || this == FRUIT_WINE;
    }

    /** A spirit from the still (it can be distilled once more, but not fermented). */
    public boolean isSpirit() {
        return ordinal() >= WHISKEY.ordinal();
    }

    /** Whether it ferments on its skins (red and fruit wines): filtering it leaves pomace. */
    public boolean onSkins() {
        return this == RED_WINE || this == FRUIT_WINE;
    }

    public Component displayName() {
        return Component.translatable("brew." + PCReferences.MODID + "." + name);
    }
}
