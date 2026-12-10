package com.mowmaster.projectcookbook.Cookbook;

import com.mojang.serialization.Codec;
import com.mowmaster.projectcookbook.PCReferences;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;

/** The cookbook's bookmarks: each recipe is filed under one (CookbookRecipe.category). */
public enum CookbookCategory implements StringRepresentable {
    MEAT(Items.COOKED_BEEF),
    FISH(Items.COOKED_COD),
    SOUPS(Items.MUSHROOM_STEW),
    PASTA(Items.WHEAT),
    BAKING(Items.BREAD),
    PRESERVES(Items.SWEET_BERRIES),
    BREWS(Items.HONEY_BOTTLE),
    SIDES(Items.BAKED_POTATO);

    public static final Codec<CookbookCategory> CODEC = StringRepresentable.fromEnum(CookbookCategory::values);

    private final ItemLike icon;

    CookbookCategory(ItemLike icon) {
        this.icon = icon;
    }

    public ItemStack icon() {
        return new ItemStack(icon);
    }

    public Component title() {
        return Component.translatable("cookbook." + PCReferences.MODID + ".category." + getSerializedName());
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase();
    }
}
