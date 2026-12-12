package com.mowmaster.projectcookbook.Brewing;

import com.mowmaster.mowlib.tint.ITintHolder;
import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Quality.QualityHelper;
import com.mowmaster.projectcookbook.Quality.QualityTier;
import com.mowmaster.projectcookbook.Registry.PCBrewing;
import com.mowmaster.projectcookbook.Registry.PCBlockEntities;
import com.mowmaster.projectcookbook.Skills.Skill;
import com.mowmaster.projectcookbook.Skills.Skills;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * A fermenting jar's brew, through its stages:
 * <ol>
 * <li>Malting (instead): wheat steeped in a bucket or more of plain water sprouts into malt in 2 days.</li>
 * <li>Mixing: water and sugar (honey...), or wort for beer, go in; a hydrometer reads its sugar %, and so the alcohol it could make.</li>
 * <li>Primary fermentation, once yeast takes: over the brew's days (mead: 2 to 6) its sugar turns to alcohol, up to
 *     the yeast's tolerance. Time is the day clock, so sleeping through the night counts.</li>
 * <li>Fruit (optional), after primary's first days: a fruit's sugar ferments too, and the longer it's in (2 to 4 days)
 *     the stronger its flavour (FruitIntensity).</li>
 * <li>Filtered (filter cloth): the drink is settled (Drink) and can be drawn off into bottles. Finished drinks can be
 *     poured back in (to move or mix them). A wine aged 6 days can be filtered again (refined).</li>
 * <li>Sealed (clay jars only, a clay ball): a finished wine rests (Ageing: up to 12 days count).</li>
 * </ol>
 */
public class FermentingJarBlockEntity extends BlockEntity implements ITintHolder {
    public static final int CAPACITY = 3000;
    public static final int BUCKET = 1000;
    public static final int BOTTLE = 250;
    public static final int MAX_FRUIT = 8;
    /** Alcohol per % of sugar fermented (roughly the real Brix-to-ABV rule). */
    public static final float ABV_PER_SUGAR = 0.55F;
    private static final float TICKS_PER_DAY = 24000.0F;
    private static final int WATER_COLOR = 0x3F76E4;

    /** Malting (wheat steeping in water) and sealed (a wine resting in a clay jar) are last only so older saves keep their stages. */
    public enum Stage { EMPTY, MIXING, PRIMARY, FRUIT, FILTERED, MALTING, SEALED, DAIRY, VINEGAR, FISH, GRAIN, PICKLE }

    /** Days wheat steeps in water to sprout into malt. */
    public static final int MALT_DAYS = 2;
    public static final int MAX_MALT = 16;

    private Stage stage = Stage.EMPTY;
    private @Nullable BrewKind kind;
    private int volume;
    private float sugar;
    private int qualitySum;
    private int qualityCount;
    private @Nullable Yeast yeast;
    private int bonus;
    private long primaryStart;
    private @Nullable Identifier fruit;
    private int fruitCount;
    private float fruitSugar;
    private long fruitStart;
    private int fruitColor;
    private @Nullable Drink drink;
    /** A beer's hops and spices, from the wort that went in. */
    private @Nullable BeerProfile beer;
    private int maltGrain;
    private long maltStart;
    /** The first sugar source (must, honey...) and its quality, and whether everything since was the same at the same quality. */
    private @Nullable Identifier source;
    private int sourceQuality;
    private boolean sameSource = true;
    private int sourceCount;
    /** The fruit a fruit wine's must came from. */
    private @Nullable Identifier baseFruit;
    /** Must that went in on its skins (red and fruit wine): filtering it leaves pomace. */
    private int skins;
    /** Sugar sources from different fruits or flowers went in: no one base to name it for. */
    private boolean mixedBase;
    private long sealedAt;
    /** Milk or cream culturing in it (Dairy/DairyBatch), instead of a brew. */
    private com.mowmaster.projectcookbook.Dairy.@Nullable DairyBatch dairy;
    /** A brew souring into vinegar in it (Fermenting/VinegarBatch). */
    private com.mowmaster.projectcookbook.Fermenting.@Nullable VinegarBatch vinegar;
    /** Fish fermenting in it with salt (Fermenting/FishBatch). */
    private com.mowmaster.projectcookbook.Fermenting.@Nullable FishBatch fishBatch;
    /** Grain fermenting in it: kvass, boza or tarhana (Fermenting/GrainBatch). */
    private com.mowmaster.projectcookbook.Fermenting.@Nullable GrainBatch grainBatch;
    /** Vegetables pickling in vinegar or brine (Fermenting/PickleBatch). */
    private com.mowmaster.projectcookbook.Fermenting.@Nullable PickleBatch pickleBatch;

