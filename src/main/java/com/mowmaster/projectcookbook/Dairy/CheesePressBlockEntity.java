package com.mowmaster.projectcookbook.Dairy;

import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Quality.QualityHelper;
import com.mowmaster.projectcookbook.Quality.QualityTier;
import com.mowmaster.projectcookbook.Registry.PCBlockEntities;
import com.mowmaster.projectcookbook.Registry.PCDairy;
import com.mowmaster.projectcookbook.Registry.PCDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.ArrayList;
import java.util.List;

/**
 * A cheese press's contents: up to MAX_CURDS curds of one milk, and salt (a pinch salts the next wheel; a second makes it
 * a Romano, a hard, salty cheese whose wedges are Romano: CheeseWheelItem.isRomano). Pressing (PRESSES clicks) with at
 * least PER_WHEEL curds in makes a cheese wheel from them, dated today.
 */
public class CheesePressBlockEntity extends BlockEntity {
    public static final int MAX_CURDS = 8;
    public static final int PER_WHEEL = 4;
    public static final int PRESSES = 12;

    private int curds;
    private MilkKind kind = MilkKind.COW;
    /** Quality levels a Romano of sheep's milk gains (one star). */
    public static final int ROMANO_SHEEP_BONUS = 1;
    private int qualitySum;
    private boolean salted;
    /** A second pinch of salt: the next wheel is a Romano. */
    private boolean doubleSalted;
    private int pressed;

    public CheesePressBlockEntity(BlockPos pos, BlockState state) {
        super(PCBlockEntities.CHEESE_PRESS.get(), pos, state);
    }

    public boolean canAddCurds(ItemStack stack) {
        return stack.is(PCDairy.CURDS.get()) && curds < MAX_CURDS && (curds == 0 || MilkKind.of(stack) == kind);
    }

    /** Adds as many of the stack's curds as fit; returns how many. */
    public int addCurds(ItemStack stack) {
        int added = Math.min(stack.getCount(), MAX_CURDS - curds);
        if (added <= 0) return 0;
        if (curds == 0) kind = MilkKind.of(stack);
        curds += added;
        qualitySum += QualityHelper.getLevel(stack) * added;
        changed();
        return added;
    }

    public boolean canSalt() {
        return !doubleSalted && curds > 0;
    }

    /** A pinch of salt: salted, then (a second) a Romano. */
    public void salt() {
        if (salted) doubleSalted = true;
        salted = true;
        changed();
    }

    public boolean doubleSalted() {
        return doubleSalted;
    }

    public int curds() {
        return curds;
    }

    public int quality() {
        return curds > 0 ? QualityTier.clampLevel(Math.round((float) qualitySum / curds)) : 0;
    }

    /** A turn of the screw. Returns the wheel when it's pressed (empty until then); cap is the presser's Ranching cap. */
    public ItemStack press(long today, int cap) {
        if (curds < PER_WHEEL) return ItemStack.EMPTY;
        pressed++;
        if (pressed < PRESSES) {
            changed();
            return ItemStack.EMPTY;
        }
        int quality = quality();
        // Romano prefers sheep's milk: pressed from it, a star better (other milks make it too)
        int made = doubleSalted && kind == MilkKind.SHEEP ? QualityTier.clampLevel(quality + ROMANO_SHEEP_BONUS) : quality;
        ItemStack wheel = CheeseWheelItem.of(new Cheese(kind, today, salted, Math.min(made, cap)));
        if (doubleSalted) wheel.set(PCDataComponents.ROMANO.get(), net.minecraft.util.Unit.INSTANCE);
        doubleSalted = false;
        curds -= PER_WHEEL;
        qualitySum = quality * curds;
        salted = false;
        pressed = 0;
        changed();
        return wheel;
    }

    /** Takes all the curds back out (the salt is lost). */
    public ItemStack takeCurds() {
        if (curds <= 0) return ItemStack.EMPTY;
        ItemStack out = com.mowmaster.projectcookbook.Food.Prepared.mark(QualityHelper.withLevel(new ItemStack(PCDairy.CURDS.get(), curds), quality()));
        if (kind != MilkKind.COW) out.set(PCDataComponents.MILK_KIND.get(), kind);
        curds = 0;
        qualitySum = 0;
        salted = false;
        doubleSalted = false;
        pressed = 0;
        changed();
        return out;
    }

    public float progress() {
        return curds >= PER_WHEEL ? (float) pressed / PRESSES : 0.0F;
    }

    // ---- The dairy thermometer's reading ----

    public List<Component> readings() {
        String key = "press." + PCReferences.MODID + ".";
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable("block." + PCReferences.MODID + ".cheese_press").withStyle(ChatFormatting.BOLD));
        if (curds <= 0) {
            lines.add(Component.translatable(key + "empty").withStyle(ChatFormatting.GRAY));
            return lines;
        }
        lines.add(Component.translatable(key + "curds", kind.displayName(), curds, MAX_CURDS).withStyle(ChatFormatting.GOLD));
        lines.add(Component.translatable(key + (doubleSalted ? "romano" : salted ? "salted" : "unsalted")).withStyle(ChatFormatting.GRAY));
        if (doubleSalted && kind == MilkKind.SHEEP) lines.add(Component.translatable(key + "romano_sheep").withStyle(ChatFormatting.GREEN));
        if (curds < PER_WHEEL) lines.add(Component.translatable(key + "needs_curds", PER_WHEEL).withStyle(ChatFormatting.YELLOW));
        else lines.add(Component.translatable(key + "progress", Math.round(progress() * 100)).withStyle(ChatFormatting.YELLOW));
        lines.add(QualityTier.describe(quality()));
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
        curds = input.getIntOr("curds", 0);
        kind = input.read("kind", MilkKind.CODEC).orElse(MilkKind.COW);
        qualitySum = input.getIntOr("quality", 0);
        salted = input.getBooleanOr("salted", false);
        doubleSalted = input.getBooleanOr("double_salted", false);
        pressed = input.getIntOr("pressed", 0);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("curds", curds);
        output.store("kind", MilkKind.CODEC, kind);
        output.putInt("quality", qualitySum);
        output.putBoolean("salted", salted);
        output.putBoolean("double_salted", doubleSalted);
        output.putInt("pressed", pressed);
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
