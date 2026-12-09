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
 * What's kept in a cabinet or counter: a few spaces (a cabinet 4, two on each shelf; a counter 2), each holding a stack
 * of one thing (pans, pots, storage canisters...), or two stacks of small things side by side (measuring tools, spice
 * jars). Storage bags are too big. Which space is used is where it's clicked (KitchenFurnitureBlock.spaceAt).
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

    /** Small things, two stacks of which fit in a space: measuring tools and spice jars. */
    public static boolean pairs(ItemStack stack) {
        return stack.getItem() instanceof MeasuringToolItem || stack.getItem() instanceof SpiceJarItem;
    }

    /** Whether it can go in at all: anything but a storage bag. */
    public static boolean fits(ItemStack stack) {
        return !stack.isEmpty() && !stack.is(PCPantry.STORAGE_BAG_SM_ITEM.get()) && !stack.is(PCPantry.STORAGE_BAG_LG_ITEM.get());
    }

    /**
     * Puts as much of a stack as fits into this space: onto a stack of the same thing there, else into an empty space,
     * else (small things) beside another small thing. Returns how many went in; the stack itself isn't changed.
     */
    public int insert(int index, ItemStack stack) {
        if (!fits(stack) || index < 0 || index >= spaces.size()) return 0;
        List<ItemStack> space = spaces.get(index);
        int moved = 0;
        for (ItemStack kept : space) {
            if (ItemStack.isSameItemSameComponents(kept, stack)) {
                moved = Math.min(stack.getCount(), kept.getMaxStackSize() - kept.getCount());
                if (moved > 0) kept.grow(moved);
                break;
            }
        }
        if (moved == 0 && (space.isEmpty() || (space.size() == 1 && pairs(stack) && pairs(space.getFirst())))) {
            moved = stack.getCount();
            space.add(stack.copy());
        }
        if (moved > 0) changed();
        return moved;
    }

    /** Takes from the last stack put into this space: one, or the whole stack. */
    public ItemStack take(int index, boolean all) {
        if (index < 0 || index >= spaces.size()) return ItemStack.EMPTY;
        List<ItemStack> space = spaces.get(index);
        if (space.isEmpty()) return ItemStack.EMPTY;
        ItemStack last = space.getLast();
        ItemStack taken = last.split(all ? last.getCount() : 1);
        if (last.isEmpty()) space.removeLast();
        changed();
        return taken;
    }

    public boolean isEmpty(int index) {
        return index < 0 || index >= spaces.size() || spaces.get(index).isEmpty();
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
