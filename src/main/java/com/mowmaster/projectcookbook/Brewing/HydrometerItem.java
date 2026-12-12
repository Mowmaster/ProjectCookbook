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
public class HydrometerItem extends Item implements IReadableItem, com.mowmaster.projectcookbook.Hud.IToolHud {
    public HydrometerItem(Properties properties) {
        super(properties);
    }

    /** Whether a player holds one (MowLib's ReadingSight condition). */
    public static boolean isHeld(Player player) {
        return player.getMainHandItem().is(PCBrewing.HYDROMETER.get()) || player.getOffhandItem().is(PCBrewing.HYDROMETER.get());
    }

    @Override
    public @Nullable ReadingPaper read(ItemStack stack, Level level, Player player) {
        if (com.mowmaster.projectcookbook.Hud.ToolHud.compact(player, HUD_KEY)) return null;
        // Not looking at a jar, cask or still: nothing (how it's used is in the cookbook's Tools)
        return readTarget(level, player);
    }

    /** How it's used (the cookbook's Tools tab): what it reads, and the brews. */
    public static List<Component> howTo() {
        String key = "hydrometer." + PCReferences.MODID + ".";
        return List.of(
                Component.translatable("item." + PCReferences.MODID + ".hydrometer").withStyle(ChatFormatting.BOLD),
                Component.translatable(key + "look").withStyle(ChatFormatting.GRAY),
                Component.translatable(key + "mead"),
                Component.translatable(key + "cider"),
                Component.translatable(key + "beer"),
                Component.translatable(key + "wine"),
                Component.translatable(key + "still"),
                Component.translatable(key + "yeast"),
                Component.translatable(key + "fruit"),
                Component.translatable(key + "filter"));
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
        // Not in compact mode: then nothing of it on the left (not even its tooltip)
        return com.mowmaster.projectcookbook.Hud.ToolHud.paperShown(HUD_KEY);
    }

    // ---- Compact HUD (Hud/ToolHud: MowLib's activate key flips this kind of tool between the paper and the top HUD) ----

    public static final String HUD_KEY = "brewing";

    @Override
    public String hudKey() {
        return HUD_KEY;
    }

    @Override
    public @Nullable List<com.mowmaster.projectcookbook.Hud.HudLine> compact(ItemStack stack, Level level, Player player) {
        // What's in it and how much (out of the most it holds) on one line, then how long it's aged
        List<Component> lines = compactTarget(level, player);
        if (lines == null) return null;
        List<com.mowmaster.projectcookbook.Hud.HudLine> compact = new java.util.ArrayList<>();
        for (Component line : lines) compact.add(com.mowmaster.projectcookbook.Hud.HudLine.of(line));
        return compact;
    }

    /** The compact lines for the jar, cask or still looked at (the cookbook shows these too), or null if it isn't one. */
    public static @Nullable List<Component> compactTarget(Level level, Player player) {
        HitResult hit = player.pick(player.blockInteractionRange(), 1.0F, false);
        if (!(hit instanceof BlockHitResult blockHit) || hit.getType() != HitResult.Type.BLOCK) return null;
        net.minecraft.world.level.block.entity.BlockEntity at = level.getBlockEntity(blockHit.getBlockPos());
        if (at instanceof FermentingJarBlockEntity jar) {
            // Fermenting (vinegar, fish, grains, pickles) is read with the Preserver's Notebook
            if (com.mowmaster.projectcookbook.Preserving.PreserversNotebookItem.FERMENTING.contains(jar.stage())) return null;
            return jar.compactReadings();
        }
        if (at instanceof com.mowmaster.projectcookbook.Arborist.CaskBlockEntity cask) return cask.compactReadings();
        if (at instanceof AlcoholStillBlockEntity still) return still.compactReadings();
        return null;
    }
}
