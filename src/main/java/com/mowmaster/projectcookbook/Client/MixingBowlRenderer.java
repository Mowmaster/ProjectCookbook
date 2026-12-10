package com.mowmaster.projectcookbook.Client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.mowmaster.projectcookbook.Cooking.MixingBowlBlockEntity;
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
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.List;

/** What's in a mixing bowl: its ingredients lying in it, a little turned each, more of them as more go in (up to MAX). */
public class MixingBowlRenderer implements BlockEntityRenderer<MixingBowlBlockEntity, MixingBowlRenderer.State> {
    private static final int MAX = 6;
    private static final float[][] SPOTS = {{0.0F, 0.0F}, {-0.08F, -0.07F}, {0.08F, -0.06F}, {-0.07F, 0.08F}, {0.08F, 0.07F}, {0.0F, 0.1F}};

    private final ItemModelResolver itemModelResolver;

    public MixingBowlRenderer(BlockEntityRendererProvider.Context context) {
        this.itemModelResolver = context.itemModelResolver();
    }

    public static class State extends BlockEntityRenderState {
        public final ItemStackRenderState[] items = new ItemStackRenderState[MAX];
        public int count;

        public State() {
            for (int i = 0; i < MAX; i++) items[i] = new ItemStackRenderState();
        }
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(MixingBowlBlockEntity bowl, State state, float partialTick, Vec3 cameraPosition, ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(bowl, state, partialTick, cameraPosition, breakProgress);
        List<ItemStackTemplate> ingredients = bowl.ingredients();
        state.count = Math.min(MAX, ingredients.size());
        // The most recent ones on top
        int first = ingredients.size() - state.count;
        for (int i = 0; i < state.count; i++) {
            itemModelResolver.updateForTopItem(state.items[i], ingredients.get(first + i).create(), ItemDisplayContext.FIXED, bowl.getLevel(), null, (int) bowl.getBlockPos().asLong() + i);
        }
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        for (int i = 0; i < state.count; i++) {
            if (state.items[i].isEmpty()) continue;
            poseStack.pushPose();
            poseStack.translate(0.5F + SPOTS[i][0], 1.5F / 16.0F + i * 0.004F, 0.5F + SPOTS[i][1]);
            poseStack.rotateDegrees(Axis.XP, 90.0F);
            poseStack.rotateDegrees(Axis.ZP, i * 47.0F);
            poseStack.scale(0.28F, 0.28F, 0.28F);
            state.items[i].submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
            poseStack.popPose();
        }
    }
}
