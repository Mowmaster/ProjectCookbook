package com.mowmaster.projectcookbook.Brewing;

import com.mowmaster.mowlib.reading.IReadableItem;
import com.mowmaster.mowlib.reading.ReadingPaper;
import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Registry.PCBrewing;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * A hydrometer. Held, it reads the fermenting jar being looked at on MowLib's reading HUD: its sugar %, the alcohol it
 * could make and has made, how far along it is, and when it can be filtered. Not looking at one, it explains the
 * general mead recipe.
 */
public class HydrometerItem extends Item implements IReadableItem {
    public HydrometerItem(Properties properties) {
        super(properties);
    }

    /** Whether a player holds one (MowLib's ReadingSight condition). */
    public static boolean isHeld(Player player) {
        return player.getMainHandItem().is(PCBrewing.HYDROMETER.get()) || player.getOffhandItem().is(PCBrewing.HYDROMETER.get());
    }

    @Override
    public @Nullable ReadingPaper read(ItemStack stack, Level level, Player player) {
        ReadingPaper target = readTarget(level, player);
        if (target != null) return target;
        String key = "hydrometer." + PCReferences.MODID + ".";
        return ReadingPaper.of(List.of(
                Component.translatable("item." + PCReferences.MODID + ".hydrometer").withStyle(ChatFormatting.BOLD),
                Component.translatable(key + "look").withStyle(ChatFormatting.GRAY),
                Component.translatable(key + "mead"),
                Component.translatable(key + "cider"),
                Component.translatable(key + "beer"),
                Component.translatable(key + "wine"),
                Component.translatable(key + "still"),
                Component.translatable(key + "yeast"),
                Component.translatable(key + "fruit"),
                Component.translatable(key + "filter")));
    }

    /** What it reads in the block looked at (a jar, cask or still), or null if it isn't looking at one (the cookbook reads these too). */
    public static @Nullable ReadingPaper readTarget(Level level, Player player) {
        HitResult hit = player.pick(player.blockInteractionRange(), 1.0F, false);
        if (hit instanceof BlockHitResult blockHit && hit.getType() == HitResult.Type.BLOCK
                && level.getBlockEntity(blockHit.getBlockPos()) instanceof FermentingJarBlockEntity jar) {
            // Fermenting (vinegar, fish, grains, pickles) is read with the Preserver's Notebook
            if (com.mowmaster.projectcookbook.Preserving.PreserversNotebookItem.FERMENTING.contains(jar.stage())) {
                return ReadingPaper.of(List.of(Component.translatable("block." + PCReferences.MODID + ".fermenting_jar").withStyle(ChatFormatting.BOLD),
                        Component.translatable("hydrometer." + PCReferences.MODID + ".use_notebook").withStyle(ChatFormatting.GRAY)));
            }
            return ReadingPaper.of(jar.readings());
        }
        if (hit instanceof BlockHitResult blockHit && hit.getType() == HitResult.Type.BLOCK
                && level.getBlockEntity(blockHit.getBlockPos()) instanceof com.mowmaster.projectcookbook.Arborist.CaskBlockEntity cask) {
            return ReadingPaper.of(cask.readings());
        }
        if (hit instanceof BlockHitResult blockHit && hit.getType() == HitResult.Type.BLOCK
                && level.getBlockEntity(blockHit.getBlockPos()) instanceof AlcoholStillBlockEntity still) {
            return ReadingPaper.of(still.readings());
        }
        return null;
    }

    @Override
    public boolean readWhenHeld(ItemStack stack) {
        return true;
    }
}