    public FermentingJarBlockEntity(BlockPos pos, BlockState state) {
        super(PCBlockEntities.FERMENTING_JAR.get(), pos, state);
    }

    public Stage stage() {
        return stage;
    }

    public int volume() {
        return volume;
    }

    public @Nullable Drink drink() {
        return drink;
    }

    public int maltGrain() {
        return maltGrain;
    }

    public @Nullable Identifier fruitItem() {
        return fruit;
    }

    public int fruitCount() {
        return fruitCount;
    }

    // ---- Dairy (Dairy/DairyBatch): milk or cream culturing ----

    public com.mowmaster.projectcookbook.Dairy.@Nullable DairyBatch dairy() {
        return dairy;
    }

    /** The day clock (for dairy setting times). */
    public long now() {
        return clock();
    }

    /** Milk or cream can go into an empty jar, or one already holding the same, not yet cultured. */
    public boolean canAddDairy(ItemStack stack) {
        if (stage == Stage.EMPTY) return com.mowmaster.projectcookbook.Dairy.DairyBatch.isBase(stack);
        return stage == Stage.DAIRY && dairy != null && dairy.canAdd(stack, room());
    }

    public void addDairy(ItemStack stack, int quality) {
        if (dairy == null) {
            dairy = com.mowmaster.projectcookbook.Dairy.DairyBatch.of(com.mowmaster.projectcookbook.Dairy.MilkKind.of(stack), stack.is(com.mowmaster.projectcookbook.Registry.PCDairy.CREAM.get()), clock());
            stage = Stage.DAIRY;
        }
        dairy.add(stack, quality);
        dairyChanged();
    }

    /** After changing the dairy batch: its volume shown (and an emptied batch ends). */
    public void dairyChanged() {
        if (dairy == null) return;
        if (dairy.volume() <= 0) {
            empty();
            return;
        }
        volume = dairy.volume();
        changed();
    }

    // ---- Vinegar (Fermenting/VinegarBatch): a brew souring ----

    public com.mowmaster.projectcookbook.Fermenting.@Nullable VinegarBatch vinegar() {
        return vinegar;
    }

    /** The finished brew in it starts souring (with a mother of vinegar, or left to the air). */
    public void startVinegar(boolean mother) {
        if (stage != Stage.FILTERED || drink == null) return;
        com.mowmaster.projectcookbook.Fermenting.VinegarKind kind = com.mowmaster.projectcookbook.Fermenting.VinegarKind.from(drink.kind());
        if (kind == null) return;
        vinegar = com.mowmaster.projectcookbook.Fermenting.VinegarBatch.start(kind, volume, drink.quality(), clock(), mother);
        drink = null;
        kind = null;
        stage = Stage.VINEGAR;
        changed();
    }

    /** A turned drink can go into an empty jar, or one already souring the same that isn't done. */
    public boolean canAddVinegar(com.mowmaster.projectcookbook.Fermenting.VinegarKind kind, int amount) {
        if (amount > room()) return false;
        if (stage == Stage.EMPTY) return true;
        return stage == Stage.VINEGAR && vinegar != null && vinegar.canAdd(kind, clock());
    }

    public void addVinegar(com.mowmaster.projectcookbook.Fermenting.VinegarKind kind, int amount, int quality) {
        if (stage == Stage.EMPTY || vinegar == null) {
            vinegar = com.mowmaster.projectcookbook.Fermenting.VinegarBatch.start(kind, amount, quality, clock(), false);
            stage = Stage.VINEGAR;
        } else {
            vinegar.add(amount, quality);
        }
        volume = vinegar.volume();
        changed();
    }

    /** After drawing vinegar off: its volume shown (and an emptied jar ends). */
    public void vinegarChanged() {
        if (vinegar == null) return;
        if (vinegar.volume() <= 0) {
            empty();
            return;
        }
        volume = vinegar.volume();
        changed();
    }

    // ---- Fish (Fermenting/FishBatch): fish sauce, or brined fish ----

    public com.mowmaster.projectcookbook.Fermenting.@Nullable FishBatch fish() {
        return fishBatch;
    }

    /** Only water in it (for brining fish). */
    public boolean isPlainWater() {
        return stage == Stage.MIXING && volume > 0 && sugar <= 0.0F && kind == null && fruit == null && yeast == null;
    }

    public boolean canAddFish(ItemStack stack) {
        if (stage == Stage.EMPTY) return com.mowmaster.projectcookbook.Fermenting.FishBatch.isSauceFish(stack);
        if (isPlainWater()) return com.mowmaster.projectcookbook.Fermenting.FishBatch.isBrineFish(stack) && room() >= com.mowmaster.projectcookbook.Fermenting.FishBatch.FISH_VOLUME;
        return stage == Stage.FISH && fishBatch != null && fishBatch.canAddFish(stack, room(), clock());
    }

