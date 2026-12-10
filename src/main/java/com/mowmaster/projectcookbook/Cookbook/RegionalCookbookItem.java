package com.mowmaster.projectcookbook.Cookbook;

import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Registry.PCDataMaps;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

import java.util.function.Consumer;

/**
 * A regional cookbook (found in dungeon loot): right-click to read it and learn its group of recipes (CookbookKnowledge),
 * which then appear in your cookbook. The book is kept, so it can be passed round for others to learn from.
 */
public class RegionalCookbookItem extends Item {
    private final String group;

    public RegionalCookbookItem(String group, Properties properties) {
        super(properties);
        this.group = group;
    }

    public String group() {
        return group;
    }

    /** How many recipes it teaches. */
    public int recipeCount() {
        int count = 0;
        for (CookbookRecipe recipe : BuiltInRegistries.ITEM.getDataMap(PCDataMaps.COOKBOOK).values()) {
            if (recipe.unlock().filter(group::equals).isPresent()) count++;
        }
        return count;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!level.isClientSide()) {
            String key = "cookbook." + PCReferences.MODID + ".";
            Component cuisine = Component.translatable(key + "cuisine." + group);
            if (CookbookKnowledge.learnGroup(player, group)) {
                player.sendOverlayMessage(Component.translatable(key + "learned", recipeCount(), cuisine).withStyle(ChatFormatting.GOLD));
                level.playSound(null, player.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1.0F, 1.0F);
                level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.4F, 1.4F);
            } else {
                player.sendOverlayMessage(Component.translatable(key + "already_learned", cuisine));
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        String key = "cookbook." + PCReferences.MODID + ".";
        tooltip.accept(Component.translatable(key + "teaches", recipeCount(), Component.translatable(key + "cuisine." + group)).withStyle(ChatFormatting.GRAY));
        tooltip.accept(Component.translatable(key + "read_to_learn").withStyle(ChatFormatting.DARK_GRAY));
    }
}
