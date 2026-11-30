package com.mowmaster.projectcookbook.Client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.mowmaster.projectcookbook.Plating.PlateContents;
import com.mowmaster.projectcookbook.Plating.PlateEating;
import com.mowmaster.projectcookbook.Plating.PlateEntity;
import com.mowmaster.projectcookbook.Plating.Serving;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;

/**
 * Draws a set-down plate (its item model, clean or messy) and the meal on it: each food lying flat in its own spot,
 * shrinking with each bite and gone once eaten, and the garnish at the edge.
 */
public class PlateEntityRenderer extends EntityRenderer<PlateEntity, PlateEntityRenderer.State> {
    private static final int MAX = PlateContents.MAX_SERVINGS;
    /** Spots on the plate (x, z offsets from the centre) for 1 to 4 foods. */
    private static final float[][][] LAYOUTS = {
            {{0.0F, 0.0F}},
            {{-0.14F, 0.0F}, {0.14F, 0.0F}},
            {{0.0F, -0.14F}, {-0.14F, 0.11F}, {0.14F, 0.11F}},
            {{-0.13F, -0.13F}, {0.13F, -0.13F}, {-0.13F, 0.13F}, {0.13F, 0.13F}}
    };

    private final ItemModelResolver itemModelResolver;

    public PlateEntityRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.itemModelResolver = context.getItemModelResolver();
        this.shadowRadius = 0.0F;
    }

    public static class State extends EntityRenderState {
        public final ItemStackRenderState plate = new ItemStackRenderState();
        public final ItemStackRenderState[] foods = new ItemStackRenderState[MAX];
        public final float[] scales = new float[MAX];
        public final float[] offsetX = new float[MAX];
        public final float[] offsetZ = new float[MAX];
        public final ItemStackRenderState garnish = new ItemStackRenderState();
        public float surface;
        public float yRot;

        public State() {
            for (int i = 0; i < MAX; i++) foods[i] = new ItemStackRenderState();
        }
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(PlateEntity entity, State state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.surface = entity.surfaceHeight();
        state.yRot = entity.getYRot();
        // The plate itself, drawn with its block-style model (NONE: no item display transform)
        itemModelResolver.updateForNonLiving(state.plate, entity.getPlate(), ItemDisplayContext.NONE, entity);

        for (ItemStackRenderState food : state.foods) food.clear();
        state.garnish.clear();
        PlateContents contents = entity.contents();
        if (contents == null) return;

        int count = Math.min(contents.servings().size(), MAX);
        float baseScale = count == 1 ? 0.55F : 0.36F;
        for (int i = 0; i < count; i++) {
            Serving serving = contents.servings().get(i);
            if (serving.isFinished()) continue;
            itemModelResolver.updateForNonLiving(state.foods[i], serving.foodStack(), ItemDisplayContext.FIXED, entity);
            // Bites make the food smaller, never quite vanishing until the last one.
            state.scales[i] = baseScale * (0.45F + 0.55F * PlateEating.remaining(serving));
            state.offsetX[i] = LAYOUTS[count - 1][i][0];
            state.offsetZ[i] = LAYOUTS[count - 1][i][1];
        }
        if (contents.garnish().isPresent()) {
            itemModelResolver.updateForNonLiving(state.garnish, contents.garnish().get().create(), ItemDisplayContext.FIXED, entity);
        }
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        poseStack.pushPose();
        poseStack.rotateDegrees(Axis.YP, 180.0F - state.yRot);

        if (!state.plate.isEmpty()) {
            poseStack.pushPose();
            // Item models are centred on the origin; lift it so the plate's base sits on the entity's position.
            poseStack.translate(0.0F, 0.5F, 0.0F);
            state.plate.submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
            poseStack.popPose();
        }

        for (int i = 0; i < MAX; i++) {
            if (state.foods[i].isEmpty()) continue;
            poseStack.pushPose();
            poseStack.translate(state.offsetX[i], state.surface + 0.02F + i * 0.004F, state.offsetZ[i]);
            poseStack.rotateDegrees(Axis.XP, 90.0F);
            poseStack.scale(state.scales[i], state.scales[i], state.scales[i]);
            state.foods[i].submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
            poseStack.popPose();
        }

        if (!state.garnish.isEmpty()) {
            poseStack.pushPose();
            poseStack.rotateDegrees(Axis.YP, 45.0F);
            poseStack.translate(0.0F, state.surface + 0.04F, 0.3F);
            poseStack.rotateDegrees(Axis.XP, 90.0F);
            poseStack.scale(0.2F, 0.2F, 0.2F);
            state.garnish.submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
            poseStack.popPose();
        }

        poseStack.popPose();
        super.submit(state, poseStack, collector, camera);
    }
}