    public void addFish(ItemStack stack, int quality) {
        if (stage != Stage.FISH || fishBatch == null) {
            fishBatch = com.mowmaster.projectcookbook.Fermenting.FishBatch.start(isPlainWater() ? volume : 0, clock());
            stage = Stage.FISH;
        }
        fishBatch.addFish(stack, quality);
        fishChanged();
    }

    /** After changing the fish batch: its volume shown (and a finished one ends). */
    public void fishChanged() {
        if (fishBatch == null) return;
        if (fishBatch.finished()) {
            empty();
            return;
        }
        volume = Math.min(CAPACITY, fishBatch.volume());
        changed();
    }

    // ---- Grain (Fermenting/GrainBatch): kvass, boza, tarhana ----

    public com.mowmaster.projectcookbook.Fermenting.@Nullable GrainBatch grain() {
        return grainBatch;
    }

    /** Starts a grain batch: in its plain water (kvass, boza), or in an empty jar (tarhana). */
    public void startGrain(com.mowmaster.projectcookbook.Fermenting.GrainBatch.Kind kind) {
        grainBatch = com.mowmaster.projectcookbook.Fermenting.GrainBatch.start(kind, isPlainWater() ? volume : 0);
        stage = Stage.GRAIN;
    }

    /** After changing the grain batch: its volume shown (and a finished one ends). */
    public void grainChanged() {
        if (grainBatch == null) return;
        if (grainBatch.finished()) {
            empty();
            return;
        }
        volume = Math.min(CAPACITY, grainBatch.volume());
        changed();
    }

    // ---- Pickles (Fermenting/PickleBatch): in vinegar or brine ----

    public com.mowmaster.projectcookbook.Fermenting.@Nullable PickleBatch pickles() {
        return pickleBatch;
    }

    /** A bottle of vinegar: into an empty jar (starting pickles), or more of it. */
    public void addPickleVinegar(int quality) {
        if (stage != Stage.PICKLE || pickleBatch == null) {
            pickleBatch = com.mowmaster.projectcookbook.Fermenting.PickleBatch.vinegar();
            stage = Stage.PICKLE;
        }
        pickleBatch.addVinegar(quality);
        picklesChanged();
    }

    /** Salt: into plain water (a brine for fermenting vegetables), or more of it. */
    public void addPickleSalt() {
        if (stage != Stage.PICKLE || pickleBatch == null) {
            pickleBatch = com.mowmaster.projectcookbook.Fermenting.PickleBatch.brine(volume);
            stage = Stage.PICKLE;
        }
        pickleBatch.salt();
        picklesChanged();
    }

    /** After changing the pickles: the volume shown (and once they're all out, the jar's emptied). */
    public void picklesChanged() {
        if (pickleBatch == null) return;
        if (pickleBatch.finished()) {
            empty();
            return;
        }
        volume = Math.min(CAPACITY, pickleBatch.volume());
        changed();
    }

    /** A clay jar (ClayJarBlock): rougher wine when it ferments in it, but it can seal a wine to rest. */
    public boolean isClay() {
        return getBlockState().getBlock() instanceof ClayJarBlock;
    }

    // ---- Reading the brew (any side: the day clock is synced) ----

    private long clock() {
        return level == null ? 0L : level.getOverworldClockTime();
    }

    public float primaryDays() {
        return stage == Stage.PRIMARY || stage == Stage.FRUIT ? (clock() - primaryStart) / TICKS_PER_DAY : 0.0F;
    }

    public float fruitDays() {
        return stage == Stage.FRUIT ? (clock() - fruitStart) / TICKS_PER_DAY : 0.0F;
    }

    /** Sugar % as mixed (all the sugar that went in, over the volume). */
    public float startingSugar() {
        return volume <= 0 ? 0.0F : (sugar + fruitSugar) * 100.0F / volume;
    }

    /** The most alcohol it could make (its sugar, up to the yeast's tolerance if it has any). */
    public float potentialAbv() {
        float abv = startingSugar() * ABV_PER_SUGAR;
        return yeast != null ? Math.min(abv, yeast.tolerance()) : abv;
    }

    /** Alcohol so far: primary's sugar over its days, and the fruit's over its own. */
    public float abv() {
        if (stage == Stage.FILTERED || stage == Stage.SEALED) return drink != null ? drink.abv() : 0.0F;
        if (kind == null || yeast == null || volume <= 0 || (stage != Stage.PRIMARY && stage != Stage.FRUIT)) return 0.0F;
        float base = sugar * 100.0F / volume * ABV_PER_SUGAR * Math.min(1.0F, primaryDays() / kind.primaryFullDays());
        float fromFruit = fruitSugar * 100.0F / volume * ABV_PER_SUGAR * Math.min(1.0F, fruitDays() / FruitIntensity.FULL_DAYS);
        return Math.min(yeast.tolerance(), base + fromFruit);
    }

