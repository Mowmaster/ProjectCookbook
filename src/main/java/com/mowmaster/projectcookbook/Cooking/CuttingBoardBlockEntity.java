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
    /** The cookbook recipe the stack is being cut for (spaghetti from noodle dough...), or null: until the stack is gone. */
    private net.minecraft.resources.@Nullable Identifier guide;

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

    public net.minecraft.resources.@Nullable Identifier guide() {
        return guide;
    }

    public void setGuide(net.minecraft.resources.@Nullable Identifier guide) {
        this.guide = guide;
        chops = 0;
        changed();
    }

    /** What cutting the top one makes, and in how many chops. */
    public record Cut(ItemStack result, int chops, boolean followed) {}

    /**
     * How the top one is cut: for the cookbook recipe the board follows, if it's made from it (its servings, in its
     * work's chops); otherwise as projectcookbook:chopping says; or null.
     */
    public @Nullable Cut cut() {
        if (item == null) return null;
        ItemStack top = item.create().copyWithCount(1);
        if (guide != null) {
            com.mowmaster.projectcookbook.Cookbook.CookbookRecipe recipe = com.mowmaster.projectcookbook.Cookbook.CookbookRecipe.of(guide);
            if (recipe != null && recipe.uses(top)) {
                return new Cut(new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(guide), recipe.servings()), recipe.work(), true);
            }
        }
        ChoppingRecipe chopping = recipe();
        return chopping != null ? new Cut(chopping.result().create(), chopping.chops(), false) : null;
    }

    /** Whether something could go on the board: it chops, or a cutting board recipe is made from it. */
    public static boolean choppable(ItemStack stack) {
        if (stack.typeHolder().getData(PCDataMaps.CHOPPING) != null) return true;
        for (var recipe : net.minecraft.core.registries.BuiltInRegistries.ITEM.getDataMap(PCDataMaps.COOKBOOK).values()) {
            if (recipe.station() == com.mowmaster.projectcookbook.Cookbook.CookbookRecipe.Station.CUTTING_BOARD && recipe.uses(stack)) return true;
        }
        return false;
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
        // The stack's gone: so is the recipe it was cut for
        if (item == null) guide = null;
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
        Cut cut = cut();
        if (cut == null) return false;
        chops++;
        changed();
        return chops >= cut.chops();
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
        guide = input.read("guide", net.minecraft.resources.Identifier.CODEC).orElse(null);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.storeNullable("item", ItemStackTemplate.CODEC, item);
        output.putInt("chops", chops);
        output.storeNullable("guide", net.minecraft.resources.Identifier.CODEC, guide);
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
