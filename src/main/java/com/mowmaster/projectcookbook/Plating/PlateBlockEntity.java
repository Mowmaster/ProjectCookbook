package com.mowmaster.projectcookbook.Plating;

import com.mowmaster.projectcookbook.Registry.PCBlockEntities;
import com.mowmaster.projectcookbook.Registry.PCDataComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/** Holds what's on a placed plate. Synced to clients for the renderer; copied to and from the plate item as a component. */
public class PlateBlockEntity extends BlockEntity {
    private @Nullable PlateContents contents;

    public PlateBlockEntity(BlockPos pos, BlockState state) {
        super(PCBlockEntities.PLATE.get(), pos, state);
    }

    public @Nullable PlateContents contents() {
        return contents;
    }

    public void setContents(@Nullable PlateContents contents) {
        this.contents = contents;
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    public PlateTier tier() {
        return getBlockState().getBlock() instanceof PlateBlock plate ? plate.tier() : PlateTier.WOOD;
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        contents = input.read("contents", PlateContents.CODEC).orElse(null);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.storeNullable("contents", PlateContents.CODEC, contents);
    }

    // Plate item <-> placed plate
    @Override
    protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        contents = components.get(PCDataComponents.PLATE_CONTENTS.get());
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if (contents != null) components.set(PCDataComponents.PLATE_CONTENTS.get(), contents);
    }

    @Override
    public void removeComponentsFromTag(ValueOutput output) {
        super.removeComponentsFromTag(output);
        output.discard("contents");
    }

    // Client sync
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }
}