    /** Sugar % left (what a hydrometer reads once it's fermenting). */
    public float sugarLeft() {
        if (stage == Stage.FILTERED || stage == Stage.SEALED) return drink != null ? drink.sugar() : 0.0F;
        return Math.max(0.0F, startingSugar() - abv() / ABV_PER_SUGAR);
    }

    public boolean primaryDone() {
        return kind != null && primaryDays() >= kind.primaryMinDays();
    }

    public boolean canFilter() {
        if (stage == Stage.FRUIT) return fruitDays() >= FruitIntensity.MIN_DAYS;
        return stage == Stage.PRIMARY && primaryDone();
    }

    public int color() {
        if (dairy != null) return dairy.color(clock(), isClay());
        if (vinegar != null) return vinegar.color(clock(), isClay());
        if (fishBatch != null) return fishBatch.color(clock());
        if (grainBatch != null) return grainBatch.color();
        if (pickleBatch != null) return pickleBatch.color();
        if (drink != null) return drink.color();
        int base = kind != null ? kind.color() : WATER_COLOR;
        return fruit != null ? mix(base, fruitColor) : base;
    }

    private static int mix(int a, int b) {
        int r = ((a >> 16 & 0xFF) + (b >> 16 & 0xFF)) / 2, g = ((a >> 8 & 0xFF) + (b >> 8 & 0xFF)) / 2, bl = ((a & 0xFF) + (b & 0xFF)) / 2;
        return r << 16 | g << 8 | bl;
    }

    // ---- Adding things ----

    public int room() {
        return CAPACITY - volume;
    }

    public boolean canAddBase() {
        return stage == Stage.EMPTY || stage == Stage.MIXING;
    }

    // ---- Malting: wheat in plain water sprouts into malt ----

    /** Wheat can go into plain water (a bucket or more, nothing else in it), up to MAX_MALT. */
    public boolean canAddGrain() {
        if (stage == Stage.MALTING) return maltGrain < MAX_MALT;
        return stage == Stage.MIXING && kind == null && sugar <= 0 && volume >= BUCKET;
    }

    public void addGrain(int quality) {
        if (stage != Stage.MALTING) {
            stage = Stage.MALTING;
            maltStart = clock();
        }
        maltGrain++;
        qualitySum += quality;
        qualityCount++;
        changed();
    }

    public float maltDays() {
        return stage == Stage.MALTING ? (clock() - maltStart) / TICKS_PER_DAY : 0.0F;
    }

    public boolean maltReady() {
        return stage == Stage.MALTING && maltDays() >= MALT_DAYS;
    }

    /** Takes the malt out (the water goes with it), once it has sprouted; else empty. */
    public ItemStack takeMalt() {
        if (!maltReady() || maltGrain <= 0) return ItemStack.EMPTY;
        ItemStack malt = new ItemStack(PCBrewing.MALT.get(), maltGrain);
        QualityHelper.withLevel(malt, qualityCount > 0 ? Math.round((float) qualitySum / qualityCount) : 0);
        empty();
        return malt;
    }

    // ---- Wort makes beer ----

    /** Pours in a bucket of wort: its sugar, and its hops and spices (mixed with any wort already in). False if it's a different brew. */
    public boolean addWort(Wort wort, int quality) {
        if (kind != null && kind != BrewKind.BEER) return false;
        float share = (float) BUCKET / (volume + BUCKET);
        beer = beer == null ? wort.profile() : beer.blend(wort.profile(), share);
        kind = BrewKind.BEER;
        volume += BUCKET;
        sugar += wort.sugar() * BUCKET / 100.0F;
        qualitySum += quality;
        qualityCount++;
        stage = Stage.MIXING;
        changed();
        return true;
    }

    public void addWater(int amount) {
        volume += amount;
        stage = Stage.MIXING;
        changed();
    }

    /** Adds a sugar source (honey, must, juice...): it decides what the brew is. False if it's a different brew. */
    public boolean addSugar(BrewSugar source, int quality, @Nullable Identifier item) {
        return addSugar(source, quality, item, null);
    }

