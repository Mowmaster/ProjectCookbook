package com.mowmaster.projectcookbook.Client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mowmaster.projectcookbook.Arborist.ChoppingBlockBlockEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Draws the log standing on a chopping block, ready to split. */
public class ChoppingBlockRenderer implements BlockEntityRenderer<ChoppingBlockBlockEntity, ChoppingBlockRenderer.State> {
    private final ItemModelResolver itemModelResolver;

    public ChoppingBlockRenderer(BlockEntityRendererProvider.Context context) {
        this.itemModelResolver = context.itemModelResolver();
    }

    public static class State extends BlockEntityRenderState {
        public final ItemStackRenderState log = new ItemStackRenderState();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(ChoppingBlockBlockEntity block, State state, float partialTick, Vec3 cameraPosition, ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(block, state, partialTick, cameraPosition, breakProgress);
        if (block.logs().isEmpty()) {
            state.log.clear();
            return;
        }
        itemModelResolver.updateForTopItem(state.log, block.logs(), ItemDisplayContext.FIXED, block.getLevel(), null, (int) block.getBlockPos().asLong());
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.log.isEmpty()) return;
        poseStack.pushPose();
        // Full size in the "fixed" display is half a block: centred a quarter block up, it stands on the stump's top
        poseStack.translate(0.5F, 10.0F / 16.0F + 0.25F, 0.5F);
        state.log.submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
        poseStack.popPose();
    }
}
