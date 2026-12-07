package com.mowmaster.projectcookbook.Client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Registry.PCDairy;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import com.mowmaster.projectcookbook.Dairy.ButterChurnBlock;
import com.mowmaster.projectcookbook.Dairy.ButterChurnBlockEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.BlockModelResolver;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Draws what's in a butter churn and its dasher. The cream (or the buttermilk left after churning) is a surface that
 * rises with how much is in, coloured for what it is; while it churns, pats of butter gather on it as the butter comes.
 * The dasher (the churn's dasher=true model, block/butter_churn_dasher) lifts up and down while it churns.
 */
public class ButterChurnRenderer implements BlockEntityRenderer<ButterChurnBlockEntity, ButterChurnRenderer.State> {
    /** How far the dasher rises at the top of a stroke, in blocks. */
    private static final float STROKE = 7.0F / 16.0F;
    private static final BlockDisplayContext DISPLAY = BlockDisplayContext.create();
    /** The inside of the barrel, in pixels: its floor, and how far each unit of cream raises the surface. */
    private static final float MIN = 3.0F, MAX = 13.0F, FLOOR = 2.0F, PER_UNIT = 2.4F;
    private static final Identifier LIQUID = Identifier.fromNamespaceAndPath(PCReferences.MODID, "textures/block/pot_liquid.png");
    private static final int SWEET_CREAM = 0xFFF8F1DC, CULTURED_CREAM = 0xFFF1E7C6, BUTTERMILK = 0xFFEDEBDD;
    /** Butter gathering on the cream: at most this many pats, floating on the surface. */
    private static final int MAX_PATS = 4;
    private static final ItemPile.Layout PATS = new ItemPile.Layout(4.5F, 11.5F, 4.5F, 11.5F, FLOOR, 2, 0.5F, 0.22F, 13.0F);

    private final BlockModelResolver blockModelResolver;

    private final ItemModelResolver itemModelResolver;

    public ButterChurnRenderer(BlockEntityRendererProvider.Context context) {
        this.blockModelResolver = context.blockModelResolver();
        this.itemModelResolver = context.itemModelResolver();
    }

    public static class State extends BlockEntityRenderState {
        public final BlockModelRenderState dasher = new BlockModelRenderState();
        public float lift;
        /** The surface, in pixels (0: empty), and its colour. */
        public float surface;
        public int color;
        public final ItemPile pats = new ItemPile(MAX_PATS);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(ButterChurnBlockEntity churn, State state, float partialTick, Vec3 cameraPosition, ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(churn, state, partialTick, cameraPosition, breakProgress);
        // The cream, or the buttermilk left
        int units = churn.units() > 0 ? churn.units() : churn.buttermilk();
        state.surface = units > 0 ? FLOOR + units * PER_UNIT : 0.0F;
        state.color = churn.units() > 0 ? (churn.cultured() ? CULTURED_CREAM : SWEET_CREAM) : BUTTERMILK;
        // Butter gathering as it churns
        state.pats.clear();
        if (churn.working() && state.surface > 0) {
            int pats = Math.round(churn.progress() * MAX_PATS);
            ItemStack butter = new ItemStack(churn.cultured() ? PCDairy.CULTURED_BUTTER.get() : PCDairy.BUTTER.get());
            state.pats.add(itemModelResolver, butter, pats, 0.6F + 0.4F * churn.progress(), PATS, state.surface, churn.getLevel(), churn.getBlockPos().asLong());
        }
        BlockState block = churn.getBlockState();
        if (!block.hasProperty(ButterChurnBlock.DASHER)) {
            state.dasher.clear();
            return;
        }
        blockModelResolver.update(state.dasher, block.setValue(ButterChurnBlock.DASHER, true), DISPLAY);
        state.lift = churn.dasherLift(partialTick);
    }

    /** The dasher's handle stands above the churn, higher still at the top of a stroke. */
    @Override
    public AABB getRenderBoundingBox(ButterChurnBlockEntity churn) {
        return new AABB(churn.getBlockPos()).expandTowards(0.0, 1.0, 0.0);
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.surface > 0) {
            float y = state.surface / 16.0F, lo = MIN / 16.0F, hi = MAX / 16.0F;
            int light = state.lightCoords, color = state.color;
            collector.submitCustomGeometry(poseStack, RenderTypes.entitySolid(LIQUID), (pose, consumer) -> {
                vertex(pose, consumer, light, color, lo, y, hi, 0, 1);
                vertex(pose, consumer, light, color, hi, y, hi, 1, 1);
                vertex(pose, consumer, light, color, hi, y, lo, 1, 0);
                vertex(pose, consumer, light, color, lo, y, lo, 0, 0);
            });
            state.pats.submit(poseStack, collector, state.lightCoords);
        }
        if (state.dasher.isEmpty()) return;
        poseStack.pushPose();
        poseStack.translate(0.0F, state.lift * STROKE, 0.0F);
        state.dasher.submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
        poseStack.popPose();
    }

    private static void vertex(PoseStack.Pose pose, VertexConsumer consumer, int light, int color, float x, float y, float z, float u, float v) {
        consumer.addVertex(pose, x, y, z).setColor(color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0, 1, 0);
    }
}
