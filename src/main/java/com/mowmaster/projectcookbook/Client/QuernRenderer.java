package com.mowmaster.projectcookbook.Client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.mowmaster.projectcookbook.Milling.QuernBlock;
import com.mowmaster.projectcookbook.Milling.QuernBlockEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.BlockModelResolver;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A quern's moving parts (the base is the block model, block/quern_base): the top and its handle (the quern's top=true
 * model, block/quern_top), turning one full turn about the block's middle while it grinds, and what's in the hole,
 * lying in the middle of the top (it turns with it).
 */
public class QuernRenderer implements BlockEntityRenderer<QuernBlockEntity, QuernRenderer.State> {
    private static final float ITEM_SCALE = 0.3F;
    private static final BlockDisplayContext DISPLAY = BlockDisplayContext.create();

    private final BlockModelResolver blockModelResolver;
    private final ItemModelResolver itemModelResolver;

    public QuernRenderer(BlockEntityRendererProvider.Context context) {
        this.blockModelResolver = context.blockModelResolver();
        this.itemModelResolver = context.itemModelResolver();
    }

    public static class State extends BlockEntityRenderState {
        public final BlockModelRenderState top = new BlockModelRenderState();
        public final ItemStackRenderState input = new ItemStackRenderState();
        public float angle;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(QuernBlockEntity quern, State state, float partialTick, Vec3 cameraPosition, ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(quern, state, partialTick, cameraPosition, breakProgress);
        itemModelResolver.updateForTopItem(state.input, quern.getInput(), ItemDisplayContext.FIXED, quern.getLevel(), null, 0);
        state.angle = quern.angle(partialTick);
        BlockState block = quern.getBlockState();
        if (block.hasProperty(QuernBlock.TOP)) blockModelResolver.update(state.top, block.setValue(QuernBlock.TOP, true), DISPLAY);
        else state.top.clear();
    }

    /** The handle stands above the block. */
    @Override
    public AABB getRenderBoundingBox(QuernBlockEntity quern) {
        return new AABB(quern.getBlockPos()).expandTowards(0.0, 0.25, 0.0);
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        // Everything turns about the block's middle; clockwise seen from above is a negative angle about up
        poseStack.pushPose();
        poseStack.translate(0.5, 0, 0.5);
        poseStack.rotateDegrees(Axis.YP, -state.angle);
        poseStack.translate(-0.5, 0, -0.5);
        if (!state.top.isEmpty()) state.top.submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
        // What's in the hole: lying flat a little below the top's surface
        if (!state.input.isEmpty()) {
            poseStack.translate(0.5, 14.2 / 16, 0.5);
            poseStack.rotateDegrees(Axis.XP, 90.0F);
            poseStack.scale(ITEM_SCALE, ITEM_SCALE, ITEM_SCALE);
            state.input.submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
        }
        poseStack.popPose();
    }
}
