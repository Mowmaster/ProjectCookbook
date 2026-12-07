package com.mowmaster.projectcookbook.Skills;

import com.mojang.serialization.Codec;
import com.mowmaster.projectcookbook.PCReferences;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * The skills a player levels up by doing (Skills): each caps the quality of what it makes, so the best food needs both
 * good equipment and practice.
 * <ul>
 * <li>Butchery: skinning and cutting carcasses (caps cut quality).</li>
 * <li>Ranching: looking after tagged animals, milking (caps milk), churning butter and pressing cheese (caps them).</li>
 * <li>Farming: harvesting grown crops.</li>
 * <li>Cooking: food from pans and pots on a stove (caps it).</li>
 * <li>Baking: food from ovens (caps it).</li>
 * <li>Arborist: felling trees.</li>
 * <li>Brewing: fermenting and distilling.</li>
 * <li>Apiarist: harvesting hives (caps honey and combs; higher levels harvest extra).</li>
 * <li>Aquaculturist: looking after tagged fish and turtles (Aquaculture), fishing, and food from the water.</li>
 * <li>Foraging: cutting wild food with a knife (caps it; higher levels find more).</li>
 * </ul>
 */
public enum Skill implements StringRepresentable {
    BUTCHERY("butchery", Items.IRON_SWORD),
    RANCHING("ranching", Items.WHEAT),
    FARMING("farming", Items.IRON_HOE),
    COOKING("cooking", Items.COOKED_BEEF),
    BAKING("baking", Items.BREAD),
    ARBORIST("arborist", Items.IRON_AXE),
    BREWING("brewing", Items.BREWING_STAND),
    APIARIST("apiarist", Items.BEEHIVE),
    AQUACULTURIST("aquaculturist", Items.FISHING_ROD),
    FORAGING("foraging", Items.SWEET_BERRIES);

    public static final Codec<Skill> CODEC = StringRepresentable.fromEnum(Skill::values);

    private final String name;
    private final Item icon;

    Skill(String name, Item icon) {
        this.name = name;
        this.icon = icon;
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    public ItemStack icon() {
        return new ItemStack(icon);
    }

    public Component displayName() {
        return Component.translatable("skill." + PCReferences.MODID + "." + name);
    }

    public static Skill byName(String name) {
        for (Skill skill : values()) {
            if (skill.name.equalsIgnoreCase(name)) return skill;
        }
        return null;
    }
}
