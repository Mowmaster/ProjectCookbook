package com.mowmaster.projectcookbook.Recipes;

import com.mojang.serialization.MapCodec;
import com.mowmaster.projectcookbook.Arborist.WoodItems;
import com.mowmaster.projectcookbook.Arborist.WoodTypes;
import com.mowmaster.projectcookbook.Registry.PCArborist;
import com.mowmaster.projectcookbook.Registry.PCRecipeSerializers;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

/**
 * Crafting with staves, whose results take the wood of what goes in (WoodItems):
 * <ul>
 * <li>a stave on its own: a plank of its wood;</li>
 * <li>two staves side by side: a barrel lid;</li>
 * <li>two lids and six staves, laid out as a vanilla barrel (staves down the sides, lids top and bottom middle): a
 *     cask. Mixed woods make a "Wooden" one.</li>
 * </ul>
 */
public final class WoodworkingRecipes {
    private WoodworkingRecipes() {}

    private static boolean isStave(ItemStack stack) {
        return stack.is(PCArborist.STAVE.get());
    }

    private static boolean isLid(ItemStack stack) {
        return stack.is(PCArborist.BARREL_LID.get());
    }

    /** A stave into a plank of its wood. */
    public static class StavePlanks extends CustomRecipe {
        public static final StavePlanks INSTANCE = new StavePlanks();
        public static final MapCodec<StavePlanks> MAP_CODEC = MapCodec.unit(INSTANCE);
        public static final StreamCodec<RegistryFriendlyByteBuf, StavePlanks> STREAM_CODEC = StreamCodec.unit(INSTANCE);

        private static ItemStack only(CraftingInput input) {
            ItemStack found = ItemStack.EMPTY;
            for (int i = 0; i < input.size(); i++) {
                ItemStack stack = input.getItem(i);
                if (stack.isEmpty()) continue;
                if (!found.isEmpty()) return ItemStack.EMPTY;
                found = stack;
            }
            return found;
        }

        private static Block planks(ItemStack stave) {
            Identifier wood = WoodItems.wood(stave);
            return wood == null ? null : WoodTypes.planks(wood);
        }

        @Override
        public boolean matches(CraftingInput input, Level level) {
            ItemStack stave = only(input);
            return isStave(stave) && planks(stave) != null;
        }

        @Override
        public ItemStack assemble(CraftingInput input) {
            Block planks = planks(only(input));
            return planks == null ? ItemStack.EMPTY : new ItemStack(planks);
        }

        @Override
        public RecipeSerializer<StavePlanks> getSerializer() {
            return PCRecipeSerializers.STAVE_PLANKS.get();
        }
    }

    /** Two staves side by side into a barrel lid. */
    public static class BarrelLid extends CustomRecipe {
        public static final BarrelLid INSTANCE = new BarrelLid();
        public static final MapCodec<BarrelLid> MAP_CODEC = MapCodec.unit(INSTANCE);
        public static final StreamCodec<RegistryFriendlyByteBuf, BarrelLid> STREAM_CODEC = StreamCodec.unit(INSTANCE);

        @Override
        public boolean matches(CraftingInput input, Level level) {
            return input.width() == 2 && input.height() == 1 && isStave(input.getItem(0, 0)) && isStave(input.getItem(1, 0));
        }

        @Override
        public ItemStack assemble(CraftingInput input) {
            Identifier wood = WoodTypes.combine(WoodItems.wood(input.getItem(0, 0)), WoodItems.wood(input.getItem(1, 0)));
            return WoodItems.withWood(new ItemStack(PCArborist.BARREL_LID.get()), wood);
        }

        @Override
        public RecipeSerializer<BarrelLid> getSerializer() {
            return PCRecipeSerializers.BARREL_LID.get();
        }
    }

    /** Two lids and six staves, as a vanilla barrel, into a cask. */
    public static class Cask extends CustomRecipe {
        public static final Cask INSTANCE = new Cask();
        public static final MapCodec<Cask> MAP_CODEC = MapCodec.unit(INSTANCE);
        public static final StreamCodec<RegistryFriendlyByteBuf, Cask> STREAM_CODEC = StreamCodec.unit(INSTANCE);

        @Override
        public boolean matches(CraftingInput input, Level level) {
            if (input.width() != 3 || input.height() != 3) return false;
            for (int y = 0; y < 3; y++) {
                for (int x = 0; x < 3; x++) {
                    ItemStack stack = input.getItem(x, y);
                    boolean ok = x != 1 ? isStave(stack) : y == 1 ? stack.isEmpty() : isLid(stack);
                    if (!ok) return false;
                }
            }
            return true;
        }

        @Override
        public ItemStack assemble(CraftingInput input) {
            Identifier wood = null;
            boolean first = true;
            for (int i = 0; i < input.size(); i++) {
                ItemStack stack = input.getItem(i);
                if (stack.isEmpty()) continue;
                Identifier part = WoodItems.wood(stack);
                wood = first ? (part == null ? WoodTypes.MIXED : part) : WoodTypes.combine(wood, part);
                first = false;
            }
            return WoodItems.withWood(new ItemStack(PCArborist.CASK_ITEM.get()), wood == null ? WoodTypes.MIXED : wood);
        }

        @Override
        public RecipeSerializer<Cask> getSerializer() {
            return PCRecipeSerializers.CASK.get();
        }
    }
}
