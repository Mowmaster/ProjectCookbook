package com.mowmaster.projectcookbook.Cooking;

import com.mowmaster.projectcookbook.Registry.PCCooking;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;

/**
 * The four kinds of stove.
 * <ul>
 * <li>Poor (brick): coal or charcoal; its heat follows how full the firebox is; an oven can sit on top. More prone to
 *     kitchen fires.</li>
 * <li>Common (cast iron): any stove fuel through the firebox door (or a hopper); door closed it always runs High.
 *     Up to two oven/warmers on each side.</li>
 * <li>Fine (syn gas) and exquisite (bottled lightning): heat set with a dial; one oven/warmer on each side.</li>
 * </ul>
 */
public enum StoveTier {
    //          firebox (seconds)  oven/warmers per side  burnt food catches fire at (x cook time)
    POOR(       640,               0,                     2.0F),
    COMMON(     1600,              2,                     Doneness.FIRE_AT),
    FINE(       1600,              1,                     Doneness.FIRE_AT),
    EXQUISITE(  1600,              1,                     Doneness.FIRE_AT);

    private final int maxFuelSeconds;
    private final int unitsPerSide;
    private final float fireAt;

    StoveTier(int maxFuelSeconds, int unitsPerSide, float fireAt) {
        this.maxFuelSeconds = maxFuelSeconds;
        this.unitsPerSide = unitsPerSide;
        this.fireAt = fireAt;
    }

    public int maxFuelTicks() {
        return maxFuelSeconds * 20;
    }

    public int unitsPerSide() {
        return unitsPerSide;
    }

    public float fireAt() {
        return fireAt;
    }

    public boolean usesDial() {
        return this == FINE || this == EXQUISITE;
    }

    /** Whether this stove burns the item. */
    public boolean acceptsFuel(ItemStack stack) {
        if (stack.isEmpty()) return false;
        return switch (this) {
            case POOR -> stack.is(ItemTags.COALS);
            case COMMON -> StoveBlockEntity.fuelTicksFor(stack) > 0 && !isBottledFuel(stack);
            case FINE -> stack.is(PCCooking.SYN_GAS.get());
            case EXQUISITE -> stack.is(PCCooking.BOTTLED_LIGHTNING.get());
        };
    }

    public static boolean isBottledFuel(ItemStack stack) {
        return stack.is(PCCooking.SYN_GAS.get()) || stack.is(PCCooking.BOTTLED_LIGHTNING.get());
    }

    /** Anything some stove burns (so a stove that doesn't can say so). */
    public static boolean isAnyFuel(ItemStack stack) {
        return StoveBlockEntity.fuelTicksFor(stack) > 0 || isBottledFuel(stack);
    }

    public String getName() {
        return name().toLowerCase();
    }
}