    /**
     * As addSugar, with the flower a honey is from (Apiarist/FlowerHoney): a mead of one flower's honey is named for it
     * and has its effect. Different flowers' honeys (or fruit musts) mixed make a plain one.
     */
    public boolean addSugar(BrewSugar source, int quality, @Nullable Identifier item, @Nullable Identifier flower) {
        if (kind != null && kind != source.kind()) return false;
        Identifier base = flower != null ? flower : source.fruit().orElse(null);
        if (sourceCount == 0) baseFruit = base;
        else if (!java.util.Objects.equals(baseFruit, base)) mixedBase = true;
        if (sourceCount == 0) {
            this.source = item;
            sourceQuality = quality;
        } else if (item == null || !item.equals(this.source) || quality != sourceQuality) {
            sameSource = false;
        }
        sourceCount++;
        if (source.kind().onSkins()) skins++;
        kind = source.kind();
        volume += source.volume();
        sugar += source.sugar();
        qualitySum += quality;
        qualityCount++;
        stage = Stage.MIXING;
        changed();
        return true;
    }

    public boolean canAddYeast() {
        return stage == Stage.MIXING && kind != null && sugar > 0 && volume > 0;
    }

    /** Pitches yeast: it takes (primary fermentation starts) or it doesn't. Returns whether it took. */
    public boolean addYeast(Yeast added, @Nullable Player player, RandomSource random) {
        if (!canAddYeast()) return false;
        if (random.nextFloat() >= added.chance(player)) return false;
        yeast = added;
        bonus = added.bonus(random);
        primaryStart = clock();
        stage = Stage.PRIMARY;
        changed();
        return true;
    }

    public boolean canAddFruit(Identifier item) {
        // Mead keeps to its honey's flower: no fruit in it (its effects come from the flower, as a suspicious stew's do)
        if (kind == BrewKind.MEAD) return false;
        if (stage == Stage.PRIMARY) return primaryDone();
        return stage == Stage.FRUIT && item.equals(fruit) && fruitCount < MAX_FRUIT;
    }

    public void addFruit(Identifier item, BrewFruit data, int quality) {
        if (stage == Stage.PRIMARY) {
            fruit = item;
            fruitStart = clock();
            fruitColor = data.color();
            stage = Stage.FRUIT;
        }
        fruitCount++;
        volume += data.volume();
        fruitSugar += data.sugar();
        qualitySum += quality;
        qualityCount++;
        changed();
    }

    /** Whether a wine's must was all one grape (or berry) at one quality, at least 4 of them: better wine. */
    public boolean singleSource() {
        return kind != null && kind.isWine() && sameSource && sourceCount >= 4;
    }

    /**
     * Filters it: the drink is settled (its quality capped by the filterer's Brewing skill). A wine of a single grape is
     * better for it; one fermented in a clay jar is rougher. Returns the pomace left (red and fruit wines: their skins).
     */
    public int filter(@Nullable Player player) {
        if (!canFilter() || kind == null || yeast == null) return 0;
        int quality = (qualityCount > 0 ? Math.round((float) qualitySum / qualityCount) : 0) + bonus;
        if (singleSource()) quality++;
        if (isClay() && kind.isWine()) quality--;
        if (player != null) quality = Math.min(quality, Skills.qualityCap(player, Skill.BREWING));
        quality = QualityTier.clampLevel(quality);
        Optional<FruitIntensity> intensity = fruit != null ? Optional.ofNullable(FruitIntensity.ofDays(fruitDays())) : Optional.empty();
        Optional<Identifier> flavour = Optional.ofNullable(fruit != null ? fruit : mixedBase ? null : baseFruit);
        drink = Drink.fresh(kind, abv(), sugarLeft(), flavour, intensity, quality, yeast, color(), Optional.ofNullable(beer));
        stage = Stage.FILTERED;
        int pomace = kind.onSkins() ? (skins + 1) / 2 : 0;
        changed();
        return pomace;
    }

    // ---- Finished drinks: poured in (to move or mix them), refined, sealed to rest ----

    /** A finished drink can be poured into an empty jar, or one holding a drink it can't be told from. */
    public boolean canPourIn(Drink added, int amount) {
        if (room() < amount) return false;
        return stage == Stage.EMPTY || (stage == Stage.FILTERED && drink != null && drink.similar(added));
    }

    /** A still's spirit drips into an empty jar, or one already collecting the same spirit (its quality may shift as the run goes). */
    public boolean canCollectSpirit(Drink spirit, int amount) {
        if (room() < amount) return false;
        return stage == Stage.EMPTY || (stage == Stage.FILTERED && drink != null && drink.kind() == spirit.kind() && drink.fruit().equals(spirit.fruit()));
    }

    public void pourIn(Drink added, int amount, long day) {
        Drink poured = added.unbottled(day);
        if (stage == Stage.EMPTY || drink == null) {
            drink = poured;
            kind = poured.kind();
            volume = amount;
            stage = Stage.FILTERED;
        } else {
            drink = drink.blend(volume, poured, amount, day);
            volume += amount;
        }
        changed();
    }

