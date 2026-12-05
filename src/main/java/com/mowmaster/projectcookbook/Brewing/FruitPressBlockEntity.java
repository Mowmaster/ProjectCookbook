package com.mowmaster.projectcookbook.Brewing;

import com.mowmaster.projectcookbook.Registry.PCBlockEntities;
import com.mowmaster.projectcookbook.Registry.PCDataMaps;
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
import org.jspecify.annotations.Nullable;

/** The crushed fruit in a fruit press (up to 16 of one kind), waiting to be pressed. */
public class FruitPressBlockEntity extends BlockEntity {
    public static final int MAX = 16;

    private ItemStack crushed = ItemStack.EMPTY;

    public FruitPressBlockEntity(BlockPos pos, BlockState state) {
        super(PCBlockEntities.FRUIT_PRESS.get(), pos, state);
    }

    public ItemStack crushed() {
        return crushed;
    }

    /** What pressing this gives (projectcookbook:pressing: the brew, juice volume and sugar), or null. */
    public static @Nullable BrewSugar juice(ItemStack stack) {
        return stack.isEmpty() ? null : stack.typeHolder().getData(PCDataMaps.PRESSING);
    }

    public boolean canAdd(ItemStack stack) {
        if (juice(stack) == null) return false;
        return crushed.isEmpty() || (ItemStack.isSameItemSameComponents(crushed, stack) && crushed.getCount() < MAX);
    }

    public int add(ItemStack stack) {
        if (!canAdd(stack)) return 0;
        int count = Math.min(MAX - crushed.getCount(), stack.getCount());
        if (crushed.isEmpty()) crushed = stack.copyWithCount(count);
        else crushed.grow(count);
        changed();
        return count;
    }

    /** Takes one crushed fruit off to press, or empty. */
    public ItemStack takeOne() {
        if (crushed.isEmpty()) return ItemStack.EMPTY;
        ItemStack one = crushed.split(1);
        changed();
        return one;
    }

    public ItemStack takeAll() {
        ItemStack all = crushed;
        crushed = ItemStack.EMPTY;
        changed();
        return all;
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (level != null && !crushed.isEmpty()) Block.popResource(level, pos, takeAll());
    }

    private void changed() {
        setChanged();
        if (level != null && !level.isClientSide()) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        crushed = input.read("crushed", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.store("crushed", ItemStack.OPTIONAL_CODEC, crushed);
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
