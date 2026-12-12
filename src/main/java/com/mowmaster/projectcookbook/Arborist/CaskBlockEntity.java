package com.mowmaster.projectcookbook.Arborist;

import com.mowmaster.mowlib.tint.ITintHolder;
import com.mowmaster.projectcookbook.Brewing.Ageing;
import com.mowmaster.projectcookbook.Brewing.Drink;
import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Quality.QualityTier;
import com.mowmaster.projectcookbook.Registry.PCBlockEntities;
import com.mowmaster.projectcookbook.Registry.PCBrewing;
import com.mowmaster.projectcookbook.Registry.PCDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.fluid.FluidStacksResourceHandler;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * A cask: its wood (its colour, and the notes it gives what ages in it) and the drink ageing in it, up to 8 buckets of
 * one brew. The drink is kept as it went in (base) with the day clock it was filled at; what comes out (bottles,
 * buckets, pipes) is it with its cask days added (Ageing). Drinks that can't be told apart (Drink.similar) can be poured
 * in on top, any time: they're mixed, their alcohol, quality and ageing averaged (Drink.blend). Pipes see it as a tank of
 * the drink fluid (projectcookbook:drink, carrying the drink as it is now); they can only add more of exactly that.
 */
public class CaskBlockEntity extends BlockEntity implements ITintHolder {
    public static final int CAPACITY = CaskBlock.CAPACITY;
    private static final float TICKS_PER_DAY = 24000.0F;

    private Identifier wood = WoodTypes.MIXED;
    private @Nullable Drink base;
    private long filledAt;
    private boolean syncing;
    private final Tank tank = new Tank();

    public CaskBlockEntity(BlockPos pos, BlockState state) {
        super(PCBlockEntities.CASK.get(), pos, state);
    }

    public Identifier wood() {
        return wood;
    }

    public Tank tank() {
        return tank;
    }

    public int volume() {
        return (int) tank.getAmountAsLong(0);
    }

    public int room() {
        return CAPACITY - volume();
    }

    private long clock() {
        return level == null ? 0L : level.getOverworldClockTime();
    }

    /** Days the drink has been ageing in here. */
    public float caskDays() {
        return base == null ? 0.0F : Math.max(0.0F, (clock() - filledAt) / TICKS_PER_DAY);
    }

    /** The drink as it is now (its cask days added), or null if empty. */
    public @Nullable Drink drink() {
        return base == null ? null : base.casked(caskDays(), wood);
    }

    /** Whether this drink can go in: it's empty, or what's in it can't be told apart from it (Drink.similar). */
    public boolean canAdd(Drink drink, int amount) {
        if (room() < amount) return false;
        Drink now = drink();
        return now == null || now.similar(drink);
    }

    /** Pours a drink in (from a bottle or bucket): into an empty cask, or mixed with what's there (Drink.blend). */
    public void add(Drink drink, int amount) {
        if (!canAdd(drink, amount) || level == null) return;
        long day = Ageing.today(level);
        Drink now = drink();
        base = now == null ? drink.unbottled(day) : now.blend(volume(), drink, amount, day);
        filledAt = clock();
        syncTank(volume() + amount);
        changed();
    }

    /** Draws this much of the drink, as it is now, or null. */
    public @Nullable Drink draw(int amount) {
        Drink now = drink();
        if (now == null || volume() < amount) return null;
        syncTank(volume() - amount);
        if (volume() <= 0) base = null;
        changed();
        return now;
    }

    /** Sets the tank to this amount of the drink as it is now (or empties it). */
    private void syncTank(int amount) {
        syncing = true;
        Drink now = drink();
        if (amount <= 0 || now == null) tank.set(0, FluidResource.EMPTY, 0);
        else tank.set(0, FluidResource.of(PCBrewing.DRINK_FLUID.get()).with(PCDataComponents.DRINK.get(), now), amount);
        syncing = false;
    }

    /** Server tick: keeps what pipes see up to date with its ageing. */
    public static void tick(Level level, BlockPos pos, BlockState state, CaskBlockEntity cask) {
        if (level.isClientSide() || cask.base == null || level.getGameTime() % 100 != 0) return;
        cask.syncTank(cask.volume());
    }

