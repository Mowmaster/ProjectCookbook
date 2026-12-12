package com.mowmaster.projectcookbook.Brewing;

import com.mowmaster.projectcookbook.Cooking.CooktopHolder;
import com.mowmaster.projectcookbook.Cooking.Heat;
import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Quality.QualityTier;
import com.mowmaster.projectcookbook.Registry.PCBlockEntities;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * An alcohol still's pot and run. It holds a wash (up to 3 buckets of one finished brew, or a once-distilled spirit for
 * a second run), or pomace and water for grappa. Heated from below (a lit stove, a campfire, fire, magma or lava), it
 * boils the wash off (a bucket every 2 minutes at medium heat) and the spirit drips from its spout into the fermenting
 * jar under it (AlcoholStillBlock.spout): the wash's alcohol, at 40% (Spirits). No jar there (or a full one, or one
 * holding something else) and it waits. A run kept gentle (low heat or less) is a star better; one that ever ran at
 * high heat is scorched, a star worse.
 */
public class AlcoholStillBlockEntity extends BlockEntity {
    public static final int CAPACITY = 3000;
    /** mB of wash boiled off per tick at medium heat (a bucket in 2400 ticks). */
    private static final float BOIL_PER_TICK = 1000.0F / 2400.0F;
    /** Spirit is passed to the jar this many mB at a time. */
    private static final int DRIP = 50;

    private @Nullable Drink wash;
    private int washVolume;
    private int pomace;
    private int pomaceQualitySum;
    private int water;
    /** Water there was at the start of a grappa run (its alcohol comes off with the water). */
    private int runWater;
    /** Spirit distilled but not yet dripped into the jar. */
    private float collected;
    private float boiled;
    private boolean scorched;
    private boolean gentle = true;
    private Heat lastHeat = Heat.COLD;

    public AlcoholStillBlockEntity(BlockPos pos, BlockState state) {
        super(PCBlockEntities.ALCOHOL_STILL.get(), pos, state);
    }

    public boolean isEmpty() {
        return wash == null && pomace == 0 && water == 0;
    }

    public boolean isRunning() {
        return lastHeat.cookSpeed() >= Heat.LOW.cookSpeed() && !isEmpty();
    }

    // ---- Filling ----

    public int room() {
        return CAPACITY - washVolume - water;
    }

    public boolean canAddWash(Drink drink, int amount) {
        if (pomace > 0 || water > 0 || room() < amount || !Spirits.canDistil(drink)) return false;
        return wash == null || wash.similar(drink);
    }

    public void addWash(Drink drink, int amount, long day) {
        Drink poured = drink.unbottled(day);
        wash = wash == null ? poured : wash.blend(washVolume, poured, amount, day);
        washVolume += amount;
        changed();
    }

    public boolean canAddWater() {
        return wash == null && room() >= 1000;
    }

    public void addWater() {
        water += 1000;
        runWater = water;
        changed();
    }

    public boolean canAddPomace() {
        return wash == null && pomace < Spirits.MAX_POMACE;
    }

    public void addPomace(int quality) {
        pomace++;
        pomaceQualitySum += quality;
        changed();
    }

    /** Empties it (what's in it is lost). */
    public void empty() {
        wash = null;
        washVolume = 0;
        pomace = 0;
        pomaceQualitySum = 0;
        water = 0;
        runWater = 0;
        collected = 0;
        boiled = 0;
        scorched = false;
        gentle = true;
        changed();
    }

    // ---- Heat and the jar under the spout ----

    /** The heat under it: a stove's burner, or a campfire, fire, magma or lava. */
    public static Heat heatBelow(Level level, BlockPos pos) {
        BlockPos below = pos.below();
        if (level.getBlockEntity(below) instanceof CooktopHolder stove) return stove.burnerHeat();
        BlockState state = level.getBlockState(below);
        if (state.getBlock() instanceof CampfireBlock) return CampfireBlock.isLitCampfire(state) ? Heat.MEDIUM : Heat.COLD;
        if (state.is(BlockTags.FIRE)) return Heat.MEDIUM;
        if (state.is(Blocks.MAGMA_BLOCK)) return Heat.LOW;
        if (state.is(Blocks.LAVA)) return Heat.HIGH;
        return Heat.COLD;
    }

    public @Nullable FermentingJarBlockEntity jar() {
        if (level == null) return null;
        Direction spout = AlcoholStillBlock.spout(getBlockState());
        return level.getBlockEntity(worldPosition.relative(spout)) instanceof FermentingJarBlockEntity jar ? jar : null;
    }

    private int qualityChange() {
        return scorched ? -1 : gentle ? 1 : 0;
    }

    /** The spirit this run makes, as things stand. */
    public @Nullable Drink spirit() {
        if (wash != null) return Spirits.distil(wash, level != null ? Ageing.today(level) : 0L, qualityChange());
        if (pomace > 0) return Spirits.grappa(Math.round((float) pomaceQualitySum / pomace), qualityChange());
        return null;
    }

    // ---- Distilling ----

