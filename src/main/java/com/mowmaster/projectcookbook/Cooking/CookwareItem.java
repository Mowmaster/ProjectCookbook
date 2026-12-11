package com.mowmaster.projectcookbook.Cooking;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * A frying pan, cooking pot or stock pot of some material. Right-click a burner with it to set it down;
 * sneak and left-click to pick it back up, food and all (projectcookbook:cooktop keeps what's in it, and it cools while carried).
 */
public class CookwareItem extends Item {
    private final CookwareType type;
    private final CookwareMaterial material;

    public CookwareItem(CookwareType type, CookwareMaterial material, Properties properties) {
        super(properties);
        this.type = type;
        this.material = material;
    }

    public CookwareType type() {
        return type;
    }

    public CookwareMaterial material() {
        return material;
    }

    public static @Nullable CookwareItem of(ItemStack stack) {
        return stack.getItem() instanceof CookwareItem cookware ? cookware : null;
    }
}
