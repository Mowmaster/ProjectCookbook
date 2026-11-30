package com.mowmaster.projectcookbook.Client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.mowmaster.projectcookbook.Plating.PlateBlock;
import com.mowmaster.projectcookbook.Plating.PlateBlockEntity;
import com.mowmaster.projectcookbook.Plating.PlateContents;
import com.mowmaster.projectcookbook.Plating.PlateEating;
import com.mowmaster.projectcookbook.Plating.Serving;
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
 * Draws the meal lying flat on a plate: each food in its own spot, shrinking with each bite and gone once eaten,
 * and the garnish at the edge.
 */
public class PlateRenderer implements BlockEntityRenderer<PlateBlockEntity, PlateRenderer.State> {
    private static final int MAX = PlateContents.MAX_SERVINGS;
    /** Spots on the plate (x, z offsets from the centre) for 1 to 4 foods. */
    private static final float[][][] LAYOUTS = {
            {{0.0F, 0.0F}},
            {{-0.14F, 0.0F}, {0.14F, 0.0F}},
            {{0.0F, -0.14F}, {-0.14F, 0.11F}, {0.14F, 0.11F}},
            {{-0.13F, -0.13F}, {0.13F, -0.13F}, {-0.13F, 0.13F}, {0.13F, 0.13F}}
    };

    private final ItemModelResolver itemModelResolver;

    public PlateRenderer(BlockEntityRendererProvider.Context context) {
        this.itemModelResolver = context.itemModelResolver();
    }

    public static class State extends BlockEntityRenderState {
        public final ItemStackRenderState[] foods = new ItemStackRenderState[MAX];
        public final float[] scales = new float[MAX];
        public final float[] offsetX = new float[MAX];
        public final float[] offsetZ = new float[MAX];
        public final ItemStackRenderState garnish = new ItemStackRenderState();
        public float surface;
        public float rotation;

        public State() {
            for (int i = 0; i < MAX; i++) foods[i] = new ItemStackRenderState();
        }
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

        for (ItemStackRenderState food : state.foods) food.clear();
        state.garnish.clear();
        PlateContents contents = plate.contents();
        if (contents == null) return;

        int count = Math.min(contents.servings().size(), MAX);
        float baseScale = count == 1 ? 0.55F : 0.36F;
        for (int i = 0; i < count; i++) {
            Serving serving = contents.servings().get(i);
            if (serving.isFinished()) continue;
            itemModelResolver.updateForTopItem(state.foods[i], serving.foodStack(), ItemDisplayContext.FIXED, plate.getLevel(), null, seed + i);
            // Bites make the food smaller, never quite vanishing until the last one.
            state.scales[i] = baseScale * (0.45F + 0.55F * PlateEating.remaining(serving));
            state.offsetX[i] = LAYOUTS[count - 1][i][0];
            state.offsetZ[i] = LAYOUTS[count - 1][i][1];
        }
        if (contents.garnish().isPresent()) {
            itemModelResolver.updateForTopItem(state.garnish, contents.garnish().get().create(), ItemDisplayContext.FIXED, plate.getLevel(), null, seed + MAX);
        }
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        for (int i = 0; i < MAX; i++) {
            if (state.foods[i].isEmpty()) continue;
            poseStack.pushPose();
            poseStack.translate(0.5F, state.surface + 0.02F + i * 0.004F, 0.5F);
            poseStack.rotateDegrees(Axis.YP, state.rotation);
            poseStack.translate(state.offsetX[i], 0.0F, state.offsetZ[i]);
            poseStack.rotateDegrees(Axis.XP, 90.0F);
            poseStack.scale(state.scales[i], state.scales[i], state.scales[i]);
            state.foods[i].submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
            poseStack.popPose();
        }
        if (!state.garnish.isEmpty()) {
            poseStack.pushPose();
            poseStack.translate(0.5F, state.surface + 0.04F, 0.5F);
            poseStack.rotateDegrees(Axis.YP, state.rotation + 45.0F);
            poseStack.translate(0.0F, 0.0F, 0.3F);
            poseStack.rotateDegrees(Axis.XP, 90.0F);
            poseStack.scale(0.2F, 0.2F, 0.2F);
            state.garnish.submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
            poseStack.popPose();
        }
    }
}
