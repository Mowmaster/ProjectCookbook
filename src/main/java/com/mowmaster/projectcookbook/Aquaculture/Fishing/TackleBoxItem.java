package com.mowmaster.projectcookbook.Aquaculture.Fishing;

import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Registry.PCDataComponents;
import com.mowmaster.projectcookbook.Registry.PCDataMaps;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * A tackle box: holds bait (anything in projectcookbook:bait), like a bundle. Right-click bait onto it (or it onto
 * bait) in your inventory to put it in; right-click it empty-handed onto an empty slot (or with nothing carried) to take
 * the bait out. Our rods use its bait before any loose in your inventory (as a bow uses arrows).
 */
public class TackleBoxItem extends Item {
    public static final int MAX_STACKS = 4;

    public TackleBoxItem(Properties properties) {
        super(properties);
    }

    public static boolean isBait(ItemStack stack) {
        return !stack.isEmpty() && stack.typeHolder().getData(PCDataMaps.BAIT) != null;
    }

    public static @Nullable Bait bait(ItemStack stack) {
        return stack.isEmpty() ? null : stack.typeHolder().getData(PCDataMaps.BAIT);
    }

    /** Its bait (copies). */
    public static List<ItemStack> contents(ItemStack box) {
        List<ItemStack> list = new ArrayList<>();
        for (ItemStack stack : box.getOrDefault(PCDataComponents.TACKLE_CONTENTS.get(), List.<ItemStack>of())) {
            if (!stack.isEmpty()) list.add(stack.copy());
        }
        return list;
    }

    public static void setContents(ItemStack box, List<ItemStack> contents) {
        List<ItemStack> kept = new ArrayList<>();
        for (ItemStack stack : contents) if (!stack.isEmpty()) kept.add(stack.copy());
        if (kept.isEmpty()) box.remove(PCDataComponents.TACKLE_CONTENTS.get());
        else box.set(PCDataComponents.TACKLE_CONTENTS.get(), List.copyOf(kept));
    }

    /** Puts bait in (merging with what's there); returns how much went in. */
    public static int insert(ItemStack box, ItemStack bait) {
        if (!isBait(bait)) return 0;
        List<ItemStack> contents = contents(box);
        int before = bait.getCount();
        ItemStack left = bait.copy();
        for (ItemStack stack : contents) {
            if (left.isEmpty()) break;
            if (ItemStack.isSameItemSameComponents(stack, left)) {
                int moved = Math.min(left.getCount(), stack.getMaxStackSize() - stack.getCount());
                stack.grow(moved);
                left.shrink(moved);
            }
        }
        if (!left.isEmpty() && contents.size() < MAX_STACKS) {
            contents.add(left.copy());
            left.setCount(0);
        }
        setContents(box, contents);
        return before - left.getCount();
    }

    /** Takes the first stack of bait out. */
    public static ItemStack takeStack(ItemStack box) {
        List<ItemStack> contents = contents(box);
        if (contents.isEmpty()) return ItemStack.EMPTY;
        ItemStack taken = contents.remove(0);
        setContents(box, contents);
        return taken;
    }

    /** Uses up one bait from it; returns that bait (a stack of one), or empty. */
    public static ItemStack useOne(ItemStack box) {
        List<ItemStack> contents = contents(box);
        if (contents.isEmpty()) return ItemStack.EMPTY;
        ItemStack first = contents.get(0);
        ItemStack one = first.copyWithCount(1);
        first.shrink(1);
        setContents(box, contents);
        return one;
    }

    /** The box clicked onto a slot: puts that slot's bait in, or (onto an empty slot) takes bait out. */
    @Override
    public boolean overrideStackedOnOther(ItemStack box, Slot slot, ClickAction action, Player player) {
        if (action != ClickAction.SECONDARY) return false;
        ItemStack inSlot = slot.getItem();
        if (inSlot.isEmpty()) {
            ItemStack taken = takeStack(box);
            if (taken.isEmpty()) return false;
            ItemStack left = slot.safeInsert(taken);
            if (!left.isEmpty()) insert(box, left);
            player.playSound(SoundEvents.BUNDLE_REMOVE_ONE, 0.8F, 1.0F);
            return true;
        }
        if (!isBait(inSlot)) return false;
        int moved = insert(box, inSlot);
        if (moved > 0) {
            slot.safeTake(moved, moved, player);
            player.playSound(SoundEvents.BUNDLE_INSERT, 0.8F, 1.0F);
        }
        return true;
    }

    /** Something carried clicked onto the box: bait goes in; with nothing carried, bait comes out onto the cursor. */
    @Override
    public boolean overrideOtherStackedOnMe(ItemStack box, ItemStack carried, Slot slot, ClickAction action, Player player, SlotAccess access) {
        if (action != ClickAction.SECONDARY || !slot.allowModification(player)) return false;
        if (carried.isEmpty()) {
            ItemStack taken = takeStack(box);
            if (taken.isEmpty()) return false;
            access.set(taken);
            player.playSound(SoundEvents.BUNDLE_REMOVE_ONE, 0.8F, 1.0F);
            return true;
        }
        if (!isBait(carried)) return false;
        int moved = insert(box, carried);
        if (moved > 0) {
            carried.shrink(moved);
            player.playSound(SoundEvents.BUNDLE_INSERT, 0.8F, 1.0F);
        }
        return true;
    }

    /** Tooltip lines: what bait it holds. */
    public static List<Component> describe(ItemStack box) {
        List<Component> lines = new ArrayList<>();
        List<ItemStack> contents = contents(box);
        if (contents.isEmpty()) {
            lines.add(Component.translatable("fishing." + PCReferences.MODID + ".tackle_empty").withStyle(ChatFormatting.GRAY));
        }
        for (ItemStack stack : contents) {
            lines.add(Component.literal(stack.getCount() + "x ").append(stack.getHoverName()).withStyle(ChatFormatting.GRAY));
        }
        return lines;
    }
}
