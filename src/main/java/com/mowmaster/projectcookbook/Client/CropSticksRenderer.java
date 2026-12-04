package com.mowmaster.projectcookbook.Client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mowmaster.projectcookbook.Farming.CropSticksBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.MovingBlockRenderState;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Draws the crop growing in crop sticks or breeder sticks (its block model at its age), as if it were placed there. */
public class CropSticksRenderer implements BlockEntityRenderer<CropSticksBlockEntity, CropSticksRenderer.State> {
    public CropSticksRenderer(BlockEntityRendererProvider.Context context) {
    }

    public static class State extends BlockEntityRenderState {
        final MovingBlockRenderState crop = new MovingBlockRenderState();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(CropSticksBlockEntity sticks, State state, float partialTick, Vec3 cameraPos, ModelFeatureRenderer.@Nullable CrumblingOverlay crumbling) {
        BlockEntityRenderer.super.extractRenderState(sticks, state, partialTick, cameraPos, crumbling);
        state.crop.blockState = sticks.cropState();
        state.crop.blockPos = sticks.getBlockPos();
        state.crop.randomSeedPos = sticks.getBlockPos();
        // A guide scene's sticks aren't in the client's level: light and tint them from it all the same
        ClientLevel level = sticks.getLevel() instanceof ClientLevel own ? own : Minecraft.getInstance().level;
        if (level != null) {
            state.crop.biome = level.getBiome(sticks.getBlockPos());
            state.crop.cardinalLighting = level.cardinalLighting();
            state.crop.lightEngine = level.getLightEngine();
        }
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.crop.blockState == null || state.crop.blockState.getRenderShape() != RenderShape.MODEL || state.crop.lightEngine == null) return;
        collector.submitMovingBlock(poseStack, state.crop, 0);
    }
}
