package com.mowmaster.projectcookbook.Client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.mowmaster.projectcookbook.Smoking.SmokingHookBlockEntity;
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
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Draws the meat hanging on a smoking hook, under the hook's point. */
public class SmokingHookRenderer implements BlockEntityRenderer<SmokingHookBlockEntity, SmokingHookRenderer.State> {
    private final ItemModelResolver itemModelResolver;

    public SmokingHookRenderer(BlockEntityRendererProvider.Context context) {
        this.itemModelResolver = context.itemModelResolver();
    }

    public static class State extends BlockEntityRenderState {
        public final ItemStackRenderState item = new ItemStackRenderState();
        public float yRot;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(SmokingHookBlockEntity hook, State state, float partialTick, Vec3 cameraPosition, ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(hook, state, partialTick, cameraPosition, breakProgress);
        state.yRot = hook.getBlockState().getOptionalValue(BlockStateProperties.HORIZONTAL_FACING).map(direction -> direction.toYRot()).orElse(0.0F);
        if (hook.item().isEmpty()) {
            state.item.clear();
            return;
        }
        itemModelResolver.updateForTopItem(state.item, hook.item(), ItemDisplayContext.FIXED, hook.getLevel(), null, (int) hook.getBlockPos().asLong());
    }

    /** The meat hangs below the hook's block. */
    @Override
    public net.minecraft.world.phys.AABB getRenderBoundingBox(SmokingHookBlockEntity hook) {
        return new net.minecraft.world.phys.AABB(hook.getBlockPos()).expandTowards(0.0, -1.0, 0.0);
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.item.isEmpty()) return;
        poseStack.pushPose();
        poseStack.translate(0.5F, 0.08F, 0.5F);
        poseStack.rotateDegrees(Axis.YP, 180.0F - state.yRot);
        poseStack.scale(0.55F, 0.55F, 0.55F);
        state.item.submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
        poseStack.popPose();
    }
}
