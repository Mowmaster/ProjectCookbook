package com.mowmaster.projectcookbook.Client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mowmaster.projectcookbook.Brewing.CrushingTubBlockEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Draws what's in a crushing tub: the crushed pile on the bottom, the fruit still to crush on top of it (one fewer for
 * each crushed), the one being crushed shrinking as it goes.
 */
public class CrushingTubRenderer implements BlockEntityRenderer<CrushingTubBlockEntity, CrushingTubRenderer.State> {
    /** Inside the tub (its walls are a pixel thick, its floor a pixel high). */
    static final ItemPile.Layout LAYOUT = new ItemPile.Layout(2.0F, 14.0F, 2.0F, 14.0F, 1.0F, 3, 0.7F, 0.3F, 7.5F);
    private static final int MAX_SHOWN = 32;

    private final ItemModelResolver itemModelResolver;

    public CrushingTubRenderer(BlockEntityRendererProvider.Context context) {
        this.itemModelResolver = context.itemModelResolver();
    }

    public static class State extends BlockEntityRenderState {
        public final ItemPile pile = new ItemPile(MAX_SHOWN);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(CrushingTubBlockEntity tub, State state, float partialTick, Vec3 cameraPosition, ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(tub, state, partialTick, cameraPosition, breakProgress);
        state.pile.clear();
        long seed = tub.getBlockPos().asLong();
        int crushed = Math.min(tub.crushed().getCount(), 16);
        state.pile.add(itemModelResolver, tub.crushed(), crushed, 1.0F, LAYOUT, LAYOUT.floor(), tub.getLevel(), seed);
        int fruit = tub.fruit().getCount();
        if (fruit > 1) state.pile.add(itemModelResolver, tub.fruit(), fruit - 1, 1.0F, LAYOUT, LAYOUT.floor(), tub.getLevel(), seed);
        // The one being crushed, squashed down as it's crushed
        if (fruit > 0) state.pile.add(itemModelResolver, tub.fruit(), 1, 1.0F - 0.5F * tub.progress(), LAYOUT, LAYOUT.floor(), tub.getLevel(), seed);
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        state.pile.submit(poseStack, collector, state.lightCoords);
    }
}
