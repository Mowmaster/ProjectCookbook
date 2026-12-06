package com.mowmaster.projectcookbook.Recipes;

import com.mojang.serialization.MapCodec;
import com.mowmaster.projectcookbook.Brewing.BottleLabel;
import com.mowmaster.projectcookbook.Brewing.BottleShape;
import com.mowmaster.projectcookbook.Registry.PCBrewing;
import com.mowmaster.projectcookbook.Registry.PCDataComponents;
import com.mowmaster.projectcookbook.Registry.PCRecipeSerializers;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Optional;

/**
 * A bottle of a drink (or a cheese wheel) and a label (dyed, and named in an anvil if you like) crafted together: the bottle wears the label
 * (BottleLabel) in its colour, named for the label's text. A new label replaces an old one.
 */
public class LabelBottleRecipe extends CustomRecipe {
    public static final LabelBottleRecipe INSTANCE = new LabelBottleRecipe();
    public static final MapCodec<LabelBottleRecipe> MAP_CODEC = MapCodec.unit(INSTANCE);
    public static final StreamCodec<RegistryFriendlyByteBuf, LabelBottleRecipe> STREAM_CODEC = StreamCodec.unit(INSTANCE);

    /** The bottle (index 0) and label (index 1), or null if the grid isn't exactly one of each. */
    private static ItemStack[] find(CraftingInput input) {
        ItemStack bottle = ItemStack.EMPTY, label = ItemStack.EMPTY;
        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (stack.isEmpty()) continue;
            if ((BottleShape.isFilled(stack) || stack.getItem() instanceof com.mowmaster.projectcookbook.Dairy.CheeseWheelItem) && bottle.isEmpty()) bottle = stack;
            else if (stack.is(PCBrewing.BOTTLE_LABEL.get()) && label.isEmpty()) label = stack;
            else return null;
        }
        return bottle.isEmpty() || label.isEmpty() ? null : new ItemStack[]{bottle, label};
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return find(input) != null;
    }

    @Override
    public ItemStack assemble(CraftingInput input) {
        ItemStack[] found = find(input);
        if (found == null) return ItemStack.EMPTY;
        ItemStack bottle = found[0].copyWithCount(1);
        ItemStack label = found[1];
        // A cheese wheel: its label, and its look (cut wedges and the label's colour)
        if (bottle.getItem() instanceof com.mowmaster.projectcookbook.Dairy.CheeseWheelItem) {
            com.mowmaster.projectcookbook.Dairy.CheeseWheelItem.label(bottle, label);
            return bottle;
        }
        DyedItemColor dyed = label.get(DataComponents.DYED_COLOR);
        int color = dyed != null ? dyed.rgb() : BottleLabel.PAPER;
        Component name = label.get(DataComponents.CUSTOM_NAME);
        bottle.set(PCDataComponents.BOTTLE_LABEL.get(), new BottleLabel(color, Optional.ofNullable(name).map(Component::getString)));
        // The label's colour, for the bottle's item model (its label layer is tinted by custom_model_data's first colour)
        bottle.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(List.of(), List.of(), List.of(), List.of(0xFF000000 | color)));
        return bottle;
    }

    @Override
    public RecipeSerializer<LabelBottleRecipe> getSerializer() {
        return PCRecipeSerializers.LABEL_BOTTLE.get();
    }
}
