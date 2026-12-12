package com.mowmaster.projectcookbook.Butchery;

import com.mowmaster.mowlib.reading.IReadableItem;
import com.mowmaster.mowlib.reading.ReadingPaper;
import com.mowmaster.projectcookbook.Hud.HudLine;
import com.mowmaster.projectcookbook.Hud.IToolHud;
import com.mowmaster.projectcookbook.Hud.ToolHud;
import com.mowmaster.projectcookbook.PCReferences;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * A butcher's knife (wood to netherite, PCButchery). Animals it kills leave a carcass (ButcheryEvents); on the meat
 * hook it skins and cuts carcasses (HangingCarcassEntity). How much it can raise a cut's quality is data
 * (projectcookbook:quality_tools), so better knives make better cuts.
 *
 * Held, it reads the carcass looked at (it took over from the Guide to Butchering): on the paper, the animal, its bleeding
 * and skinning, then every cut with how many are left, the one aimed at marked; compact (Hud/ToolHud), the animal, its
 * bleeding and skinning while they last, and the cuts taken with the one aimed at. The cuts are outlined on the carcass
 * while it's held (Client/CarcassRenderer).
 */
public class ItemButchersKnife extends Item implements IReadableItem, IToolHud {
    public static final String HUD_KEY = "butchery";

    public ItemButchersKnife(Properties properties) {
        super(properties);
    }

    public static boolean isKnife(ItemStack stack) {
        return stack.getItem() instanceof ItemButchersKnife;
    }

    /** Whether a player holds a butcher's knife (MowLib's ReadingSight condition; the carcass outlines). */
    public static boolean isHeld(Player player) {
        return isKnife(player.getMainHandItem()) || isKnife(player.getOffhandItem());
    }

