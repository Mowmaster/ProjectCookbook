package com.mowmaster.projectcookbook.Client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.mowmaster.projectcookbook.Plating.ServingDishBlockEntity;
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

/** Draws the dish in a serving dish, getting smaller as portions are served. */
public class ServingDishRenderer implements BlockEntityRenderer<ServingDishBlockEntity, ServingDishRenderer.State> {
    private final ItemModelResolver itemModelResolver;

    public ServingDishRenderer(BlockEntityRendererProvider.Context context) {
        this.itemModelResolver = context.itemModelResolver();
    }

    public static class State extends BlockEntityRenderState {
        public final ItemStackRenderState dish = new ItemStackRenderState();
        public float scale;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(ServingDishBlockEntity servingDish, State state, float partialTick, Vec3 cameraPosition, ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(servingDish, state, partialTick, cameraPosition, breakProgress);
        if (servingDish.dish() == null) {
            state.dish.clear();
            return;
        }
        itemModelResolver.updateForTopItem(state.dish, servingDish.dish().create(), ItemDisplayContext.FIXED, servingDish.getLevel(), null, (int) servingDish.getBlockPos().asLong());
        float left = (float) servingDish.portionsLeft() / Math.max(1, servingDish.totalPortions());
        state.scale = 0.8F * (0.4F + 0.6F * left);
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.dish.isEmpty()) return;
        poseStack.pushPose();
        poseStack.translate(0.5F, 1.5F / 16.0F + 0.02F, 0.5F);
        poseStack.rotateDegrees(Axis.XP, 90.0F);
        poseStack.scale(state.scale, state.scale, state.scale);
        state.dish.submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
        poseStack.popPose();
    }
}
