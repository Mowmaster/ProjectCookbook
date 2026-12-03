package com.mowmaster.projectcookbook.Cooking;

import com.mojang.serialization.Codec;
import com.mowmaster.projectcookbook.Quality.QualityHelper;
import com.mowmaster.projectcookbook.Registry.PCCooking;
import com.mowmaster.projectcookbook.Registry.PCDataMaps;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * An oven box: up to 4 items baking (projectcookbook:baking), each on its own timer, at the heat the stove gives it;
 * a quarter as fast with the door open. Done, perfect, overcooked and burnt as in a pan.
 */
public class OvenCompartment {
    public static final int SLOTS = 4;
    /** Cooking speed with the door open. */
    public static final float OPEN_DOOR = 0.25F;
    public static final Codec<List<CookingSlot>> CODEC = CookingSlot.CODEC.listOf();

    private final List<CookingSlot> slots = new ArrayList<>();

    public List<CookingSlot> slots() {
        return slots;
    }

    public void load(List<CookingSlot> loaded) {
        slots.clear();
        slots.addAll(loaded);
    }

    public static @Nullable FryingRecipe bakingRecipe(ItemStack stack) {
        return stack.isEmpty() ? null : stack.typeHolder().getData(PCDataMaps.BAKING);
    }

    public boolean canBake(ItemStack stack) {
        return slots.size() < SLOTS && bakingRecipe(stack) != null;
    }

    public void add(ItemStack stack) {
        FryingRecipe recipe = bakingRecipe(stack);
        if (recipe != null) slots.add(new CookingSlot(ItemStackTemplate.fromNonEmptyStack(stack, 1), 0, recipe.ticks(), recipe.result()));
    }

    public boolean isEmpty() {
        return slots.isEmpty();
    }

    public void tick(Heat heat, boolean doorOpen) {
        float speed = heat.cookSpeed() * (doorOpen ? OPEN_DOOR : 1.0F);
        if (speed <= 0) return;
        for (int i = 0; i < slots.size(); i++) slots.set(i, slots.get(i).withProgress(slots.get(i).progress() + speed));
    }

    private @Nullable Doneness lastTaken;

    /** How done the last food taken out was (for skill experience), cleared when read. */
    public @Nullable Doneness takeLastDoneness() {
        Doneness taken = lastTaken;
        lastTaken = null;
        return taken;
    }

    /** Takes the furthest-along item out: raw if not done, baked (with doneness, warm) or burnt. */
    public ItemStack takeOne(Level level) {
        if (slots.isEmpty()) return ItemStack.EMPTY;
        int best = 0;
        for (int i = 1; i < slots.size(); i++) {
            if (slots.get(i).ratio() > slots.get(best).ratio()) best = i;
        }
        CookingSlot slot = slots.remove(best);
        lastTaken = slot.doneness();
        ItemStack input = slot.input().create();
        return switch (slot.doneness()) {
            case COOKING -> input;
            case BURNT -> new ItemStack(PCCooking.BURNT_FOOD.get());
            default -> Cooktop.cooked(slot.result().create(), QualityHelper.getLevel(input), slot.doneness(), level, 1.0F);
        };
    }

    public void drop(Level level, BlockPos pos) {
        for (CookingSlot slot : slots) {
            if (slot.doneness() == Doneness.COOKING) Block.popResource(level, pos, slot.input().create());
        }
        slots.clear();
    }

    public int stage() {
        int stage = slots.size();
        for (CookingSlot slot : slots) stage = stage * 31 + slot.doneness().ordinal() + 1;
        return stage;
    }

    public float displayRatio() {
        float best = -1;
        for (CookingSlot slot : slots) best = Math.max(best, slot.ratio());
        return best;
    }
}
