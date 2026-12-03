package com.mowmaster.projectcookbook.Client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mowmaster.projectcookbook.Farming.CompostBinBlockEntity;
import com.mowmaster.projectcookbook.Farming.CompostContents;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Draws a compost bin's layers inside the bin model (block/composter_bin): each layer in the texture of what it is
 * (compost_nitrogen / phosphorus / potassium), or, once done, all in the finished compost's texture (one kind, or
 * mixed).
 */
public class CompostBinRenderer implements BlockEntityRenderer<CompostBinBlockEntity, CompostBinRenderer.State> {
    /** Each layer's box, in pixels (as the hand-made composter model's layers). */
    private static final float MIN_X = 1.1F, MAX_X = 14.65F, MIN_Z = 1.1F, MAX_Z = 14.9F;
    private static final float BOTTOM = 1.0F, LAYER = 1.72F;

    public CompostBinRenderer(BlockEntityRendererProvider.Context context) {
    }

    public static class State extends BlockEntityRenderState {
        final List<Identifier> layers = new ArrayList<>();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(CompostBinBlockEntity bin, State state, float partialTick, Vec3 cameraPos, ModelFeatureRenderer.@Nullable CrumblingOverlay crumbling) {
        BlockEntityRenderer.super.extractRenderState(bin, state, partialTick, cameraPos, crumbling);
        state.layers.clear();
        CompostContents result = bin.phase() == CompostBinBlockEntity.Phase.DONE ? bin.result() : null;
        for (CompostBinBlockEntity.Layer layer : bin.layers()) state.layers.add(result != null ? result.texture() : layer.element().texture());
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        int light = state.lightCoords;
        for (int i = 0; i < state.layers.size(); i++) {
            float y0 = (BOTTOM + i * LAYER) / 16.0F, y1 = (BOTTOM + (i + 1) * LAYER) / 16.0F;
            boolean top = i == state.layers.size() - 1;
            collector.submitCustomGeometry(poseStack, RenderTypes.entitySolid(state.layers.get(i)),
                    (pose, consumer) -> box(pose, consumer, light, MIN_X / 16.0F, y0, MIN_Z / 16.0F, MAX_X / 16.0F, y1, MAX_Z / 16.0F, top));
        }
    }

    private static void box(PoseStack.Pose pose, VertexConsumer consumer, int light, float x0, float y0, float z0, float x1, float y1, float z1, boolean top) {
        if (top) quad(pose, consumer, light, 0, 1, 0, x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0);
        quad(pose, consumer, light, 0, 0, -1, x0, y1, z0, x1, y1, z0, x1, y0, z0, x0, y0, z0);
        quad(pose, consumer, light, 0, 0, 1, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1);
        quad(pose, consumer, light, -1, 0, 0, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0);
        quad(pose, consumer, light, 1, 0, 0, x1, y1, z0, x1, y1, z1, x1, y0, z1, x1, y0, z0);
    }

    private static void quad(PoseStack.Pose pose, VertexConsumer consumer, int light, float nx, float ny, float nz,
                             float ax, float ay, float az, float bx, float by, float bz, float cx, float cy, float cz, float dx, float dy, float dz) {
        vertex(pose, consumer, light, nx, ny, nz, ax, ay, az, 0, 0);
        vertex(pose, consumer, light, nx, ny, nz, bx, by, bz, 1, 0);
        vertex(pose, consumer, light, nx, ny, nz, cx, cy, cz, 1, 1);
        vertex(pose, consumer, light, nx, ny, nz, dx, dy, dz, 0, 1);
    }

    private static void vertex(PoseStack.Pose pose, VertexConsumer consumer, int light, float nx, float ny, float nz, float x, float y, float z, float u, float v) {
        consumer.addVertex(pose, x, y, z).setColor(0xFFFFFFFF).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
    }
}
