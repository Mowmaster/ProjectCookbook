package com.mowmaster.projectcookbook.Client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mowmaster.projectcookbook.Dairy.ButterChurnBlock;
import com.mowmaster.projectcookbook.Dairy.ButterChurnBlockEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.BlockModelResolver;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Draws a butter churn's dasher (the churn's dasher=true model, block/butter_churn_dasher), lifting it up and down
 * while it churns.
 */
public class ButterChurnRenderer implements BlockEntityRenderer<ButterChurnBlockEntity, ButterChurnRenderer.State> {
    /** How far the dasher rises at the top of a stroke, in blocks. */
    private static final float STROKE = 7.0F / 16.0F;
    private static final BlockDisplayContext DISPLAY = BlockDisplayContext.create();

    private final BlockModelResolver blockModelResolver;

    public ButterChurnRenderer(BlockEntityRendererProvider.Context context) {
        this.blockModelResolver = context.blockModelResolver();
    }

    public static class State extends BlockEntityRenderState {
        public final BlockModelRenderState dasher = new BlockModelRenderState();
        public float lift;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(ButterChurnBlockEntity churn, State state, float partialTick, Vec3 cameraPosition, ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(churn, state, partialTick, cameraPosition, breakProgress);
        BlockState block = churn.getBlockState();
        if (!block.hasProperty(ButterChurnBlock.DASHER)) {
            state.dasher.clear();
            return;
        }
        blockModelResolver.update(state.dasher, block.setValue(ButterChurnBlock.DASHER, true), DISPLAY);
        state.lift = churn.dasherLift(partialTick);
    }

    /** The dasher's handle stands above the churn, higher still at the top of a stroke. */
    @Override
    public AABB getRenderBoundingBox(ButterChurnBlockEntity churn) {
        return new AABB(churn.getBlockPos()).expandTowards(0.0, 1.0, 0.0);
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.dasher.isEmpty()) return;
        poseStack.pushPose();
        poseStack.translate(0.0F, state.lift * STROKE, 0.0F);
        state.dasher.submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
        poseStack.popPose();
    }
}
