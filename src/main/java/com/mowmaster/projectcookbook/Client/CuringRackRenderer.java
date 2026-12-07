package com.mowmaster.projectcookbook.Client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.mowmaster.projectcookbook.Butchery.CuringRackBlockEntity;
import com.mowmaster.projectcookbook.Butchery.CuringSlot;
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

/** Draws the pieces hanging on a curing rack in a row: raw while curing, the cured food once done. */
public class CuringRackRenderer implements BlockEntityRenderer<CuringRackBlockEntity, CuringRackRenderer.State> {
    private static final int SLOTS = CuringRackBlockEntity.SLOTS;

    private final ItemModelResolver itemModelResolver;

    public CuringRackRenderer(BlockEntityRendererProvider.Context context) {
        this.itemModelResolver = context.itemModelResolver();
    }

    public static class State extends BlockEntityRenderState {
        public final ItemStackRenderState[] pieces = new ItemStackRenderState[SLOTS];
        public float yRot;

        public State() {
            for (int i = 0; i < SLOTS; i++) pieces[i] = new ItemStackRenderState();
        }
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(CuringRackBlockEntity rack, State state, float partialTick, Vec3 cameraPosition, ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(rack, state, partialTick, cameraPosition, breakProgress);
        state.yRot = rack.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING).toYRot();
        for (ItemStackRenderState piece : state.pieces) piece.clear();
        int seed = (int) rack.getBlockPos().asLong();
        for (int i = 0; i < Math.min(rack.slots().size(), SLOTS); i++) {
            CuringSlot slot = rack.slots().get(i);
            itemModelResolver.updateForTopItem(state.pieces[i], slot.isDone() ? slot.result().create() : slot.input().create(), ItemDisplayContext.FIXED, rack.getLevel(), null, seed + i);
        }
        // Meat being smoked hangs after the curing pieces
        for (int i = 0; i < rack.smoking().size() && rack.slots().size() + i < SLOTS; i++) {
            int index = rack.slots().size() + i;
            itemModelResolver.updateForTopItem(state.pieces[index], rack.smoking().get(i), ItemDisplayContext.FIXED, rack.getLevel(), null, seed + index);
        }
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        for (int i = 0; i < SLOTS; i++) {
            if (state.pieces[i].isEmpty()) continue;
            poseStack.pushPose();
            poseStack.translate(0.5F, 0.6F, 0.5F);
            poseStack.rotateDegrees(Axis.YP, 180.0F - state.yRot);
            poseStack.translate(-0.3F + i * 0.2F, 0.0F, 0.0F);
            poseStack.scale(0.4F, 0.4F, 0.4F);
            state.pieces[i].submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
            poseStack.popPose();
        }
    }
}
