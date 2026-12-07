package com.mowmaster.projectcookbook.Client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mowmaster.projectcookbook.Arborist.WoodChipsItem;
import com.mowmaster.projectcookbook.Registry.PCArborist;
import com.mowmaster.projectcookbook.Smoking.SmokerBoxBlockEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Draws the wood chips in a smoker box: a piece for every few chips, of each wood. */
public class SmokerBoxRenderer implements BlockEntityRenderer<SmokerBoxBlockEntity, SmokerBoxRenderer.State> {
    private static final int MAX_PIECES = 8;
    private static final ItemPile.Layout LAYOUT = new ItemPile.Layout(4.5F, 11.5F, 4.5F, 11.5F, 1.0F, 2, 0.6F, 0.25F, 4.5F);

    private final ItemModelResolver itemModelResolver;

    public SmokerBoxRenderer(BlockEntityRendererProvider.Context context) {
        this.itemModelResolver = context.itemModelResolver();
    }

    public static class State extends BlockEntityRenderState {
        public final ItemPile pile = new ItemPile(MAX_PIECES);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(SmokerBoxBlockEntity box, State state, float partialTick, Vec3 cameraPosition, ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(box, state, partialTick, cameraPosition, breakProgress);
        state.pile.clear();
        long seed = box.getBlockPos().asLong();
        for (var entry : box.woods().entrySet()) {
            int pieces = Math.max(1, (entry.getValue() + 1) / 2);
            state.pile.add(itemModelResolver, WoodChipsItem.of(PCArborist.WOOD_CHIPS.get(), entry.getKey(), 1), pieces, 1.0F, LAYOUT, LAYOUT.floor(), box.getLevel(), seed);
        }
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        state.pile.submit(poseStack, collector, state.lightCoords);
    }
}
