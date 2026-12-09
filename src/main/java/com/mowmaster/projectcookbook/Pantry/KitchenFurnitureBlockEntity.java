package com.mowmaster.projectcookbook.Pantry;

import com.mowmaster.projectcookbook.Registry.PCBlockEntities;
import com.mowmaster.projectcookbook.Registry.PCPantry;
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

import java.util.ArrayList;
import java.util.List;

/**
 * What's kept in a cabinet or counter: a few spaces (a cabinet 4, on two shelves; a counter 2), each holding one thing
 * (a pan, a pot, a storage canister...), or two measuring tools or spice jars. Storage bags are too big.
 */
public class KitchenFurnitureBlockEntity extends BlockEntity {
    private final List<List<ItemStack>> spaces = new ArrayList<>();

    public KitchenFurnitureBlockEntity(BlockPos pos, BlockState state) {
        super(PCBlockEntities.KITCHEN_FURNITURE.get(), pos, state);
        int count = state.getBlock() instanceof KitchenFurnitureBlock furniture ? furniture.style().spaces() : 2;
        for (int i = 0; i < count; i++) spaces.add(new ArrayList<>());
    }

    public List<List<ItemStack>> spaces() {
        return spaces;
    }

    /** Small things two fit in a space: measuring tools and spice jars. */
    public static boolean pairs(ItemStack stack) {
        return stack.getItem() instanceof MeasuringToolItem || stack.getItem() instanceof SpiceJarItem;
    }

    /** Whether it can go in at all: anything but a storage bag. */
    public static boolean fits(ItemStack stack) {
        return !stack.isEmpty() && !stack.is(PCPantry.STORAGE_BAG_SM_ITEM.get()) && !stack.is(PCPantry.STORAGE_BAG_LG_ITEM.get());
    }

    /** Puts one in: beside another small thing if it's small, otherwise in an empty space. False if there's no room. */
    public boolean insert(ItemStack stack) {
        if (!fits(stack)) return false;
        ItemStack one = stack.copyWithCount(1);
        if (pairs(one)) {
            for (List<ItemStack> space : spaces) {
                if (space.size() == 1 && pairs(space.getFirst())) {
                    space.add(one);
                    changed();
                    return true;
                }
            }
        }
        for (List<ItemStack> space : spaces) {
            if (space.isEmpty()) {
                space.add(one);
                changed();
                return true;
            }
        }
        return false;
    }

    /** Takes out the last thing put in (from the furthest-filled space). */
    public ItemStack takeLast() {
        for (int i = spaces.size() - 1; i >= 0; i--) {
            List<ItemStack> space = spaces.get(i);
            if (!space.isEmpty()) {
                ItemStack taken = space.removeLast();
                changed();
                return taken;
            }
        }
        return ItemStack.EMPTY;
    }

    public boolean isEmpty() {
        for (List<ItemStack> space : spaces) if (!space.isEmpty()) return false;
        return true;
    }

    /** Broken: everything inside drops. */
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (level == null || level.isClientSide()) return;
        for (List<ItemStack> space : spaces) for (ItemStack stack : space) Block.popResource(level, pos, stack);
        for (List<ItemStack> space : spaces) space.clear();
    }

    private void changed() {
        setChanged();
        if (level != null && !level.isClientSide()) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        for (List<ItemStack> space : spaces) space.clear();
        List<List<ItemStack>> saved = input.read("spaces", ItemStack.OPTIONAL_CODEC.listOf().listOf()).orElse(List.of());
        for (int i = 0; i < saved.size() && i < spaces.size(); i++) {
            for (ItemStack stack : saved.get(i)) if (!stack.isEmpty()) spaces.get(i).add(stack);
        }
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        List<List<ItemStack>> copy = new ArrayList<>();
        for (List<ItemStack> space : spaces) copy.add(List.copyOf(space));
        output.store("spaces", ItemStack.OPTIONAL_CODEC.listOf().listOf(), copy);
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
