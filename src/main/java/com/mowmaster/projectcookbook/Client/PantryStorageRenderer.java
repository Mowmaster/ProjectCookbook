package com.mowmaster.projectcookbook.Client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.mowmaster.projectcookbook.Pantry.PantryStorageBlockEntity;
import com.mowmaster.projectcookbook.Pantry.RackLayout;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Draws a storage canister's label on its front. */
public class PantryStorageRenderer implements BlockEntityRenderer<PantryStorageBlockEntity, PantryStorageRenderer.State> {
    public PantryStorageRenderer(BlockEntityRendererProvider.Context context) {
    }

    public static class State extends BlockEntityRenderState {
        public @Nullable Identifier label;
        public float yRot;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(PantryStorageBlockEntity storage, State state, float partialTick, Vec3 cameraPosition, ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(storage, state, partialTick, cameraPosition, breakProgress);
        state.label = PantryLabels.texture(storage.label(), storage.contents());
        state.yRot = RackLayout.yRotation(storage.getBlockState().getOptionalValue(BlockStateProperties.HORIZONTAL_FACING).orElse(Direction.NORTH));
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.label == null) return;
        poseStack.pushPose();
        poseStack.translate(0.5F, 0.0F, 0.5F);
        poseStack.rotateDegrees(Axis.YP, state.yRot);
        // On the canister's front (its model's north face, at z 3): turned so the card faces out (-z)
        poseStack.rotateDegrees(Axis.YP, 180.0F);
        PantryLabels.submit(poseStack, collector, state.lightCoords, state.label, -3.0F / 16.0F, 3.5F / 16.0F, 3.0F / 16.0F, 9.0F / 16.0F, 5.0F / 16.0F + 0.02F / 16.0F);
        poseStack.popPose();
    }
}