    public static void tick(Level level, BlockPos pos, BlockState state, AlcoholStillBlockEntity still) {
        Heat heat = heatBelow(level, pos);
        if (heat != still.lastHeat) {
            still.lastHeat = heat;
            still.changed();
        }
        if (still.isEmpty() || heat.cookSpeed() < Heat.LOW.cookSpeed()) return;
        FermentingJarBlockEntity jar = still.jar();
        Drink spirit = still.spirit();
        if (jar == null || spirit == null) return;
        // Drip what's collected into the jar; if it can't take it, wait
        if (still.collected >= DRIP) {
            if (!jar.canCollectSpirit(spirit, DRIP)) return;
            jar.pourIn(spirit, DRIP, Ageing.today(level));
            still.collected -= DRIP;
        }
        if (heat == Heat.HIGH) still.scorched = true;
        if (heat.cookSpeed() > Heat.LOW.cookSpeed()) still.gentle = false;
        float boil = BOIL_PER_TICK * heat.cookSpeed();
        if (still.wash != null) {
            float boiled = Math.min(boil, still.washVolume - still.boiled);
            still.boiled += boiled;
            still.collected += boiled * still.wash.abv() / Spirits.targetAbv(still.wash);
            int whole = (int) still.boiled;
            if (whole > 0) {
                still.washVolume -= whole;
                still.boiled -= whole;
            }
            if (still.washVolume <= 0) still.finish(jar, spirit);
        } else if (still.pomace > 0 && still.water > 0) {
            float boiled = Math.min(boil, still.water - still.boiled);
            still.boiled += boiled;
            still.collected += boiled / Math.max(1, still.runWater) * still.pomace * Spirits.POMACE_ALCOHOL / (Spirits.FIRST_RUN / 100.0F);
            int whole = (int) still.boiled;
            if (whole > 0) {
                still.water -= whole;
                still.boiled -= whole;
            }
            if (still.water <= 0) still.finish(jar, spirit);
        }
        // Tell clients (the hydrometer's reading) twice a second while it runs
        if (level.getGameTime() % 10 == 0) still.changed();
        else still.setChanged();
    }

    /** The run's done: the last of the spirit goes into the jar (what it can take), and the still is empty again. */
    private void finish(FermentingJarBlockEntity jar, Drink spirit) {
        int last = Math.round(collected);
        if (last > 0 && jar.canCollectSpirit(spirit, last)) jar.pourIn(spirit, last, level != null ? Ageing.today(level) : 0L);
        empty();
    }

    // ---- The hydrometer's reading ----

    /** The hydrometer's top HUD lines (Hud: compact): the wash and how much (out of the most it holds), or the pomace and water. */
    public List<Component> compactReadings() {
        String key = "still." + PCReferences.MODID + ".";
        List<Component> lines = new ArrayList<>();
        if (isEmpty()) {
            lines.add(Component.translatable(key + "empty").withStyle(ChatFormatting.GRAY));
        } else if (wash != null) {
            lines.add(Component.translatable("hydrometer." + PCReferences.MODID + ".compact_contents", wash.name(), washVolume, CAPACITY).withStyle(ChatFormatting.GOLD));
        } else {
            lines.add(Component.translatable(key + "pomace", pomace, water).withStyle(ChatFormatting.GOLD));
        }
        return lines;
    }

    public List<Component> readings() {
        String key = "still." + PCReferences.MODID + ".";
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable("block." + PCReferences.MODID + ".alcohol_still").withStyle(ChatFormatting.BOLD));
        lines.add(Component.translatable(key + "heat", lastHeat.displayName()).withStyle(ChatFormatting.GRAY));
        if (isEmpty()) {
            lines.add(Component.translatable(key + "empty").withStyle(ChatFormatting.GRAY));
            return lines;
        }
        if (wash != null) {
            lines.add(Component.translatable(key + "wash", wash.name(), washVolume, CAPACITY, String.format("%.1f", wash.abv())).withStyle(ChatFormatting.GOLD));
        } else {
            lines.add(Component.translatable(key + "pomace", pomace, water).withStyle(ChatFormatting.GOLD));
            if (water <= 0) lines.add(Component.translatable(key + "needs_water").withStyle(ChatFormatting.YELLOW));
        }
        Drink spirit = spirit();
        if (spirit != null) {
            lines.add(Component.translatable(key + "makes", spirit.name(), String.format("%.0f", spirit.abv())).withStyle(ChatFormatting.AQUA));
            lines.add(QualityTier.describe(spirit.quality()));
        }
        if (scorched) lines.add(Component.translatable(key + "scorched").withStyle(ChatFormatting.RED));
        else if (gentle) lines.add(Component.translatable(key + "gentle").withStyle(ChatFormatting.GREEN));
        if (jar() == null) lines.add(Component.translatable(key + "needs_jar").withStyle(ChatFormatting.YELLOW));
        else if (lastHeat.cookSpeed() < Heat.LOW.cookSpeed()) lines.add(Component.translatable(key + "needs_heat").withStyle(ChatFormatting.YELLOW));
        return lines;
    }

    private void changed() {
        setChanged();
        if (level != null && !level.isClientSide()) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    // ---- Saving ----

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        wash = input.read("wash", Drink.CODEC).orElse(null);
        washVolume = input.getIntOr("wash_volume", 0);
        pomace = input.getIntOr("pomace", 0);
        pomaceQualitySum = input.getIntOr("pomace_quality", 0);
        water = input.getIntOr("water", 0);
        runWater = input.getIntOr("run_water", 0);
        collected = input.getFloatOr("collected", 0.0F);
        boiled = input.getFloatOr("boiled", 0.0F);
        scorched = input.getBooleanOr("scorched", false);
        gentle = input.getBooleanOr("gentle", true);
        lastHeat = Heat.values()[net.minecraft.util.Mth.clamp(input.getIntOr("heat", 0), 0, Heat.values().length - 1)];
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.storeNullable("wash", Drink.CODEC, wash);
        output.putInt("wash_volume", washVolume);
        output.putInt("pomace", pomace);
        output.putInt("pomace_quality", pomaceQualitySum);
        output.putInt("water", water);
        output.putInt("run_water", runWater);
        output.putFloat("collected", collected);
        output.putFloat("boiled", boiled);
        output.putBoolean("scorched", scorched);
        output.putBoolean("gentle", gentle);
        output.putInt("heat", lastHeat.ordinal());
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
