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
 * <li>Filtered (filter cloth): the drink is settled (Drink) and can be drawn off into bottles.</li>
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

    /** Malting (wheat steeping in water) is last only so older saves keep their stages. */
    public enum Stage { EMPTY, MIXING, PRIMARY, FRUIT, FILTERED, MALTING }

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
        if (stage == Stage.FILTERED) return drink != null ? drink.abv() : 0.0F;
        if (kind == null || yeast == null || volume <= 0 || (stage != Stage.PRIMARY && stage != Stage.FRUIT)) return 0.0F;
        float base = sugar * 100.0F / volume * ABV_PER_SUGAR * Math.min(1.0F, primaryDays() / kind.primaryFullDays());
        float fromFruit = fruitSugar * 100.0F / volume * ABV_PER_SUGAR * Math.min(1.0F, fruitDays() / FruitIntensity.FULL_DAYS);
        return Math.min(yeast.tolerance(), base + fromFruit);
    }

    /** Sugar % left (what a hydrometer reads once it's fermenting). */
    public float sugarLeft() {
        if (stage == Stage.FILTERED) return drink != null ? drink.sugar() : 0.0F;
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

    /** Adds a sugar source (honey...): it decides what the brew is. False if it's a different brew. */
    public boolean addSugar(BrewSugar source, int quality) {
        if (kind != null && kind != source.kind()) return false;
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

    /** Filters it: the drink is settled (its quality capped by the filterer's Brewing skill). */
    public void filter(@Nullable Player player) {
        if (!canFilter() || kind == null || yeast == null) return;
        int quality = (qualityCount > 0 ? Math.round((float) qualitySum / qualityCount) : 0) + bonus;
        if (player != null) quality = Math.min(quality, Skills.qualityCap(player, Skill.BREWING));
        quality = QualityTier.clampLevel(quality);
        Optional<FruitIntensity> intensity = fruit != null ? Optional.ofNullable(FruitIntensity.ofDays(fruitDays())) : Optional.empty();
        drink = Drink.fresh(kind, abv(), sugarLeft(), Optional.ofNullable(fruit), intensity, quality, yeast, color(), Optional.ofNullable(beer));
        stage = Stage.FILTERED;
        changed();
    }

    /** Draws this much (a bottle's, a bucket's) of the finished drink, or null if there isn't that much. */
    public @Nullable Drink draw(int amount) {
        if (stage != Stage.FILTERED || drink == null || volume < amount) return null;
        Drink drawn = drink;
        volume -= amount;
        if (volume < BOTTLE) empty();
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

    // ---- The hydrometer's reading ----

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
        if (stage == Stage.MALTING) {
            lines.add(Component.translatable(key + "malting", maltGrain, String.format("%.1f", maltDays()), MALT_DAYS).withStyle(ChatFormatting.GRAY));
            if (maltReady()) lines.add(Component.translatable(key + "malt_ready").withStyle(ChatFormatting.GREEN));
            return lines;
        }
        if (stage == Stage.FILTERED && drink != null) {
            lines.add(drink.name().copy().withStyle(ChatFormatting.UNDERLINE));
            lines.addAll(drink.describe(level != null ? Ageing.today(level) : 0L));
            lines.add(QualityTier.describe(drink.quality()));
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
