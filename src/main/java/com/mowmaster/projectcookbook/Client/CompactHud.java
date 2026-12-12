package com.mowmaster.projectcookbook.Client;

import com.mowmaster.mowlib.client.HudAnchor;
import com.mowmaster.mowlib.client.MowLibClientConfig;
import com.mowmaster.mowlib.client.reading.ReadingHud;
import com.mowmaster.mowlib.reading.ReadingContext;
import com.mowmaster.mowlib.reading.ReadingPayloads;
import com.mowmaster.mowlib.reading.ReadingRegistry;
import com.mowmaster.mowlib.reading.ReadingSight;
import com.mowmaster.projectcookbook.Cookbook.CookbookItem;
import com.mowmaster.projectcookbook.Hud.HudLine;
import com.mowmaster.projectcookbook.Hud.IToolHud;
import com.mowmaster.projectcookbook.Hud.ToolHud;
import com.mowmaster.projectcookbook.PCReferences;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

import java.util.List;

/**
 * The compact HUD: a held tool's readings in a few lines (IToolHud.compact) in the top HUD, just under MowLib's label of
 * what's looked at, styled like it. Shown for a tool whose kind is set to compact (ToolHud: MowLib's activate key), or for
 * any tool while the cookbook is held (the cookbook has the left side); the cookbook alone shows the stations it reads.
 * Icons are drawn faded for what isn't done yet. Worked out once a tick, drawn each frame.
 */
@EventBusSubscriber(modid = PCReferences.MODID, value = Dist.CLIENT)
public final class CompactHud {
    private CompactHud() {}

    private static final Identifier LABEL = Identifier.fromNamespaceAndPath("mowlib", "reading_label");
    private static final int INK = 0xFF3B2A1A;
    private static final int PADDING = 6;
    private static final int TEXT_HEIGHT = 10;
    private static final int ICON_HEIGHT = 18;
    private static final int GAP = 3;
    /** Laid over an icon to fade it (the paper's colour, mostly opaque). */
    private static final int FADE = 0xB0E8DCC0;

    private static List<HudLine> lines = List.of();
    /** How far down MowLib's label reaches (its bottom edge, in GUI pixels; -1: no label). */
    private static int labelBottom = -1;

    @SubscribeEvent
    public static void registerLayer(RegisterGuiLayersEvent event) {
        event.registerBelow(VanillaGuiLayers.CHAT, Identifier.fromNamespaceAndPath(PCReferences.MODID, "compact_hud"), (graphics, delta) -> draw(graphics));
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        Player player = minecraft.player;
        Level level = minecraft.level;
        lines = List.of();
        labelBottom = -1;
        if (player == null || level == null) return;
        lines = linesFor(player, level);
        if (!lines.isEmpty()) labelBottom = labelBottom(minecraft, player, level);
    }

    /** The held tool's compact lines (main hand first), or the cookbook's alone. */
    private static List<HudLine> linesFor(Player player, Level level) {
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack stack = player.getItemInHand(hand);
            if (stack.getItem() instanceof IToolHud tool && !(stack.getItem() instanceof CookbookItem) && ToolHud.compact(player, tool.hudKey())) {
                List<HudLine> compact = tool.compact(stack, level, player);
                return compact != null ? compact : List.of();
            }
        }
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack stack = player.getItemInHand(hand);
            if (stack.getItem() instanceof CookbookItem) {
                List<HudLine> compact = CookbookItem.compactReadings(level, player);
                return compact != null ? compact : List.of();
            }
        }
        return List.of();
    }

    /** Where MowLib's label ends, if it's showing one (a mob, or a block that isn't read on the paper), else -1. */
    private static int labelBottom(Minecraft minecraft, Player player, Level level) {
        if (!MowLibClientConfig.LABEL_ENABLED.get() || !ReadingSight.canRead(player)) return -1;
        HitResult hit = minecraft.hitResult;
        int answerLines;
        if (hit instanceof EntityHitResult entityHit && hit.getType() == HitResult.Type.ENTITY) {
            answerLines = ReadingPayloads.entityId == entityHit.getEntity().getId() ? ReadingPayloads.entityLines.size() : 0;
        } else if (hit instanceof BlockHitResult blockHit && hit.getType() == HitResult.Type.BLOCK) {
            BlockPos pos = blockHit.getBlockPos();
            BlockState state = level.getBlockState(pos);
            if (state.isAir() || ReadingRegistry.read(new ReadingContext(level, player, pos, state, level.getBlockEntity(pos), blockHit)) != null) return -1;
            answerLines = pos.equals(ReadingPayloads.labelPos) ? ReadingPayloads.labelLines.size() : 0;
        } else {
            return -1;
        }
        int height = 2 * PADDING + 16 + answerLines * TEXT_HEIGHT;
        int screenHeight = minecraft.getWindow().getGuiScaledHeight();
        HudAnchor anchor = MowLibClientConfig.LABEL_ANCHOR.get();
        int y = HudAnchor.keepOnScreen(anchor.y(screenHeight, height) + MowLibClientConfig.LABEL_Y.get(), height, screenHeight);
        return y + height;
    }

    private static void draw(GuiGraphicsExtractor graphics) {
        if (lines.isEmpty()) return;
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.gui.hud.isHidden()) return;
        Font font = minecraft.font;
        int width = 0, height = 0;
        for (HudLine line : lines) {
            width = Math.max(width, lineWidth(font, line));
            height += line.hasIcon() ? ICON_HEIGHT : TEXT_HEIGHT;
        }
        width += 2 * PADDING;
        height += 2 * PADDING - 2;
        HudAnchor anchor = MowLibClientConfig.LABEL_ANCHOR.get();
        int screenWidth = graphics.guiWidth(), screenHeight = graphics.guiHeight();
        int x = HudAnchor.keepOnScreen(anchor.x(screenWidth, width) + MowLibClientConfig.LABEL_X.get(), width, screenWidth);
        int top = labelBottom >= 0 ? labelBottom + 2 : anchor.y(screenHeight, height) + MowLibClientConfig.LABEL_Y.get();
        int y = HudAnchor.keepOnScreen(top, height, screenHeight);
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, LABEL, x, y, width, height);
        int lineY = y + PADDING;
        for (HudLine line : lines) {
            boolean icons = line.hasIcon();
            int partX = x + PADDING;
            for (HudLine.Part part : line.parts()) {
                if (part instanceof HudLine.Icon icon) {
                    graphics.item(icon.stack(), partX, lineY);
                    if (icon.dim()) graphics.fill(partX, lineY, partX + 16, lineY + 16, FADE);
                    partX += 16 + GAP;
                } else if (part instanceof HudLine.Text text) {
                    var ink = ReadingHud.ink(text.text()).getVisualOrderText();
                    graphics.text(font, ink, partX, lineY + (icons ? 4 : 0), INK, false);
                    partX += font.width(ink) + GAP;
                }
            }
            lineY += icons ? ICON_HEIGHT : TEXT_HEIGHT;
        }
    }

    private static int lineWidth(Font font, HudLine line) {
        int width = 0;
        for (HudLine.Part part : line.parts()) {
            if (part instanceof HudLine.Icon) width += 16 + GAP;
            else if (part instanceof HudLine.Text text) width += font.width(ReadingHud.ink(text.text()).getVisualOrderText()) + GAP;
        }
        return Math.max(0, width - GAP);
    }
}
