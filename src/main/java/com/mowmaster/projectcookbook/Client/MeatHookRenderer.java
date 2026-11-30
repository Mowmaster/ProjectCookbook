package com.mowmaster.projectcookbook.Client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.mowmaster.projectcookbook.Butchery.MeatHookBlockEntity;
import com.mowmaster.projectcookbook.Registry.PCButchery;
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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Draws the carcass hanging below a meat hook: whole while bleeding and being skinned, skinned once it is. */
public class MeatHookRenderer implements BlockEntityRenderer<MeatHookBlockEntity, MeatHookRenderer.State> {
    private final ItemModelResolver itemModelResolver;

    public MeatHookRenderer(BlockEntityRendererProvider.Context context) {
        this.itemModelResolver = context.itemModelResolver();
    }

    public static class State extends BlockEntityRenderState {
        public final ItemStackRenderState carcass = new ItemStackRenderState();
        public float yRot;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(MeatHookBlockEntity hook, State state, float partialTick, Vec3 cameraPosition, ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(hook, state, partialTick, cameraPosition, breakProgress);
        state.yRot = hook.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING).toYRot();
        if (hook.carcass() == null) {
            state.carcass.clear();
            return;
        }
        ItemStack shown = hook.isSkinned() ? new ItemStack(PCButchery.SKINNED_CARCASS.get()) : hook.carcass().create();
        itemModelResolver.updateForTopItem(state.carcass, shown, ItemDisplayContext.FIXED, hook.getLevel(), null, (int) hook.getBlockPos().asLong());
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.carcass.isEmpty()) return;
        poseStack.pushPose();
        poseStack.translate(0.5F, 0.05F, 0.5F);
        poseStack.rotateDegrees(Axis.YP, 180.0F - state.yRot);
        poseStack.scale(1.1F, 1.1F, 1.1F);
        state.carcass.submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
        poseStack.popPose();
    }
}
