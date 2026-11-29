package com.mowmaster.projectcookbook.Client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.mowmaster.projectcookbook.Plating.PlateBlock;
import com.mowmaster.projectcookbook.Plating.PlateBlockEntity;
import com.mowmaster.projectcookbook.Plating.PlateContents;
import com.mowmaster.projectcookbook.Plating.PlateEating;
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

/**
 * Draws the meal lying flat on a plate, shrinking with each bite, and the garnish beside it.
 */
public class PlateRenderer implements BlockEntityRenderer<PlateBlockEntity, PlateRenderer.State> {
    private final ItemModelResolver itemModelResolver;

    public PlateRenderer(BlockEntityRendererProvider.Context context) {
        this.itemModelResolver = context.itemModelResolver();
    }

    public static class State extends BlockEntityRenderState {
        public final ItemStackRenderState food = new ItemStackRenderState();
        public final ItemStackRenderState garnish = new ItemStackRenderState();
        public float surface;
        public float foodScale;
        public float rotation;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(PlateBlockEntity plate, State state, float partialTick, Vec3 cameraPosition, ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(plate, state, partialTick, cameraPosition, breakProgress);
        state.surface = plate.getBlockState().getBlock() instanceof PlateBlock block ? block.surfaceHeight() : 1.0F / 16.0F;
        // A fixed turn per position, so neighbouring plates don't all look the same
        int seed = (int) plate.getBlockPos().asLong();
        state.rotation = Math.floorMod(seed * 31, 360);

        PlateContents contents = plate.contents();
        if (contents == null) {
            state.food.clear();
            state.garnish.clear();
            return;
        }
        itemModelResolver.updateForTopItem(state.food, contents.foodStack(), ItemDisplayContext.FIXED, plate.getLevel(), null, seed);
        // Bites make the food smaller, never quite vanishing until the last one.
        state.foodScale = 0.55F * (0.45F + 0.55F * PlateEating.remaining(contents));
        if (contents.garnish().isPresent()) {
            itemModelResolver.updateForTopItem(state.garnish, contents.garnish().get().create(), ItemDisplayContext.FIXED, plate.getLevel(), null, seed + 1);
        } else {
            state.garnish.clear();
        }
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (!state.food.isEmpty()) {
            poseStack.pushPose();
            poseStack.translate(0.5F, state.surface + 0.02F, 0.5F);
            poseStack.rotateDegrees(Axis.YP, state.rotation);
            poseStack.rotateDegrees(Axis.XP, 90.0F);
            poseStack.scale(state.foodScale, state.foodScale, state.foodScale);
            state.food.submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
            poseStack.popPose();
        }
        if (!state.garnish.isEmpty()) {
            poseStack.pushPose();
            poseStack.translate(0.5F, state.surface + 0.03F, 0.5F);
            poseStack.rotateDegrees(Axis.YP, state.rotation);
            poseStack.translate(0.22F, 0.0F, 0.22F);
            poseStack.rotateDegrees(Axis.XP, 90.0F);
            poseStack.scale(0.22F, 0.22F, 0.22F);
            state.garnish.submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
            poseStack.popPose();
        }
    }
}