    /** A wine aged 6 days or more (in a cask, clay or bottles) can be filtered again: it can then be exquisite. */
    public boolean canRefine(long day) {
        return stage == Stage.FILTERED && drink != null && drink.kind().isWine() && !drink.refined()
                && Ageing.of(drink, day).ageDays() >= Ageing.REFINE_AFTER_DAYS;
    }

    public void refine() {
        if (drink == null) return;
        drink = drink.asRefined();
        changed();
    }

    /** A clay jar can be sealed over a finished wine, to rest it. */
    public boolean canSeal() {
        return isClay() && stage == Stage.FILTERED && drink != null && drink.kind().isWine();
    }

    public void seal() {
        if (!canSeal()) return;
        stage = Stage.SEALED;
        sealedAt = clock();
        changed();
    }

    public float sealedDays() {
        return stage == Stage.SEALED ? Math.max(0.0F, (clock() - sealedAt) / TICKS_PER_DAY) : 0.0F;
    }

    /** Opens it: the wine has rested for the days it was sealed. */
    public void unseal() {
        if (stage != Stage.SEALED || drink == null) return;
        drink = drink.clayAged(sealedDays());
        stage = Stage.FILTERED;
        changed();
    }

    /** Draws this much (a bottle's, a bucket's) of the finished drink, or null if there isn't that much. */
    public @Nullable Drink draw(int amount) {
        if (stage != Stage.FILTERED || drink == null || volume < amount) return null;
        Drink drawn = drink;
        volume -= amount;
        if (volume <= 0) empty();
        else changed();
        return drawn;
    }

    public void empty() {
        stage = Stage.EMPTY;
        kind = null;
        volume = 0;
        sugar = 0;
        qualitySum = 0;
        qualityCount = 0;
        yeast = null;
        bonus = 0;
        fruit = null;
        fruitCount = 0;
        fruitSugar = 0;
        drink = null;
        beer = null;
        maltGrain = 0;
        maltStart = 0;
        source = null;
        sourceQuality = 0;
        sameSource = true;
        sourceCount = 0;
        baseFruit = null;
        skins = 0;
        mixedBase = false;
        sealedAt = 0;
        dairy = null;
        vinegar = null;
        fishBatch = null;
        grainBatch = null;
        pickleBatch = null;
        changed();
    }

    /** How full it looks: 0 to 8. */
    public int fillLevel() {
        return volume <= 0 ? 0 : Mth.clamp((int) Math.ceil(volume * 8.0 / CAPACITY), 1, 8);
    }

    private void changed() {
        setChanged();
        if (level == null || level.isClientSide()) return;
        BlockState state = getBlockState();
        if (state.hasProperty(FermentingJarBlock.LEVEL) && state.getValue(FermentingJarBlock.LEVEL) != fillLevel()) {
            level.setBlock(worldPosition, state.setValue(FermentingJarBlock.LEVEL, fillLevel()), Block.UPDATE_ALL);
        } else {
            level.sendBlockUpdated(worldPosition, state, state, Block.UPDATE_CLIENTS);
        }
    }

    // ---- The hydrometer's reading (the dairy thermometer's, for milk or cream) ----

    public List<Component> dairyReadings() {
        List<Component> lines = new ArrayList<>();
        lines.add(getBlockState().getBlock().getName().withStyle(ChatFormatting.BOLD));
        if (dairy != null) lines.addAll(dairy.readings(clock(), isClay()));
        return lines;
    }

    /**
     * The hydrometer's top HUD lines (Hud: compact): what's in it and how much (out of the most it holds) on one line,
     * then how long it's aged (or, before it's a drink, its stage).
     */
    public List<Component> compactReadings() {
        String key = "jar." + PCReferences.MODID + ".";
        List<Component> lines = new ArrayList<>();
        if (stage == Stage.EMPTY) {
            lines.add(Component.translatable(key + "empty").withStyle(ChatFormatting.GRAY));
            return lines;
        }
        boolean isDrink = (stage == Stage.FILTERED || stage == Stage.SEALED) && drink != null;
        Drink shown = isDrink ? (stage == Stage.SEALED ? drink.clayAged(sealedDays()) : drink) : null;
        Component name = shown != null ? shown.name() : kind != null ? kind.displayName() : Component.translatable(key + "stage." + stage.name().toLowerCase());
        lines.add(Component.translatable("hydrometer." + PCReferences.MODID + ".compact_contents", name, volume, CAPACITY).withStyle(ChatFormatting.GOLD));
        if (shown != null) {
            Component age = shown.compactAge(level != null ? Ageing.today(level) : 0L);
            if (age != null) lines.add(age);
        } else if (kind != null) {
            lines.add(Component.translatable(key + "stage." + stage.name().toLowerCase()).withStyle(ChatFormatting.YELLOW));
        }
        return lines;
    }

