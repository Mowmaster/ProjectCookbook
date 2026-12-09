package com.mowmaster.projectcookbook.Client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.mowmaster.projectcookbook.Pantry.PantryContents;
import com.mowmaster.projectcookbook.Pantry.PantryIngredient;
import com.mowmaster.projectcookbook.Pantry.PantryItemEntity;
import com.mowmaster.projectcookbook.Pantry.PantryLabel;
import com.mowmaster.projectcookbook.Pantry.SpiceJarItem;
import com.mowmaster.projectcookbook.Registry.PCPantry;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * Draws a set-down spice jar or measuring tool: its item model at full size, standing on the entity's position and
 * facing whoever put it down; a labelled jar also gets its label (the spice's letter) on the side facing them.
 */
public class PantryItemEntityRenderer extends EntityRenderer<PantryItemEntity, PantryItemEntityRenderer.State> {
    private final ItemModelResolver itemModelResolver;

    public PantryItemEntityRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.itemModelResolver = context.getItemModelResolver();
        this.shadowRadius = 0.0F;
    }

    public static class State extends EntityRenderState {
        public final ItemStackRenderState item = new ItemStackRenderState();
        public float yRot;
        /** The label's texture (null: no label), and where it goes on the jar's front, in pixels. */
        public @Nullable Identifier label;
        public float labelHalfWidth, labelBottom, labelTop, labelFront;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(PantryItemEntity entity, State state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.yRot = entity.getYRot();
        ItemStack stack = entity.getItem();
        itemModelResolver.updateForNonLiving(state.item, stack, ItemDisplayContext.NONE, entity);
        state.label = null;
        PantryLabel label = SpiceJarItem.label(stack);
        if (label != null) {
            // The labelled spice's letter, or what's in it; a blank label until it has one
            PantryContents contents = SpiceJarItem.contents(stack);
            var item = label.filter().isPresent() ? label.filter() : contents.item();
            PantryIngredient ingredient = item.map(PantryIngredient::of).orElse(null);
            state.label = ingredient != null ? ingredient.labelTexture()
                    : Identifier.fromNamespaceAndPath(com.mowmaster.projectcookbook.PCReferences.MODID, "textures/item/cooking/label_blank.png");
            boolean large = stack.is(PCPantry.SPICE_JAR_LG.get());
            state.labelHalfWidth = large ? 2.4F : 1.3F;
            state.labelBottom = large ? 2.5F : 0.8F;
            state.labelTop = large ? 7.3F : 3.4F;
            state.labelFront = (large ? 11.135F : 9.9F) + 0.02F;
        }
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (!state.item.isEmpty()) {
            poseStack.pushPose();
            poseStack.rotateDegrees(Axis.YP, 180.0F - state.yRot);
            // Item models are centred on the origin; lift it so its base sits on the entity's position
            poseStack.translate(0.0F, 0.5F, 0.0F);
            state.item.submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
            if (state.label != null) {
                // On the model's south side (the one turned to face the placer), in model pixels from its centre
                float x0 = -state.labelHalfWidth / 16.0F, x1 = state.labelHalfWidth / 16.0F;
                float y0 = state.labelBottom / 16.0F - 0.5F, y1 = state.labelTop / 16.0F - 0.5F;
                float z = state.labelFront / 16.0F - 0.5F;
                int light = state.lightCoords;
                collector.submitCustomGeometry(poseStack, RenderTypes.entityCutout(state.label), (pose, consumer) -> {
                    vertex(pose, consumer, light, x0, y0, z, 0, 1);
                    vertex(pose, consumer, light, x1, y0, z, 1, 1);
                    vertex(pose, consumer, light, x1, y1, z, 1, 0);
                    vertex(pose, consumer, light, x0, y1, z, 0, 0);
                });
            }
            poseStack.popPose();
        }
        super.submit(state, poseStack, collector, camera);
    }

    private static void vertex(PoseStack.Pose pose, VertexConsumer consumer, int light, float x, float y, float z, float u, float v) {
        consumer.addVertex(pose, x, y, z).setColor(0xFFFFFFFF).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0, 0, 1);
    }
}