    /** The hanging carcass under the crosshair, within reach and not behind a block, with where it's aimed at. */
    public static @Nullable EntityHitResult lookedAtCarcass(Level level, Player player) {
        double reach = player.entityInteractionRange();
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getViewVector(1.0F).scale(reach));
        HitResult block = level.clip(new ClipContext(eye, end, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
        if (block.getType() != HitResult.Type.MISS) end = block.getLocation();
        AABB area = player.getBoundingBox().expandTowards(end.subtract(eye)).inflate(1.0);
        return ProjectileUtil.getEntityHitResult(player, eye, end, area, entity -> entity instanceof HangingCarcassEntity, eye.distanceToSqr(end));
    }

    /** The cut aimed at on a skinned carcass, or null. */
    public static @Nullable CutRegion aimed(HangingCarcassEntity carcass, EntityHitResult hit) {
        CarcassData data = carcass.data();
        return data != null && carcass.isSkinned() ? data.regionAt(carcass.alongBody(hit.getLocation().y)) : null;
    }

    private static Component animal(HangingCarcassEntity carcass) {
        CarcassMob mob = carcass.mob();
        EntityType<?> type = mob != null ? mob.entityType() : null;
        if (type == null) return Component.translatable("item." + PCReferences.MODID + ".carcass");
        return mob.baby() ? Component.translatable("carcass." + PCReferences.MODID + ".young", type.getDescription()) : type.getDescription();
    }

    /** Bleeding (with the time left) or bled; null once it's skinned. */
    private static @Nullable Component bleeding(HangingCarcassEntity carcass, CarcassData data) {
        if (carcass.isSkinned()) return null;
        if (carcass.isFullyBled()) return Component.translatable("meat_hook." + PCReferences.MODID + ".bled").withStyle(ChatFormatting.DARK_GREEN);
        long seconds = (data.bleedSeconds() * 20L - carcass.bleedTicks()) / 20;
        return Component.translatable("meat_hook." + PCReferences.MODID + ".bleeding", String.format("%d:%02d", seconds / 60, seconds % 60)).withStyle(ChatFormatting.RED);
    }

    /** Skin strokes done of those needed; null once it's skinned. */
    private static @Nullable Component skinning(HangingCarcassEntity carcass, CarcassData data) {
        if (carcass.isSkinned()) return null;
        return Component.translatable("meat_hook." + PCReferences.MODID + ".skin", carcass.strokes(), data.skinStrokes()).withStyle(ChatFormatting.GOLD);
    }

    /** A cut and how many are left (dark once used up), marked when it's the one aimed at. */
    private static Component cutLine(CutRegion region, int left, boolean aimed) {
        MutableComponent line = Component.empty();
        if (aimed) line.append(Component.literal("▶ ").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        line.append(region.displayName().copy().withStyle(left <= 0 ? ChatFormatting.DARK_GRAY : aimed ? ChatFormatting.GOLD : ChatFormatting.BLACK));
        line.append(Component.literal(" (" + left + ")").withStyle(left <= 0 ? ChatFormatting.DARK_GRAY : ChatFormatting.GRAY));
        if (aimed) line.withStyle(ChatFormatting.BOLD);
        return line;
    }

    @Override
    public @Nullable ReadingPaper read(ItemStack stack, Level level, Player player) {
        if (ToolHud.compact(player, HUD_KEY)) return null;
        EntityHitResult hit = lookedAtCarcass(level, player);
        if (hit == null || !(hit.getEntity() instanceof HangingCarcassEntity carcass) || carcass.data() == null) return null;
        CarcassData data = carcass.data();
        List<Component> lines = new ArrayList<>();
        MutableComponent title = animal(carcass).copy().withStyle(ChatFormatting.BOLD);
        if (carcass.fatness() > 0) title.append(Component.literal("  ").append(Component.translatable("carcass." + PCReferences.MODID + ".fatness",
                HangingCarcassEntity.fatnessDots(carcass.fatness())).withStyle(ChatFormatting.GOLD)));
        lines.add(title);
        Component bleeding = bleeding(carcass, data), skinning = skinning(carcass, data);
        if (bleeding != null) lines.add(bleeding);
        if (skinning != null) {
            lines.add(skinning);
            lines.add(Component.translatable("guide." + PCReferences.MODID + ".skin_first").withStyle(ChatFormatting.GRAY));
            return ReadingPaper.of(lines);
        }
        lines.add(Component.translatable("carcass." + PCReferences.MODID + ".cuts", carcass.totalCutsTaken(), carcass.totalCuts()).withStyle(ChatFormatting.GRAY));
        lines.add(Component.empty());
        CutRegion aimed = aimed(carcass, hit);
        Map<String, Integer> taken = carcass.cutsTaken();
        for (CutRegion region : data.regions()) {
            lines.add(cutLine(region, carcass.maxCuts(region) - taken.getOrDefault(region.name(), 0), region == aimed));
        }
        return ReadingPaper.of(lines);
    }

    @Override
    public boolean readWhenHeld(ItemStack stack) {
        // Not in compact mode: then nothing of it on the left (not even its tooltip)
        return ToolHud.paperShown(HUD_KEY);
    }

    // ---- Compact HUD ----

    @Override
    public String hudKey() {
        return HUD_KEY;
    }

    @Override
    public @Nullable List<HudLine> compact(ItemStack stack, Level level, Player player) {
        EntityHitResult hit = lookedAtCarcass(level, player);
        if (hit == null || !(hit.getEntity() instanceof HangingCarcassEntity carcass) || carcass.data() == null) return null;
        CarcassData data = carcass.data();
        List<HudLine> lines = new ArrayList<>();
        lines.add(HudLine.of(animal(carcass).copy().withStyle(ChatFormatting.BOLD)));
        Component bleeding = bleeding(carcass, data), skinning = skinning(carcass, data);
        // Only while they last: the bleeding until it's bled, the skinning until it's skinned
        if (bleeding != null && !carcass.isFullyBled()) lines.add(HudLine.of(bleeding));
        if (skinning != null) {
            lines.add(HudLine.of(skinning));
            return lines;
        }
        MutableComponent cuts = Component.translatable("carcass." + PCReferences.MODID + ".cuts", carcass.totalCutsTaken(), carcass.totalCuts()).withStyle(ChatFormatting.GRAY);
        CutRegion aimed = aimed(carcass, hit);
        if (aimed != null) {
            int left = carcass.maxCuts(aimed) - carcass.cutsTaken().getOrDefault(aimed.name(), 0);
            cuts.append("  ").append(aimed.displayName().copy().withStyle(left > 0 ? ChatFormatting.GOLD : ChatFormatting.DARK_GRAY))
                    .append(Component.literal(" (" + left + ")").withStyle(ChatFormatting.GRAY));
        }
        lines.add(HudLine.of(cuts));
        return lines;
    }
}
