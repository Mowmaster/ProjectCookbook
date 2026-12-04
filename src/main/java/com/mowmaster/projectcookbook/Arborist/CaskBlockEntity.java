package com.mowmaster.projectcookbook.Arborist;

import com.mowmaster.mowlib.tint.ITintHolder;
import com.mowmaster.projectcookbook.Registry.PCBlockEntities;
import com.mowmaster.projectcookbook.Registry.PCDataComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** A cask's wood: its colour, and what the item keeps when it's broken. */
public class CaskBlockEntity extends BlockEntity implements ITintHolder {
    private Identifier wood = WoodTypes.MIXED;

    public CaskBlockEntity(BlockPos pos, BlockState state) {
        super(PCBlockEntities.CASK.get(), pos, state);
    }

    public Identifier wood() {
        return wood;
    }

    // ---- Tint: the wood's colour, whatever region ----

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
        // The client redraws it in its wood's colour
        if (level != null && level.isClientSide()) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.store("wood", Identifier.CODEC, wood);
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
