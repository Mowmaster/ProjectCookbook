package com.mowmaster.projectcookbook.Client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.mowmaster.projectcookbook.Pantry.RackLayout;
import com.mowmaster.projectcookbook.Pantry.SpiceJarItem;
import com.mowmaster.projectcookbook.Pantry.SpiceRackBlockEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Draws the jars on a spice rack where they stand (RackLayout), labels to the front. */
public class SpiceRackRenderer implements BlockEntityRenderer<SpiceRackBlockEntity, SpiceRackRenderer.State> {
    private final ItemModelResolver itemModelResolver;

    public SpiceRackRenderer(BlockEntityRendererProvider.Context context) {
        this.itemModelResolver = context.itemModelResolver();
    }

    public static class State extends BlockEntityRenderState {
        public final ItemStackRenderState[] jars = new ItemStackRenderState[16];
        public final @Nullable Identifier[] labels = new Identifier[16];
        public final float[][] positions = new float[16][];
        public int count;
        public boolean large;
        public float yRot;

        public State() {
            for (int i = 0; i < jars.length; i++) jars[i] = new ItemStackRenderState();
        }
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(SpiceRackBlockEntity rack, State state, float partialTick, Vec3 cameraPosition, ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(rack, state, partialTick, cameraPosition, breakProgress);
        state.large = rack.large();
        state.yRot = RackLayout.yRotation(rack.getBlockState().getOptionalValue(BlockStateProperties.HORIZONTAL_FACING).orElse(Direction.NORTH));
        state.count = rack.slots();
        for (int slot = 0; slot < state.count; slot++) {
            ItemStack jar = rack.jar(slot);
            if (jar.isEmpty()) {
                state.jars[slot].clear();
                state.labels[slot] = null;
                continue;
            }
            itemModelResolver.updateForTopItem(state.jars[slot], jar, ItemDisplayContext.NONE, rack.getLevel(), null, (int) rack.getBlockPos().asLong() + slot);
            state.labels[slot] = PantryLabels.texture(SpiceJarItem.label(jar), SpiceJarItem.contents(jar));
            state.positions[slot] = RackLayout.position(state.large, slot);
        }
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        for (int slot = 0; slot < state.count; slot++) {
            if (state.jars[slot].isEmpty()) continue;
            float[] at = state.positions[slot];
            poseStack.pushPose();
            // Turn the rack's model space to the way it faces, then stand the jar on its spot
            poseStack.translate(0.5F, 0.0F, 0.5F);
            poseStack.rotateDegrees(Axis.YP, state.yRot);
            poseStack.translate(at[0] / 16.0F - 0.5F, at[1] / 16.0F + 0.5F, at[2] / 16.0F - 0.5F);
            // The jar's label side (its model's south) to the front (north)
            poseStack.rotateDegrees(Axis.YP, 180.0F);
            state.jars[slot].submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
            if (state.labels[slot] != null) {
                float half = state.large ? 2.4F : 1.3F, bottom = state.large ? 2.5F : 0.8F, top = state.large ? 7.3F : 3.4F;
                float front = (state.large ? 11.135F : 9.9F) + 0.02F;
                PantryLabels.submit(poseStack, collector, state.lightCoords, state.labels[slot],
                        -half / 16.0F, bottom / 16.0F - 0.5F, half / 16.0F, top / 16.0F - 0.5F, front / 16.0F - 0.5F);
            }
            poseStack.popPose();
        }
    }
}