    /** The drink as a tank: the drink fluid only, of one brew. */
    public class Tank extends FluidStacksResourceHandler {
        public Tank() {
            super(1, CAPACITY);
        }

        @Override
        public boolean isValid(int index, FluidResource resource) {
            if (!resource.is(PCBrewing.DRINK_FLUID_TYPE.get())) return false;
            Drink drink = resource.getComponents().get(PCDataComponents.DRINK.get());
            return drink != null && (base == null || resource.equals(getResource(0)));
        }

        @Override
        protected void onContentsChanged(int index, FluidStack previous) {
            if (syncing) return;
            // A pipe filled or drained it
            if (getAmountAsLong(0) <= 0) {
                base = null;
            } else if (base == null) {
                Drink drink = getResource(0).getComponents().get(PCDataComponents.DRINK.get());
                if (drink != null && level != null) {
                    base = drink.unbottled(Ageing.today(level));
                    filledAt = clock();
                }
            }
            changed();
        }
    }

    private void changed() {
        setChanged();
        if (level != null && !level.isClientSide()) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    // ---- The hydrometer's reading ----

    /** The hydrometer's top HUD lines (Hud: compact): the drink and how much (out of the most it holds), then how long it's aged. */
    public List<Component> compactReadings() {
        List<Component> lines = new ArrayList<>();
        Drink now = drink();
        if (now == null) {
            lines.add(Component.translatable("cask." + PCReferences.MODID + ".empty").withStyle(ChatFormatting.GRAY));
            return lines;
        }
        lines.add(Component.translatable("hydrometer." + PCReferences.MODID + ".compact_contents", now.name(), volume(), CAPACITY).withStyle(ChatFormatting.GOLD));
        Component age = now.compactAge(level != null ? Ageing.today(level) : 0L);
        if (age != null) lines.add(age);
        return lines;
    }

    public List<Component> readings() {
        String key = "cask." + PCReferences.MODID + ".";
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable("item." + PCReferences.MODID + ".cask.of", WoodTypes.name(wood)).withStyle(ChatFormatting.BOLD));
        Drink now = drink();
        if (now == null) {
            lines.add(Component.translatable(key + "empty").withStyle(ChatFormatting.GRAY));
            lines.addAll(WoodTypes.describe(wood, false, true));
            return lines;
        }
        lines.add(Component.translatable(key + "volume", volume(), CAPACITY).withStyle(ChatFormatting.GRAY));
        lines.add(now.name().copy().withStyle(ChatFormatting.UNDERLINE));
        long day = level != null ? Ageing.today(level) : 0L;
        lines.addAll(now.describe(day));
        lines.add(QualityTier.describe(Ageing.of(now, day).quality()));
        return lines;
    }

    // ---- Tint: the wood's colour ----

    @Override
    public int getColor(int region) {
        return WoodTypes.color(wood);
    }

    @Override
    public void setColor(int region, int color) {
    }

    @Override
    public int getTint(int tintIndex) {
        return WoodTypes.color(wood);
    }

    // ---- The item's wood, in and out ----

    @Override
    protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        wood = components.getOrDefault(PCDataComponents.WOOD.get(), WoodTypes.MIXED);
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        components.set(PCDataComponents.WOOD.get(), wood);
        components.set(DataComponents.DYED_COLOR, new DyedItemColor(WoodTypes.color(wood)));
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        wood = input.read("wood", Identifier.CODEC).orElse(WoodTypes.MIXED);
        base = input.read("drink", Drink.CODEC).orElse(null);
        filledAt = input.getLongOr("filled_at", 0L);
        syncing = true;
        tank.deserialize(input);
        syncing = false;
        // The client redraws it in its wood's colour
        if (level != null && level.isClientSide()) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.store("wood", Identifier.CODEC, wood);
        output.storeNullable("drink", Drink.CODEC, base);
        output.putLong("filled_at", filledAt);
        tank.serialize(output);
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
