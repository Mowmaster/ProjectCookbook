package com.mowmaster.projectcookbook.Dairy;

import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Quality.QualityHelper;
import com.mowmaster.projectcookbook.Quality.QualityTier;
import com.mowmaster.projectcookbook.Registry.PCBlockEntities;
import com.mowmaster.projectcookbook.Registry.PCDairy;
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
 * A butter churn's contents: up to MAX_UNITS of cream (sweet: cream bottles; or cultured: sour cream or crème fraîche).
 * Churning (CHURNS clicks) splits it into butter (a pat per two units, at least one), which pops out, and buttermilk
 * (a bottle per unit), left in the churn for glass bottles to take.
 */
public class ButterChurnBlockEntity extends BlockEntity {
    public static final int MAX_UNITS = 4;
    public static final int CHURNS = 16;

    private int units;
    private boolean cultured;
    private int qualitySum;
    private int churned;
    private int buttermilk;
    private int buttermilkQuality;

    public ButterChurnBlockEntity(BlockPos pos, BlockState state) {
        super(PCBlockEntities.BUTTER_CHURN.get(), pos, state);
    }

    /** Sweet cream: a cream bottle. Cultured: a bowl of sour cream or crème fraîche. */
    public static boolean isCream(ItemStack stack) {
        return stack.is(PCDairy.CREAM.get()) || isCulturedCream(stack);
    }

    public static boolean isCulturedCream(ItemStack stack) {
        return stack.is(PCDairy.SOUR_CREAM.get()) || stack.is(PCDairy.CREME_FRAICHE.get());
    }

    /** Room, nothing left from the last churning, and the same kind of cream as what's in. */
    public boolean canAdd(ItemStack stack) {
        if (!isCream(stack) || buttermilk > 0 || units >= MAX_UNITS) return false;
        return units == 0 || cultured == isCulturedCream(stack);
    }

    public void add(ItemStack stack) {
        if (units == 0) cultured = isCulturedCream(stack);
        units++;
        qualitySum += QualityHelper.getLevel(stack);
        changed();
    }

    public int units() {
        return units;
    }

    public int buttermilk() {
        return buttermilk;
    }

    public int quality() {
        return units > 0 ? QualityTier.clampLevel(Math.round((float) qualitySum / units)) : 0;
    }

    /** A turn of the dasher. Returns the butter when it comes (empty until then). */
    public ItemStack churn() {
        if (units <= 0) return ItemStack.EMPTY;
        churned++;
        if (churned < CHURNS) {
            changed();
            return ItemStack.EMPTY;
        }
        int quality = quality();
        ItemStack butter = QualityHelper.withLevel(new ItemStack(cultured ? PCDairy.CULTURED_BUTTER.get() : PCDairy.BUTTER.get(), Math.max(1, units / 2)), quality);
        buttermilk = units;
        buttermilkQuality = quality;
        units = 0;
        qualitySum = 0;
        churned = 0;
        changed();
        return butter;
    }

    /** A bottle of the buttermilk left after churning. */
    public ItemStack takeButtermilk() {
        if (buttermilk <= 0) return ItemStack.EMPTY;
        buttermilk--;
        changed();
        return QualityHelper.withLevel(new ItemStack(PCDairy.BUTTERMILK.get()), buttermilkQuality);
    }

    public float progress() {
        return units > 0 ? (float) churned / CHURNS : 0.0F;
    }

    // ---- The dairy thermometer's reading ----

    public List<Component> readings() {
        String key = "churn." + PCReferences.MODID + ".";
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable("block." + PCReferences.MODID + ".butter_churn").withStyle(ChatFormatting.BOLD));
        if (units > 0) {
            lines.add(Component.translatable(key + (cultured ? "cultured" : "sweet"), units, MAX_UNITS).withStyle(ChatFormatting.GOLD));
            lines.add(Component.translatable(key + "progress", Math.round(progress() * 100)).withStyle(ChatFormatting.YELLOW));
            lines.add(QualityTier.describe(quality()));
        } else if (buttermilk > 0) {
            lines.add(Component.translatable(key + "buttermilk", buttermilk).withStyle(ChatFormatting.GOLD));
        } else {
            lines.add(Component.translatable(key + "empty").withStyle(ChatFormatting.GRAY));
        }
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
        units = input.getIntOr("units", 0);
        cultured = input.getBooleanOr("cultured", false);
        qualitySum = input.getIntOr("quality", 0);
        churned = input.getIntOr("churned", 0);
        buttermilk = input.getIntOr("buttermilk", 0);
        buttermilkQuality = input.getIntOr("buttermilk_quality", 0);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("units", units);
        output.putBoolean("cultured", cultured);
        output.putInt("quality", qualitySum);
        output.putInt("churned", churned);
        output.putInt("buttermilk", buttermilk);
        output.putInt("buttermilk_quality", buttermilkQuality);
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
