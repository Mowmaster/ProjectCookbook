package com.mowmaster.projectcookbook.Plating;

import com.mowmaster.projectcookbook.Registry.PCBlockEntities;
import com.mowmaster.projectcookbook.Registry.PCDataComponents;
import com.mowmaster.projectcookbook.Registry.PCDataMaps;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/** Holds a whole dish and how many portions are left. */
public class ServingDishBlockEntity extends BlockEntity {
    private @Nullable ItemStackTemplate dish;
    private int portionsLeft;

    public ServingDishBlockEntity(BlockPos pos, BlockState state) {
        super(PCBlockEntities.SERVING_DISH.get(), pos, state);
    }

    public @Nullable ItemStackTemplate dish() {
        return dish;
    }

    public int portionsLeft() {
        return portionsLeft;
    }

    public int totalPortions() {
        if (dish == null) return 0;
        DishData data = dish.typeHolder().getData(PCDataMaps.DISHES);
        return data != null ? data.portions() : 1;
    }

    public boolean isUntouched() {
        return dish != null && portionsLeft >= totalPortions();
    }

    public void setDish(ItemStack stack) {
        dish = ItemStackTemplate.fromNonEmptyStack(stack, 1);
        portionsLeft = totalPortions();
        changed();
    }

    /** Takes one portion; returns the dish item it's a portion of. */
    public ItemStack takePortion() {
        if (dish == null || portionsLeft <= 0) return ItemStack.EMPTY;
        ItemStack portion = dish.create();
        portionsLeft--;
        if (portionsLeft <= 0) dish = null;
        changed();
        return portion;
    }

    public ItemStack removeDish() {
        ItemStack stack = dish != null ? dish.create() : ItemStack.EMPTY;
        dish = null;
        portionsLeft = 0;
        changed();
        return stack;
    }

    private void changed() {
        setChanged();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    public @Nullable ServingDishContents toContents() {
        return dish != null && portionsLeft > 0 ? new ServingDishContents(dish, portionsLeft) : null;
    }

    // Serving dish item <-> placed serving dish: the dish and portions left go with it
    @Override
    protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        ServingDishContents contents = components.get(PCDataComponents.SERVING_DISH_CONTENTS.get());
        dish = contents != null ? contents.dish() : null;
        portionsLeft = contents != null ? contents.portionsLeft() : 0;
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        ServingDishContents contents = toContents();
        if (contents != null) components.set(PCDataComponents.SERVING_DISH_CONTENTS.get(), contents);
    }

    @Override
    public void removeComponentsFromTag(ValueOutput output) {
        super.removeComponentsFromTag(output);
        output.discard("dish");
        output.discard("portions_left");
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        dish = input.read("dish", ItemStackTemplate.CODEC).orElse(null);
        portionsLeft = input.getIntOr("portions_left", 0);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.storeNullable("dish", ItemStackTemplate.CODEC, dish);
        output.putInt("portions_left", portionsLeft);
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
