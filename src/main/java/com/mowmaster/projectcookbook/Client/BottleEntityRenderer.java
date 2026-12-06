package com.mowmaster.projectcookbook.Client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.mowmaster.projectcookbook.Brewing.BottleEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;

/** Draws a set-down bottle: its item model at full size (no display transform), standing on the entity's position, facing whoever put it down. */
public class BottleEntityRenderer extends EntityRenderer<BottleEntity, BottleEntityRenderer.State> {
    private final ItemModelResolver itemModelResolver;

    public BottleEntityRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.itemModelResolver = context.getItemModelResolver();
        this.shadowRadius = 0.0F;
    }

    public static class State extends EntityRenderState {
        public final ItemStackRenderState bottle = new ItemStackRenderState();
        public float yRot;
        /** Our bottles are drawn at full size with their 3D models; a plain glass bottle as a dropped item would be. */
        public boolean modelled;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(BottleEntity entity, State state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.yRot = entity.getYRot();
        net.minecraft.world.item.Item item = entity.getBottle().getItem();
        state.modelled = item instanceof com.mowmaster.projectcookbook.Brewing.DrinkItem || item instanceof com.mowmaster.projectcookbook.Brewing.EmptyBottleItem
                || item instanceof com.mowmaster.projectcookbook.Brewing.GlassItem;
        itemModelResolver.updateForNonLiving(state.bottle, entity.getBottle(), state.modelled ? ItemDisplayContext.NONE : ItemDisplayContext.GROUND, entity);
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (!state.bottle.isEmpty()) {
            poseStack.pushPose();
            poseStack.rotateDegrees(Axis.YP, 180.0F - state.yRot);
            // Item models are centred on the origin; lift it so the bottle's base sits on the entity's position
            poseStack.translate(0.0F, state.modelled ? 0.5F : 0.125F, 0.0F);
            state.bottle.submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
            poseStack.popPose();
        }
        super.submit(state, poseStack, collector, camera);
    }
}
