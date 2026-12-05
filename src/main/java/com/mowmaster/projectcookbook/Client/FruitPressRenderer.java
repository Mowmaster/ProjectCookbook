package com.mowmaster.projectcookbook.Client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mowmaster.projectcookbook.Brewing.FruitPressBlockEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Draws the crushed fruit in a fruit press's basket, one fewer for each pressed. */
public class FruitPressRenderer implements BlockEntityRenderer<FruitPressBlockEntity, FruitPressRenderer.State> {
    /** Inside the basket, under the press plate. */
    private static final ItemPile.Layout LAYOUT = new ItemPile.Layout(4.0F, 12.0F, 4.0F, 12.0F, 2.0F, 2, 0.8F, 0.28F, 5.8F);

    private final ItemModelResolver itemModelResolver;

    public FruitPressRenderer(BlockEntityRendererProvider.Context context) {
        this.itemModelResolver = context.itemModelResolver();
    }

    public static class State extends BlockEntityRenderState {
        public final ItemPile pile = new ItemPile(FruitPressBlockEntity.MAX);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(FruitPressBlockEntity press, State state, float partialTick, Vec3 cameraPosition, ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(press, state, partialTick, cameraPosition, breakProgress);
        state.pile.clear();
        state.pile.add(itemModelResolver, press.crushed(), press.crushed().getCount(), 1.0F, LAYOUT, LAYOUT.floor(), press.getLevel(), press.getBlockPos().asLong());
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        state.pile.submit(poseStack, collector, state.lightCoords);
    }
}
