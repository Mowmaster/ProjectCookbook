package com.mowmaster.projectcookbook.Dairy;

import com.mowmaster.mowlib.reading.IReadableItem;
import com.mowmaster.mowlib.reading.ReadingPaper;
import com.mowmaster.projectcookbook.Brewing.FermentingJarBlockEntity;
import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Registry.PCDairy;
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

import java.util.List;

/**
 * A dairy thermometer. Held, it reads on MowLib's reading HUD a jar of milk or cream (how it's setting, what it'll be),
 * a butter churn, a cheese press, or a cheese wheel set down. Not looking at one, it explains dairy.
 */
public class DairyThermometerItem extends Item implements IReadableItem, com.mowmaster.projectcookbook.Hud.IToolHud {
    public DairyThermometerItem(Properties properties) {
        super(properties);
    }

    /** Whether a player holds one (MowLib's ReadingSight condition). */
    public static boolean isHeld(Player player) {
        return player.getMainHandItem().is(PCDairy.DAIRY_THERMOMETER.get()) || player.getOffhandItem().is(PCDairy.DAIRY_THERMOMETER.get());
    }

    @Override
    public @Nullable ReadingPaper read(ItemStack stack, Level level, Player player) {
        if (com.mowmaster.projectcookbook.Hud.ToolHud.compact(player, HUD_KEY)) return null;
        // Not looking at dairy: nothing (how it's used is in the cookbook's Tools)
        return readTarget(level, player);
    }

    /** How it's used (the cookbook's Tools tab). */
    public static List<Component> howTo() {
        String key = "thermometer." + PCReferences.MODID + ".";
        return List.of(
                Component.translatable("item." + PCReferences.MODID + ".dairy_thermometer").withStyle(ChatFormatting.BOLD),
                Component.translatable(key + "look").withStyle(ChatFormatting.GRAY),
                Component.translatable(key + "milk"),
                Component.translatable(key + "culture"),
                Component.translatable(key + "strain"),
                Component.translatable(key + "butter"),
                Component.translatable(key + "cheese"),
                Component.translatable(key + "age"));
    }

    /**
     * What it reads where the player looks (a set-down cheese wheel; a jar of milk or cream, the churn or the press), or
     * null if nothing (the cookbook reads these too).
     */
    public static @Nullable ReadingPaper readTarget(Level level, Player player) {
        // A cheese wheel set down (looked at): its age, salt, wax and quality
        net.minecraft.world.phys.Vec3 eye = player.getEyePosition();
        net.minecraft.world.phys.Vec3 look = player.getViewVector(1.0F);
        double reach = player.entityInteractionRange();
        net.minecraft.world.phys.EntityHitResult wheelHit = net.minecraft.world.entity.projectile.ProjectileUtil.getEntityHitResult(player, eye, eye.add(look.scale(reach)),
                player.getBoundingBox().expandTowards(look.scale(reach)).inflate(1.0), entity -> entity instanceof CheeseWheelEntity, reach * reach);
        if (wheelHit != null && wheelHit.getEntity() instanceof CheeseWheelEntity wheel) {
            ItemStack cheese = wheel.getWheel();
            List<Component> lines = new java.util.ArrayList<>();
            lines.add(cheese.getHoverName().copy().withStyle(ChatFormatting.BOLD));
            long today = com.mowmaster.projectcookbook.Brewing.Ageing.today(level);
            lines.addAll(CheeseWheelItem.describe(cheese, today));
            Cheese made = CheeseWheelItem.cheese(cheese);
            if (made != null) lines.add(com.mowmaster.projectcookbook.Quality.QualityTier.describe(made.qualityNow(today, CheeseWheelItem.isWaxed(cheese), CheeseWheelItem.isBlue(cheese))));
            return ReadingPaper.of(lines);
        }
        HitResult hit = player.pick(player.blockInteractionRange(), 1.0F, false);
        if (hit instanceof BlockHitResult blockHit && hit.getType() == HitResult.Type.BLOCK) {
            BlockEntity at = level.getBlockEntity(blockHit.getBlockPos());
            if (at instanceof FermentingJarBlockEntity jar && jar.dairy() != null) return ReadingPaper.of(jar.dairyReadings());
            if (at instanceof ButterChurnBlockEntity churn) return ReadingPaper.of(churn.readings());
            if (at instanceof CheesePressBlockEntity press) return ReadingPaper.of(press.readings());
        }
        return null;
    }

    @Override
    public boolean readWhenHeld(ItemStack stack) {
        // Not in compact mode: then nothing of it on the left (not even its tooltip)
        return com.mowmaster.projectcookbook.Hud.ToolHud.paperShown(HUD_KEY);
    }

    // ---- Compact HUD (Hud/ToolHud: MowLib's activate key flips this kind of tool between the paper and the top HUD) ----

    public static final String HUD_KEY = "dairy";

    @Override
    public String hudKey() {
        return HUD_KEY;
    }

    @Override
    public @Nullable List<com.mowmaster.projectcookbook.Hud.HudLine> compact(ItemStack stack, Level level, Player player) {
        // What's in it, and how it's coming along
        ReadingPaper target = readTarget(level, player);
        return target == null ? null : com.mowmaster.projectcookbook.Hud.HudLine.fromPaper(target.lines(), 2);
    }
}