    public List<Component> readings() {
        String key = "jar." + PCReferences.MODID + ".";
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable("block." + PCReferences.MODID + ".fermenting_jar").withStyle(ChatFormatting.BOLD));
        if (stage == Stage.EMPTY) {
            lines.add(Component.translatable(key + "empty").withStyle(ChatFormatting.GRAY));
            return lines;
        }
        lines.add(Component.translatable(key + "volume", volume, CAPACITY).withStyle(ChatFormatting.GRAY));
        if (kind != null) lines.add(kind.displayName().copy().withStyle(ChatFormatting.GOLD));
        lines.add(Component.translatable(key + "stage." + stage.name().toLowerCase()).withStyle(ChatFormatting.YELLOW));
        if (stage == Stage.PICKLE && pickleBatch != null) {
            lines.addAll(pickleBatch.readings(clock()));
            return lines;
        }
        if (stage == Stage.GRAIN && grainBatch != null) {
            lines.addAll(grainBatch.readings(clock()));
            return lines;
        }
        if (stage == Stage.FISH && fishBatch != null) {
            lines.addAll(fishBatch.readings(clock()));
            return lines;
        }
        if (stage == Stage.VINEGAR && vinegar != null) {
            lines.addAll(vinegar.readings(clock(), isClay()));
            return lines;
        }
        if (stage == Stage.DAIRY && dairy != null) {
            lines.add(Component.translatable(key + "use_thermometer").withStyle(ChatFormatting.DARK_GRAY));
            return lines;
        }
        if (stage == Stage.MALTING) {
            lines.add(Component.translatable(key + "malting", maltGrain, String.format("%.1f", maltDays()), MALT_DAYS).withStyle(ChatFormatting.GRAY));
            if (maltReady()) lines.add(Component.translatable(key + "malt_ready").withStyle(ChatFormatting.GREEN));
            return lines;
        }
        if ((stage == Stage.FILTERED || stage == Stage.SEALED) && drink != null) {
            Drink shown = stage == Stage.SEALED ? drink.clayAged(sealedDays()) : drink;
            lines.add(shown.name().copy().withStyle(ChatFormatting.UNDERLINE));
            if (stage == Stage.SEALED) {
                lines.add(Component.translatable(key + "sealed_days", String.format("%.1f", sealedDays()), (int) Ageing.CLAY_MAX_DAYS).withStyle(ChatFormatting.GRAY));
            }
            long today = level != null ? Ageing.today(level) : 0L;
            lines.addAll(shown.describe(today));
            if (stage == Stage.FILTERED && canRefine(today)) lines.add(Component.translatable(key + "can_refine").withStyle(ChatFormatting.GREEN));
            lines.add(QualityTier.describe(Ageing.of(shown, today).quality()));
            return lines;
        }
        lines.add(Component.translatable(key + "sugar", String.format("%.1f", sugarLeft())).withStyle(ChatFormatting.AQUA));
        if (beer != null) lines.addAll(beer.describe());
        lines.add(Component.translatable(key + "potential", String.format("%.1f", potentialAbv())).withStyle(ChatFormatting.GRAY));
        if (stage == Stage.PRIMARY || stage == Stage.FRUIT) {
            lines.add(Component.translatable(key + "abv", String.format("%.1f", abv())).withStyle(ChatFormatting.GOLD));
            lines.add(Component.translatable(key + "yeast", yeast != null ? yeast.displayName() : Component.empty()).withStyle(ChatFormatting.DARK_GRAY));
            float days = primaryDays();
            lines.add(Component.translatable(primaryDone() ? key + "primary_done" : key + "primary_days", String.format("%.1f", days), kind.primaryMinDays(), kind.primaryFullDays()).withStyle(ChatFormatting.GRAY));
        }
        if (stage == Stage.FRUIT && fruit != null) {
            FruitIntensity intensity = FruitIntensity.ofDays(fruitDays());
            lines.add(Component.translatable(key + "fruit", BuiltInRegistries.ITEM.getValue(fruit).getDefaultInstance().getHoverName(), fruitCount, String.format("%.1f", fruitDays()),
                    intensity != null ? intensity.displayName() : Component.translatable(key + "fruit_not_yet")).withStyle(ChatFormatting.LIGHT_PURPLE));
        }
        if (singleSource()) lines.add(Component.translatable(key + "single_source").withStyle(ChatFormatting.LIGHT_PURPLE));
        if (canFilter()) lines.add(Component.translatable(key + "can_filter").withStyle(ChatFormatting.GREEN));
        return lines;
    }

    // ---- Tint: the liquid's colour ----

    @Override
    public int getColor(int region) {
        return color();
    }

    @Override
    public void setColor(int region, int color) {
    }

    @Override
    public int getTint(int tintIndex) {
        return color();
    }

    // ---- Saving ----

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        stage = Stage.values()[Mth.clamp(input.getIntOr("stage", 0), 0, Stage.values().length - 1)];
        kind = input.read("kind", BrewKind.CODEC).orElse(null);
        volume = input.getIntOr("volume", 0);
        sugar = input.getFloatOr("sugar", 0.0F);
        qualitySum = input.getIntOr("quality_sum", 0);
        qualityCount = input.getIntOr("quality_count", 0);
        yeast = input.read("yeast", Yeast.CODEC).orElse(null);
        bonus = input.getIntOr("bonus", 0);
        primaryStart = input.getLongOr("primary_start", 0L);
        fruit = input.read("fruit", Identifier.CODEC).orElse(null);
        fruitCount = input.getIntOr("fruit_count", 0);
        fruitSugar = input.getFloatOr("fruit_sugar", 0.0F);
        fruitStart = input.getLongOr("fruit_start", 0L);
        fruitColor = input.getIntOr("fruit_color", 0);
        drink = input.read("drink", Drink.CODEC).orElse(null);
        beer = input.read("beer", BeerProfile.CODEC).orElse(null);
        maltGrain = input.getIntOr("malt_grain", 0);
        maltStart = input.getLongOr("malt_start", 0L);
        source = input.read("source", Identifier.CODEC).orElse(null);
        sourceQuality = input.getIntOr("source_quality", 0);
        sameSource = input.getBooleanOr("same_source", true);
        sourceCount = input.getIntOr("source_count", 0);
        baseFruit = input.read("base_fruit", Identifier.CODEC).orElse(null);
        skins = input.getIntOr("skins", 0);
        mixedBase = input.getBooleanOr("mixed_base", false);
        sealedAt = input.getLongOr("sealed_at", 0L);
        dairy = input.read("dairy", com.mowmaster.projectcookbook.Dairy.DairyBatch.CODEC).orElse(null);
        vinegar = input.read("vinegar", com.mowmaster.projectcookbook.Fermenting.VinegarBatch.CODEC).orElse(null);
        fishBatch = input.read("fish", com.mowmaster.projectcookbook.Fermenting.FishBatch.CODEC).orElse(null);
        grainBatch = input.read("grain", com.mowmaster.projectcookbook.Fermenting.GrainBatch.CODEC).orElse(null);
        pickleBatch = input.read("pickles", com.mowmaster.projectcookbook.Fermenting.PickleBatch.CODEC).orElse(null);
        if (level != null && level.isClientSide()) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("stage", stage.ordinal());
        output.storeNullable("kind", BrewKind.CODEC, kind);
        output.putInt("volume", volume);
        output.putFloat("sugar", sugar);
        output.putInt("quality_sum", qualitySum);
        output.putInt("quality_count", qualityCount);
        output.storeNullable("yeast", Yeast.CODEC, yeast);
        output.putInt("bonus", bonus);
        output.putLong("primary_start", primaryStart);
        output.storeNullable("fruit", Identifier.CODEC, fruit);
        output.putInt("fruit_count", fruitCount);
        output.putFloat("fruit_sugar", fruitSugar);
        output.putLong("fruit_start", fruitStart);
        output.putInt("fruit_color", fruitColor);
        output.storeNullable("drink", Drink.CODEC, drink);
        output.storeNullable("beer", BeerProfile.CODEC, beer);
        output.putInt("malt_grain", maltGrain);
        output.putLong("malt_start", maltStart);
        output.storeNullable("source", Identifier.CODEC, source);
        output.putInt("source_quality", sourceQuality);
        output.putBoolean("same_source", sameSource);
        output.putInt("source_count", sourceCount);
        output.storeNullable("base_fruit", Identifier.CODEC, baseFruit);
        output.putInt("skins", skins);
        output.putBoolean("mixed_base", mixedBase);
        output.putLong("sealed_at", sealedAt);
        output.storeNullable("dairy", com.mowmaster.projectcookbook.Dairy.DairyBatch.CODEC, dairy);
        output.storeNullable("vinegar", com.mowmaster.projectcookbook.Fermenting.VinegarBatch.CODEC, vinegar);
        output.storeNullable("fish", com.mowmaster.projectcookbook.Fermenting.FishBatch.CODEC, fishBatch);
        output.storeNullable("grain", com.mowmaster.projectcookbook.Fermenting.GrainBatch.CODEC, grainBatch);
        output.storeNullable("pickles", com.mowmaster.projectcookbook.Fermenting.PickleBatch.CODEC, pickleBatch);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }
}
