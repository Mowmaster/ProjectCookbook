package com.mowmaster.projectcookbook.Cooking;

import com.mojang.serialization.Codec;
import com.mowmaster.projectcookbook.Food.Freshness;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

import java.util.ArrayList;
import java.util.List;

/**
 * A warmer box: holds up to 4 stacks of warm food (foods best served warm). While its door is shut and the stove is
 * lit, the food stays as warm as it gets (its full warm time, from whenever it's taken out) and doesn't cook. With the
 * door open, or the stove out, it cools as it would anywhere.
 */
public class WarmerCompartment {
    public static final int SLOTS = 4;
    public static final Codec<List<ItemStackTemplate>> CODEC = ItemStackTemplate.CODEC.listOf();

    private final List<ItemStackTemplate> stacks = new ArrayList<>();

    public List<ItemStackTemplate> stacks() {
        return stacks;
    }

    public void load(List<ItemStackTemplate> loaded) {
        stacks.clear();
        stacks.addAll(loaded);
    }

    public boolean isEmpty() {
        return stacks.isEmpty();
    }

    public boolean accepts(ItemStack stack) {
        return Freshness.isWarmFood(stack) && (stacks.size() < SLOTS || canMerge(stack));
    }

    private boolean canMerge(ItemStack stack) {
        for (ItemStackTemplate held : stacks) {
            ItemStack existing = held.create();
            if (ItemStack.isSameItemSameComponents(existing, stack) && existing.getCount() < existing.getMaxStackSize()) return true;
        }
        return false;
    }

    /** Puts in as much of the stack as fits; returns how many went in. */
    public int add(ItemStack stack) {
        int moved = 0;
        for (int i = 0; i < stacks.size() && moved < stack.getCount(); i++) {
            ItemStack existing = stacks.get(i).create();
            if (!ItemStack.isSameItemSameComponents(existing, stack)) continue;
            int room = existing.getMaxStackSize() - existing.getCount();
            int take = Math.min(room, stack.getCount() - moved);
            if (take <= 0) continue;
            existing.grow(take);
            stacks.set(i, ItemStackTemplate.fromNonEmptyStack(existing));
            moved += take;
        }
        if (moved < stack.getCount() && stacks.size() < SLOTS) {
            stacks.add(ItemStackTemplate.fromNonEmptyStack(stack.copyWithCount(stack.getCount() - moved)));
            moved = stack.getCount();
        }
        return moved;
    }

    /** Takes the last stack back out. */
    public ItemStack takeOne() {
        return stacks.isEmpty() ? ItemStack.EMPTY : stacks.removeLast().create();
    }

    /** Every second: shut and heated, the food is topped back up to its full warm time. Returns true if anything changed. */
    public boolean tick(Level level, boolean keepWarm) {
        if (!keepWarm || stacks.isEmpty() || level.getGameTime() % 20 != 0) return false;
        boolean changed = false;
        for (int i = 0; i < stacks.size(); i++) {
            ItemStack stack = stacks.get(i).create();
            ItemStackTemplate before = stacks.get(i);
            if (Freshness.warmToMax(stack, level)) {
                ItemStackTemplate after = ItemStackTemplate.fromNonEmptyStack(stack);
                if (!after.equals(before)) {
                    stacks.set(i, after);
                    changed = true;
                }
            }
        }
        return changed;
    }

    public void drop(Level level, BlockPos pos) {
        for (ItemStackTemplate stack : stacks) Block.popResource(level, pos, stack.create());
        stacks.clear();
    }
}
