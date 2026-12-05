package com.mowmaster.projectcookbook.Client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/**
 * Items lying flat in a pile inside a block (a crushing tub, a fruit press, a fermenting jar): laid out in layers of a
 * grid in a box (in pixels), each turned a little at random (the same each frame). Render states are kept and reused.
 */
public final class ItemPile {
    /** A box to lay items in, in pixels: its floor, sides, how many to a row, the height of a layer, and item size. */
    public record Layout(float minX, float maxX, float minZ, float maxZ, float floor, int perRow, float layerStep, float scale, float ceiling) {
        int perLayer() {
            return perRow * perRow;
        }
    }

    private static final class Piece {
        final ItemStackRenderState item = new ItemStackRenderState();
        float x, y, z, yaw, scale;
    }

    private final Piece[] pieces;
    private int count;

    public ItemPile(int max) {
        pieces = new Piece[max];
        for (int i = 0; i < max; i++) pieces[i] = new Piece();
    }

    public void clear() {
        count = 0;
    }

    public boolean isEmpty() {
        return count == 0;
    }

    /**
     * Adds this many of an item to the pile (on top of what's there), each scaled by size (1 normal; less as it's crushed
     * or dissolves). The floor can be raised (a liquid's surface).
     */
    public void add(ItemModelResolver resolver, ItemStack stack, int amount, float size, Layout layout, float floor, @Nullable Level level, long seed) {
        if (stack.isEmpty()) return;
        float cellX = (layout.maxX - layout.minX) / layout.perRow, cellZ = (layout.maxZ - layout.minZ) / layout.perRow;
        for (int n = 0; n < amount && count < pieces.length; n++) {
            int index = count;
            Piece piece = pieces[count++];
            resolver.updateForTopItem(piece.item, stack, ItemDisplayContext.FIXED, level, null, (int) (seed + index));
            long hash = mix(seed * 31 + index);
            int cell = index % layout.perLayer(), layer = index / layout.perLayer();
            piece.x = layout.minX + cellX * (cell % layout.perRow + 0.5F) + jitter(hash, 0) * cellX * 0.3F;
            piece.z = layout.minZ + cellZ * (cell / layout.perRow + 0.5F) + jitter(hash, 16) * cellZ * 0.3F;
            piece.y = Math.min(layout.ceiling, floor + 0.1F + layer * layout.layerStep + (cell % 2) * 0.05F);
            piece.yaw = (hash >>> 32 & 0xFFFF) / 65535.0F * 360.0F;
            piece.scale = layout.scale * size;
        }
    }

    private static long mix(long x) {
        x ^= x >>> 33;
        x *= 0xff51afd7ed558ccdL;
        x ^= x >>> 33;
        x *= 0xc4ceb9fe1a85ec53L;
        return x ^ x >>> 33;
    }

    /** -1 to 1. */
    private static float jitter(long hash, int shift) {
        return ((hash >>> shift & 0xFFFF) / 65535.0F) * 2.0F - 1.0F;
    }

    public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light) {
        for (int i = 0; i < count; i++) {
            Piece piece = pieces[i];
            if (piece.item.isEmpty() || piece.scale <= 0.01F) continue;
            poseStack.pushPose();
            poseStack.translate(piece.x / 16.0F, piece.y / 16.0F, piece.z / 16.0F);
            poseStack.rotateDegrees(Axis.YP, piece.yaw);
            poseStack.rotateDegrees(Axis.XP, 90.0F);
            poseStack.scale(piece.scale, piece.scale, piece.scale);
            piece.item.submit(poseStack, collector, light, OverlayTexture.NO_OVERLAY, 0);
            poseStack.popPose();
        }
    }
}
