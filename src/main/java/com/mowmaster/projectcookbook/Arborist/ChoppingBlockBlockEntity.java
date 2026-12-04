package com.mowmaster.projectcookbook.Arborist;

import com.mowmaster.projectcookbook.Registry.PCBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** The logs stacked on a chopping block (one kind, up to a stack). */
public class ChoppingBlockBlockEntity extends BlockEntity {
    private ItemStack logs = ItemStack.EMPTY;
    /** Hits on the log on top so far (it splits after enough, by the axe's tier). */
    private int hits;

    public ChoppingBlockBlockEntity(BlockPos pos, BlockState state) {
        super(PCBlockEntities.CHOPPING_BLOCK.get(), pos, state);
    }

    public ItemStack logs() {
        return logs;
    }

    public boolean canAdd(ItemStack stack) {
        return logs.isEmpty() || (ItemStack.isSameItemSameComponents(logs, stack) && logs.getCount() < logs.getMaxStackSize());
    }

    /** Adds as many of these logs as fit; returns how many. */
    public int add(ItemStack stack) {
        if (!canAdd(stack)) return 0;
        int room = logs.isEmpty() ? stack.getMaxStackSize() : logs.getMaxStackSize() - logs.getCount();
        int count = Math.min(room, stack.getCount());
        if (logs.isEmpty()) logs = stack.copyWithCount(count);
        else logs.grow(count);
        changed();
        return count;
    }

    /** One hit on the top log; true once it's had the hits it takes to split. */
    public boolean hit(int needed) {
        if (logs.isEmpty()) return false;
        hits++;
        setChanged();
        if (hits < needed) return false;
        hits = 0;
        return true;
    }

    /** Takes one log off to split, or empty. */
    public ItemStack takeOne() {
        if (logs.isEmpty()) return ItemStack.EMPTY;
        ItemStack one = logs.split(1);
        changed();
        return one;
    }

    public ItemStack takeAll() {
        hits = 0;
        ItemStack all = logs;
        logs = ItemStack.EMPTY;
        changed();
        return all;
    }

    /** Broken: the logs on it drop. */
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (level != null && !logs.isEmpty()) Block.popResource(level, pos, takeAll());
    }

    private void changed() {
        setChanged();
        if (level != null && !level.isClientSide()) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        logs = input.read("logs", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
        hits = input.getIntOr("hits", 0);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.store("logs", ItemStack.OPTIONAL_CODEC, logs);
        output.putInt("hits", hits);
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
