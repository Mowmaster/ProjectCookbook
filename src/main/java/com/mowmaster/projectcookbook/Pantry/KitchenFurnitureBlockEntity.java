package com.mowmaster.projectcookbook.Pantry;

import com.mowmaster.mowlib.reading.IReadableBlock;
import com.mowmaster.mowlib.reading.ReadingContext;
import com.mowmaster.mowlib.reading.ReadingPaper;
import com.mowmaster.mowlib.tint.CBTintBlockEntity;
import com.mowmaster.mowlib.tint.CBTintData;
import com.mowmaster.mowlib.tint.IColorableBlock;
import com.mowmaster.mowlib.tint.ITintHolder;
import com.mowmaster.projectcookbook.Cooking.CookwareItem;
import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Registry.PCBlockEntities;
import com.mowmaster.projectcookbook.Registry.PCPantry;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * What's kept in a cabinet (two shelves) or counter (one): each shelf has 4 slots, left and right, front and back
 * (slot = shelf * 4 + column * 2 + depth; depth 0 is the front), each holding a stack of one thing. Cookware, spice jars
 * and storage canisters are big (big()): one takes the front slot of its side and the back slot behind it too, so a
 * shelf takes 2 of them. Storage bags are too big for it. Which slot is used is where it's clicked
 * (KitchenFurnitureBlock.slotAt). With the reading HUD, looking at a slot shows what's in it and how many.
 */
public class KitchenFurnitureBlockEntity extends BlockEntity implements IReadableBlock, ITintHolder {
    public static final int PER_SHELF = 4;

    private final List<ItemStack> slots = new ArrayList<>();
    /** Its colours, by KitchenFurnitureBlock.TintRegion (MowLib tinting). */
    private final CBTintData tints;

    public KitchenFurnitureBlockEntity(BlockPos pos, BlockState state) {
        super(PCBlockEntities.KITCHEN_FURNITURE.get(), pos, state);
        this.tints = new CBTintData(this, state.getBlock() instanceof IColorableBlock colorable ? colorable.getTintRegionCount() : 0);
        int shelves = state.getBlock() instanceof KitchenFurnitureBlock furniture ? furniture.style().shelves() : 1;
        for (int i = 0; i < shelves * PER_SHELF; i++) slots.add(ItemStack.EMPTY);
    }

    public List<ItemStack> slots() {
        return slots;
    }

    /** Big things, one to a side of a shelf (shown at the front): our cookware, spice jars, storage canisters. */
    public static boolean big(ItemStack stack) {
        return stack.getItem() instanceof CookwareItem || stack.getItem() instanceof SpiceJarItem || stack.getItem() instanceof PantryStorageItem;
    }

    /** Whether it can go in at all: anything but a storage bag. */
    public static boolean fits(ItemStack stack) {
        return !stack.isEmpty() && !stack.is(PCPantry.STORAGE_BAG_SM_ITEM.get()) && !stack.is(PCPantry.STORAGE_BAG_LG_ITEM.get());
    }

    private static int front(int slot) {
        return slot & ~1;
    }

    private boolean valid(int slot) {
        return slot >= 0 && slot < slots.size();
    }

    /** The slot that holds what's at this slot: the front one when a big thing there fills the side. */
    public int holder(int slot) {
        if (!valid(slot)) return -1;
        return big(slots.get(front(slot))) ? front(slot) : slot;
    }

    /** What's at this slot (a big thing in front counts for the slot behind it too). */
    public ItemStack at(int slot) {
        int holder = holder(slot);
        return holder < 0 ? ItemStack.EMPTY : slots.get(holder);
    }

    /**
     * Puts as much of a stack as fits at this slot: onto a stack of the same thing there, or into it if it's empty (a big
     * thing into the front slot of that side, if the side is empty). Returns how many went in; the stack isn't changed.
     */
    public int insert(int slot, ItemStack stack) {
        if (!fits(stack) || !valid(slot)) return 0;
        int target = big(stack) ? front(slot) : holder(slot);
        ItemStack kept = slots.get(target);
        int moved;
        if (kept.isEmpty()) {
            // A big thing needs the whole side
            if (big(stack) && !slots.get(target + 1).isEmpty()) return 0;
            moved = Math.min(stack.getCount(), stack.getMaxStackSize());
            slots.set(target, stack.copyWithCount(moved));
        } else if (ItemStack.isSameItemSameComponents(kept, stack)) {
            moved = Math.min(stack.getCount(), kept.getMaxStackSize() - kept.getCount());
            if (moved <= 0) return 0;
            kept.grow(moved);
        } else {
            return 0;
        }
        changed();
        return moved;
    }

