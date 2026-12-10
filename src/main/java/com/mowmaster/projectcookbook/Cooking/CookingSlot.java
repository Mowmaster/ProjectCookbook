package com.mowmaster.projectcookbook.Cooking;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.item.ItemStackTemplate;

/**
 * One item cooking (in a pan or an oven): the raw item, its progress in ticks at Medium heat (heat and cookware make
 * it go faster or slower, so it's fractional), and the recipe's cook time and result (copied when added).
 * In a pan it may be stuck (no oil: a star worse, burns faster, may not come out first try) or greasy (too much oil:
 * a star worse).
 */
public record CookingSlot(ItemStackTemplate input, float progress, int cookTicks, ItemStackTemplate result, boolean stuck, boolean greasy) {
    public static final Codec<CookingSlot> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ItemStackTemplate.CODEC.fieldOf("input").forGetter(CookingSlot::input),
            Codec.FLOAT.optionalFieldOf("progress", 0.0F).forGetter(CookingSlot::progress),
            Codec.INT.fieldOf("cook_ticks").forGetter(CookingSlot::cookTicks),
            ItemStackTemplate.CODEC.fieldOf("result").forGetter(CookingSlot::result),
            Codec.BOOL.optionalFieldOf("stuck", false).forGetter(CookingSlot::stuck),
            Codec.BOOL.optionalFieldOf("greasy", false).forGetter(CookingSlot::greasy)
    ).apply(instance, CookingSlot::new));

    public CookingSlot(ItemStackTemplate input, float progress, int cookTicks, ItemStackTemplate result) {
        this(input, progress, cookTicks, result, false, false);
    }

    public CookingSlot withProgress(float progress) {
        return new CookingSlot(input, progress, cookTicks, result, stuck, greasy);
    }

    public CookingSlot unstuck() {
        return new CookingSlot(input, progress, cookTicks, result, false, greasy);
    }

    public Doneness doneness() {
        return Doneness.of(progress, cookTicks, preference() != null);
    }

    /** How it likes to be cooked (steaks, chops), or null if it just cooks until done. */
    public @org.jspecify.annotations.Nullable CookPreference preference() {
        return CookPreference.of(input.item());
    }

    /** Stars gained or lost if taken out now. */
    public int qualityChange() {
        CookPreference preference = preference();
        return preference != null ? preference.qualityChange(doneness()) : doneness().qualityChange();
    }

    /** Its progress nodes and how done it is ("Medium ★", "✔ Perfect!"). */
    public net.minecraft.network.chat.Component progressBar() {
        Doneness doneness = doneness();
        net.minecraft.network.chat.MutableComponent bar = net.minecraft.network.chat.Component.empty().append(Doneness.progressNodes(ratio()));
        if (doneness != Doneness.COOKING) bar.append(" ").append(doneness.displayName(preference()));
        return bar;
    }

    /** Cooked out of the pan or oven: its result, with its quality changed for how done it is, and (cooked by degrees) its degree. */
    public net.minecraft.world.item.ItemStack cookedResult(int ingredientLevel, net.minecraft.world.level.Level level, float warmth) {
        net.minecraft.world.item.ItemStack cooked = Cooktop.cooked(result.create(), ingredientLevel, qualityChange(), level, warmth);
        CookPreference.Degree degree = preference() != null ? CookPreference.Degree.of(doneness()) : null;
        if (degree != null) cooked.set(com.mowmaster.projectcookbook.Registry.PCDataComponents.DONENESS.get(), degree);
        return cooked;
    }

    public float ratio() {
        return cookTicks <= 0 ? 0 : progress / cookTicks;
    }
}
