package com.mowmaster.projectcookbook.Pantry;

import com.mowmaster.mowlib.tint.ITintHolder;
import com.mowmaster.projectcookbook.Registry.PCBlockEntities;
import com.mowmaster.projectcookbook.Registry.PCDataComponents;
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
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * A storage canister or bag's contents (PantryContainer): one ingredient up to its block's capacity, a label (canisters),
 * and the colour of its shell (MowLib tint region 1: a canister takes a block's colour, a bag is dyed). Region 0 is
 * the contents' colour. Broken, it keeps all of it (as components on the item).
 */
public class PantryStorageBlockEntity extends BlockEntity implements PantryContainer, ITintHolder {
    public static final int WHITE = 0xFFFFFF;

    private PantryContents contents = PantryContents.EMPTY;
    private @Nullable PantryLabel label;
    private int shell = WHITE;

    public PantryStorageBlockEntity(BlockPos pos, BlockState state) {
        super(PCBlockEntities.PANTRY_STORAGE.get(), pos, state);
    }

    private PantryStorageBlock block() {
        return (PantryStorageBlock) getBlockState().getBlock();
    }

    // ---- PantryContainer ----

    @Override
    public PantryContents contents() {
        return contents;
    }

    @Override
    public void setContents(PantryContents contents) {
        this.contents = contents;
        if (level != null && !level.isClientSide()) PantryStorageBlock.updateFill(level, worldPosition, getBlockState(), contents.units(), capacity());
        changed();
    }

    @Override
    public int capacity() {
        return block().capacity();
    }

    @Override
    public boolean takesBulk() {
        return true;
    }

    @Override
    public @Nullable PantryLabel label() {
        return label;
    }

    @Override
    public void setLabel(@Nullable PantryLabel label) {
        this.label = label;
        changed();
    }

    @Override
    public Component containerName() {
        return getBlockState().getBlock().getName();
    }

    // ---- Tint: 0 the contents, 1 the shell ----

    public int shell() {
        return shell;
    }

    public void setShell(int color) {
        shell = color & 0xFFFFFF;
        changed();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
    }

    @Override
    public int getColor(int region) {
        return region == 1 ? shell : contents.color();
    }

    @Override
    public void setColor(int region, int color) {
        if (region == 1) setShell(color);
    }

    @Override
    public int getTint(int tintIndex) {
        return tintIndex == 1 ? shell : contents.color();
    }

    private void changed() {
        setChanged();
        if (level != null && !level.isClientSide()) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    // ---- The item: contents, label and shell colour in and out ----

    @Override
    protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        contents = components.getOrDefault(PCDataComponents.PANTRY_CONTENTS.get(), PantryContents.EMPTY);
        label = components.get(PCDataComponents.PANTRY_LABEL.get());
        DyedItemColor dyed = components.get(DataComponents.DYED_COLOR);
        shell = dyed != null ? dyed.rgb() : WHITE;
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if (!contents.isEmpty()) components.set(PCDataComponents.PANTRY_CONTENTS.get(), contents);
        if (label != null) components.set(PCDataComponents.PANTRY_LABEL.get(), label);
        if (shell != WHITE) components.set(DataComponents.DYED_COLOR, new DyedItemColor(shell));
        // The item model: fill level (first float), the contents' colour (first colour) and the shell's (second)
        components.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(List.of((float) PantryStorageBlock.fillLevel(contents.units(), capacity())),
                List.of(), List.of(), List.of(0xFF000000 | contents.color(), 0xFF000000 | shell)));
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        int oldShell = shell;
        int oldColor = contents.color();
        contents = input.read("contents", PantryContents.CODEC).orElse(PantryContents.EMPTY);
        label = input.read("label", PantryLabel.CODEC).orElse(null);
        shell = input.getIntOr("shell", WHITE);
        // The client redraws it in its new colours
        if (level != null && level.isClientSide() && (oldShell != shell || oldColor != contents.color())) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
        }
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.store("contents", PantryContents.CODEC, contents);
        output.storeNullable("label", PantryLabel.CODEC, label);
        output.putInt("shell", shell);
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