    /** Takes from what's at this slot: one, or the whole stack. */
    public ItemStack take(int slot, boolean all) {
        int holder = holder(slot);
        if (holder < 0 || slots.get(holder).isEmpty()) return ItemStack.EMPTY;
        ItemStack kept = slots.get(holder);
        ItemStack taken = kept.split(all ? kept.getCount() : 1);
        if (kept.isEmpty()) slots.set(holder, ItemStack.EMPTY);
        changed();
        return taken;
    }

    public boolean isEmpty(int slot) {
        return at(slot).isEmpty();
    }

    /** The reading HUD: what's in the slot looked at, and how many (nothing while the door is shut). */
    @Override
    public @Nullable ReadingPaper read(ReadingContext context) {
        // The cookbook has the left side while it's held
        if (com.mowmaster.projectcookbook.Hud.ToolHud.cookbookHeld(context.player())) return null;
        if (!context.state().getOptionalValue(BlockStateProperties.OPEN).orElse(false)) return null;
        ItemStack stack = at(KitchenFurnitureBlock.slotAt(context.state(), context.pos(), context.hit().getLocation()));
        String key = "kitchen_furniture." + PCReferences.MODID + ".";
        if (stack.isEmpty()) return ReadingPaper.of(List.of(Component.translatable(key + "empty").withStyle(ChatFormatting.GRAY)));
        return ReadingPaper.of(List.of(Component.translatable(key + "holds", stack.getHoverName(), stack.getCount()).withStyle(ChatFormatting.GOLD)));
    }

    // ---- colours ----

    @Override
    public int getColor(int region) {
        return tints.getColor(region);
    }

    /** Dyed: keeps the colour, and switches that surface to its tintable texture (its DYED_ property). */
    @Override
    public void setColor(int region, int color) {
        KitchenFurnitureBlock.TintRegion[] regions = KitchenFurnitureBlock.TintRegion.values();
        if (level != null && !level.isClientSide() && region >= 0 && region < regions.length && region < tints.regionCount()) {
            BlockState state = getBlockState();
            boolean dyed = color != CBTintBlockEntity.UNDYED;
            if (state.hasProperty(regions[region].dyed()) && state.getValue(regions[region].dyed()) != dyed) {
                level.setBlock(worldPosition, state.setValue(regions[region].dyed(), dyed), Block.UPDATE_ALL);
            }
        }
        tints.setColor(region, color);
    }

    @Override
    public int getTint(int tintIndex) {
        return tints.getTint(tintIndex);
    }

    /** Loads colours only when they changed: CBTintData re-meshes the chunk on clients, and this syncs with every item. */
    private void loadTints(ValueInput input) {
        for (int region = 0; region < tints.regionCount(); region++) {
            int color = input.getIntOr(region == 0 ? "color" : "color" + region, CBTintBlockEntity.UNDYED);
            if (color != tints.getColor(region)) {
                tints.load(input);
                return;
            }
        }
    }

    /** Broken: everything inside drops. */
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (level == null || level.isClientSide()) return;
        for (ItemStack stack : slots) if (!stack.isEmpty()) Block.popResource(level, pos, stack);
        slots.replaceAll(stack -> ItemStack.EMPTY);
    }

    private void changed() {
        setChanged();
        if (level != null && !level.isClientSide()) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        loadTints(input.childOrEmpty("tint"));
        slots.replaceAll(stack -> ItemStack.EMPTY);
        List<ItemStack> saved = input.read("slots", ItemStack.OPTIONAL_CODEC.listOf()).orElse(List.of());
        for (int i = 0; i < saved.size() && i < slots.size(); i++) slots.set(i, saved.get(i));
        // Saved before shelves had 4 slots: spaces of up to two stacks, left and right on each shelf
        List<List<ItemStack>> old = input.read("spaces", ItemStack.OPTIONAL_CODEC.listOf().listOf()).orElse(List.of());
        for (int space = 0; space < old.size(); space++) {
            int first = (space / 2) * PER_SHELF + (space % 2) * 2;
            List<ItemStack> stacks = old.get(space);
            for (int i = 0; i < stacks.size() && i < 2 && first + i < slots.size(); i++) slots.set(first + i, stacks.get(i));
        }
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        tints.save(output.child("tint"));
        output.store("slots", ItemStack.OPTIONAL_CODEC.listOf(), List.copyOf(slots));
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
