package com.mowmaster.projectcookbook.Client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.mowmaster.projectcookbook.Cooking.CookingSlot;
import com.mowmaster.projectcookbook.Cooking.CookwareType;
import com.mowmaster.projectcookbook.Cooking.StoveBlockEntity;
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

/** Draws the pan or pot on top of a stove, and the food in it. */
public class StoveRenderer implements BlockEntityRenderer<StoveBlockEntity, StoveRenderer.State> {
    private static final int MAX_FOOD = 6;
    private static final float[][] PAN_SPOTS = {{-0.12F, -0.12F}, {0.12F, -0.12F}, {-0.12F, 0.12F}, {0.12F, 0.12F}};
    private static final float[][] POT_SPOTS = {{0.0F, 0.0F}, {-0.1F, -0.08F}, {0.1F, -0.08F}, {-0.1F, 0.08F}, {0.1F, 0.08F}, {0.0F, 0.1F}};

    private final ItemModelResolver itemModelResolver;

    public StoveRenderer(BlockEntityRendererProvider.Context context) {
        this.itemModelResolver = context.itemModelResolver();
    }

    public static class State extends BlockEntityRenderState {
        public final ItemStackRenderState cookware = new ItemStackRenderState();
        public final ItemStackRenderState[] food = new ItemStackRenderState[MAX_FOOD];
        public @Nullable CookwareType type;
        public int foodCount;

        public State() {
            for (int i = 0; i < MAX_FOOD; i++) food[i] = new ItemStackRenderState();
        }
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(StoveBlockEntity stove, State state, float partialTick, Vec3 cameraPosition, ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(stove, state, partialTick, cameraPosition, breakProgress);
        int seed = (int) stove.getBlockPos().asLong();
        state.type = stove.cookware();
        state.cookware.clear();
        for (ItemStackRenderState food : state.food) food.clear();
        state.foodCount = 0;
        if (stove.cookwareItem() == null) return;

        itemModelResolver.updateForTopItem(state.cookware, stove.cookwareItem().create(), ItemDisplayContext.NONE, stove.getLevel(), null, seed);
        if (state.type == CookwareType.PAN) {
            for (CookingSlot slot : stove.pan()) {
                if (state.foodCount >= CookwareType.PAN_SLOTS) break;
                // Shows the cooked look once it's done (burnt keeps the cooked look; the smoke says the rest)
                var shown = slot.ratio() >= 1.0F ? slot.result().create() : slot.input().create();
                itemModelResolver.updateForTopItem(state.food[state.foodCount], shown, ItemDisplayContext.FIXED, stove.getLevel(), null, seed + state.foodCount + 1);
                state.foodCount++;
            }
        } else if (state.type == CookwareType.POT) {
            if (stove.potServings() > 0 && stove.potResult() != null) {
                itemModelResolver.updateForTopItem(state.food[0], stove.potResult().create(), ItemDisplayContext.FIXED, stove.getLevel(), null, seed + 1);
                state.foodCount = 1;
            } else {
                for (var ingredient : stove.potIngredients()) {
                    if (state.foodCount >= MAX_FOOD) break;
                    itemModelResolver.updateForTopItem(state.food[state.foodCount], ingredient.create(), ItemDisplayContext.FIXED, stove.getLevel(), null, seed + state.foodCount + 1);
                    state.foodCount++;
                }
            }
        }
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.cookware.isEmpty()) return;
        poseStack.pushPose();
        // Item models are centred on the origin: lift by half a block to sit on the stove top
        poseStack.translate(0.5F, 1.5F, 0.5F);
        state.cookware.submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
        poseStack.popPose();

        boolean pan = state.type == CookwareType.PAN;
        for (int i = 0; i < state.foodCount; i++) {
            float[] spot = pan ? PAN_SPOTS[i] : POT_SPOTS[i];
            float scale = pan ? 0.3F : (state.foodCount == 1 && i == 0 ? 0.35F : 0.22F);
            poseStack.pushPose();
            poseStack.translate(0.5F + spot[0], 1.0F + (pan ? 1.6F : 4.5F) / 16.0F + i * 0.003F, 0.5F + spot[1]);
            poseStack.rotateDegrees(Axis.XP, 90.0F);
            poseStack.scale(scale, scale, scale);
            state.food[i].submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
            poseStack.popPose();
        }
    }
}
