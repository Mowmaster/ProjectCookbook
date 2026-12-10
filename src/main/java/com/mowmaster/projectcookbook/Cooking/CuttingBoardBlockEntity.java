package com.mowmaster.projectcookbook.Cooking;

import com.mowmaster.projectcookbook.Registry.PCBlockEntities;
import com.mowmaster.projectcookbook.Registry.PCDataMaps;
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

/**
 * Holds what's on a cutting board (a stack of one choppable item: the top one is cut, then the next) and how many chops
 * the top one has had.
 */
public class CuttingBoardBlockEntity extends BlockEntity {
    private @Nullable ItemStackTemplate item;
    private int chops;

    public CuttingBoardBlockEntity(BlockPos pos, BlockState state) {
        super(PCBlockEntities.CUTTING_BOARD.get(), pos, state);
    }

    public @Nullable ItemStackTemplate item() {
        return item;
    }

    public int chops() {
        return chops;
    }

    public @Nullable ChoppingRecipe recipe() {
        return item == null ? null : item.typeHolder().getData(PCDataMaps.CHOPPING);
    }

    public void setItem(ItemStack stack) {
        item = ItemStackTemplate.fromNonEmptyStack(stack, 1);
        chops = 0;
        changed();
    }

    /** How many are on the board. */
    public int count() {
        return item == null ? 0 : item.count();
    }

    /**
     * Puts as many of a stack as fit onto the board: on an empty board, or onto the same item (up to a stack). Returns
     * how many went on; the stack itself isn't changed.
     */
    public int add(ItemStack stack) {
        if (stack.isEmpty()) return 0;
        int max = stack.getMaxStackSize();
        if (item == null) {
            int moved = Math.min(stack.getCount(), max);
            item = ItemStackTemplate.fromNonEmptyStack(stack, moved);
            chops = 0;
            changed();
            return moved;
        }
        ItemStack held = item.create();
        if (!ItemStack.isSameItemSameComponents(held, stack)) return 0;
        int moved = Math.min(stack.getCount(), max - held.getCount());
        if (moved <= 0) return 0;
        item = ItemStackTemplate.fromNonEmptyStack(held, held.getCount() + moved);
        changed();
        return moved;
    }

    /** The top one is cut: one fewer on the board, and the next starts from no chops. */
    public void cutOne() {
        if (item == null) return;
        int left = item.count() - 1;
        item = left > 0 ? ItemStackTemplate.fromNonEmptyStack(item.create(), left) : null;
        chops = 0;
        changed();
    }

    public ItemStack removeItem() {
        ItemStack stack = item != null ? item.create() : ItemStack.EMPTY;
        item = null;
        chops = 0;
        changed();
        return stack;
    }

    /** One chop; returns true when the item is fully cut. */
    public boolean chop() {
        ChoppingRecipe recipe = recipe();
        if (recipe == null) return false;
        chops++;
        changed();
        return chops >= recipe.chops();
    }

    /** Breaking the board drops what's on it. */
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (level != null && item != null) Block.popResource(level, pos, item.create());
    }

    private void changed() {
        setChanged();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        item = input.read("item", ItemStackTemplate.CODEC).orElse(null);
        chops = input.getIntOr("chops", 0);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.storeNullable("item", ItemStackTemplate.CODEC, item);
        output.putInt("chops", chops);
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
