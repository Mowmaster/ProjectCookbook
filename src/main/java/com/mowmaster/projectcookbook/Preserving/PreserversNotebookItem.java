package com.mowmaster.projectcookbook.Preserving;

import com.mowmaster.mowlib.reading.IReadableItem;
import com.mowmaster.mowlib.reading.ReadingPaper;
import com.mowmaster.projectcookbook.Brewing.FermentingJarBlockEntity;
import com.mowmaster.projectcookbook.Butchery.CuringRackBlockEntity;
import com.mowmaster.projectcookbook.Cooking.Cooktop;
import com.mowmaster.projectcookbook.Cooking.CooktopHolder;
import com.mowmaster.projectcookbook.Cooking.Doneness;
import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Registry.PCPreserving;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * The Preserver's Notebook: the HUD item for preserving and fermenting. Held, it reads on MowLib's reading HUD a
 * fermenting jar that's fermenting (vinegar, fish, grains, pickles), a cooking pot of jam, jelly, fruit butter or fruit
 * in syrup (whether it has set yet), and a curing rack drying fruit. Not looking at one, it explains them.
 */
public class PreserversNotebookItem extends Item implements IReadableItem, com.mowmaster.projectcookbook.Hud.IToolHud {
    /** The jar stages that are fermenting (the hydrometer reads the rest: brewing). */
    public static final Set<FermentingJarBlockEntity.Stage> FERMENTING = Set.of(FermentingJarBlockEntity.Stage.VINEGAR, FermentingJarBlockEntity.Stage.FISH,
            FermentingJarBlockEntity.Stage.GRAIN, FermentingJarBlockEntity.Stage.PICKLE);

    public PreserversNotebookItem(Properties properties) {
        super(properties);
    }

    public static boolean isHeld(Player player) {
        return player.getMainHandItem().is(PCPreserving.PRESERVERS_NOTEBOOK.get()) || player.getOffhandItem().is(PCPreserving.PRESERVERS_NOTEBOOK.get());
    }

    /** Whether a dish is a preserve: one of the preserving items. */
    public static boolean isPreserve(ItemStack stack) {
        for (var item : PCPreserving.foods()) if (stack.is(item.get())) return true;
        return false;
    }

    @Override
    public @Nullable ReadingPaper read(ItemStack stack, Level level, Player player) {
        if (com.mowmaster.projectcookbook.Hud.ToolHud.compact(player, HUD_KEY)) return null;
        // Not looking at a preserve: nothing (how it's used is in the cookbook's Tools)
        return readTarget(level, player);
    }

    /** How it's used (the cookbook's Tools tab). */
    public static List<Component> howTo() {
        String key = "notebook." + PCReferences.MODID + ".";
        return List.of(
                Component.translatable("item." + PCReferences.MODID + ".preservers_notebook").withStyle(ChatFormatting.BOLD),
                Component.translatable(key + "look").withStyle(ChatFormatting.GRAY),
                Component.translatable(key + "jam"),
                Component.translatable(key + "butter"),
                Component.translatable(key + "set"),
                Component.translatable(key + "dried"),
                Component.translatable(key + "candied"),
                Component.translatable(key + "vinegar"),
                Component.translatable(key + "fish"),
                Component.translatable(key + "grain"),
                Component.translatable(key + "pickles"));
    }

    /**
     * What it reads in the block looked at (a fermenting jar, a pot of a preserve, fruit drying on a curing rack), or null
     * if it isn't looking at one (the cookbook reads these too).
     */
    public static @Nullable ReadingPaper readTarget(Level level, Player player) {
        HitResult hit = player.pick(player.blockInteractionRange(), 1.0F, false);
        if (hit instanceof BlockHitResult blockHit && hit.getType() == HitResult.Type.BLOCK) {
            BlockEntity at = level.getBlockEntity(blockHit.getBlockPos());
            if (at instanceof FermentingJarBlockEntity jar && FERMENTING.contains(jar.stage())) return ReadingPaper.of(jar.readings());
            if (at instanceof CooktopHolder holder && holder.cooktop().isPot() && holder.cooktop().potResult() != null
                    && isPreserve(holder.cooktop().potResult().create())) {
                return ReadingPaper.of(potReadings(holder.cooktop()));
            }
            if (at instanceof CuringRackBlockEntity rack && rack.status() != null) {
                List<Component> lines = new ArrayList<>();
                lines.add(Component.translatable("block." + PCReferences.MODID + ".curing_rack").withStyle(ChatFormatting.BOLD));
                lines.add(rack.status());
                return ReadingPaper.of(lines);
            }
        }
        return null;
    }

    /** A pot of a preserve: what it is, whether it has set, and the jars it fills. */
    private static List<Component> potReadings(Cooktop cooktop) {
        String key = "notebook." + PCReferences.MODID + ".";
        List<Component> lines = new ArrayList<>();
        ItemStack dish = cooktop.potResult().create();
        lines.add(dish.getHoverName().copy().withStyle(ChatFormatting.BOLD));
        Doneness doneness = cooktop.potDoneness();
        if (doneness != null) {
            String state = switch (doneness) {
                case COOKING, RARE, MEDIUM -> "not_set";
                case PERFECT -> "set";
                case OVERCOOKED -> "stiff";
                case BURNT -> "burnt";
            };
            lines.add(Component.translatable(key + "pot_" + state).withStyle(doneness == Doneness.PERFECT ? ChatFormatting.GREEN
                    : doneness == Doneness.COOKING ? ChatFormatting.YELLOW : ChatFormatting.RED));
        }
        lines.add(Cooktop.progressBar(Math.min(1.0F, cooktop.potRatio()), doneness));
        ItemStack container = cooktop.potContainer();
        lines.add(container.isEmpty() ? Component.translatable(key + "servings_hand", cooktop.potServings()).withStyle(ChatFormatting.GRAY)
                : Component.translatable(key + "servings", cooktop.potServings(), container.getHoverName()).withStyle(ChatFormatting.GRAY));
        return lines;
    }

    @Override
    public boolean readWhenHeld(ItemStack stack) {
        // Not in compact mode: then nothing of it on the left (not even its tooltip)
        return com.mowmaster.projectcookbook.Hud.ToolHud.paperShown(HUD_KEY);
    }

    // ---- Compact HUD (Hud/ToolHud: MowLib's activate key flips this kind of tool between the paper and the top HUD) ----

    public static final String HUD_KEY = "preserving";

    @Override
    public String hudKey() {
        return HUD_KEY;
    }

    @Override
    public @Nullable List<com.mowmaster.projectcookbook.Hud.HudLine> compact(ItemStack stack, Level level, Player player) {
        ReadingPaper target = readTarget(level, player);
        return target == null ? null : com.mowmaster.projectcookbook.Hud.HudLine.fromPaper(target.lines(), 2);
    }
}
