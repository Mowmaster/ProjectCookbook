package com.mowmaster.projectcookbook.Client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mowmaster.projectcookbook.Brewing.FermentingJarBlock;
import com.mowmaster.projectcookbook.Brewing.FermentingJarBlockEntity;
import com.mowmaster.projectcookbook.Brewing.FruitIntensity;
import com.mowmaster.projectcookbook.Registry.PCBrewing;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Draws what's floating in a glass fermenting jar: steeping wheat turning into malt as it sprouts, and fruit slowly
 * going into the brew (fewer and smaller over the days it takes to give up its flavour).
 */
public class FermentingJarRenderer implements BlockEntityRenderer<FermentingJarBlockEntity, FermentingJarRenderer.State> {
    /** Inside the jar; items float on the liquid (its top is 1 + 1.25 per fill level, in pixels), under the lid. */
    private static final ItemPile.Layout LAYOUT = new ItemPile.Layout(4.5F, 11.5F, 4.5F, 11.5F, 1.0F, 3, 0.5F, 0.22F, 10.6F);

    private final ItemModelResolver itemModelResolver;

    public FermentingJarRenderer(BlockEntityRendererProvider.Context context) {
        this.itemModelResolver = context.itemModelResolver();
    }

    public static class State extends BlockEntityRenderState {
        public final ItemPile pile = new ItemPile(FermentingJarBlockEntity.MAX_MALT);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(FermentingJarBlockEntity jar, State state, float partialTick, Vec3 cameraPosition, ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(jar, state, partialTick, cameraPosition, breakProgress);
        state.pile.clear();
        if (jar.isClay()) return;
        BlockState block = jar.getBlockState();
        int level = block.hasProperty(FermentingJarBlock.LEVEL) ? block.getValue(FermentingJarBlock.LEVEL) : 0;
        float surface = level > 0 ? 1.0F + level * 1.25F : LAYOUT.floor();
        long seed = jar.getBlockPos().asLong();
        if (jar.stage() == FermentingJarBlockEntity.Stage.MALTING) {
            // Wheat sprouting into malt
            int grain = jar.maltGrain();
            float sprouted = Mth.clamp(jar.maltDays() / FermentingJarBlockEntity.MALT_DAYS, 0.0F, 1.0F);
            int malt = Math.round(grain * sprouted);
            state.pile.add(itemModelResolver, new ItemStack(PCBrewing.MALT.get()), malt, 1.0F, LAYOUT, surface, jar.getLevel(), seed);
            state.pile.add(itemModelResolver, new ItemStack(net.minecraft.world.item.Items.WHEAT), grain - malt, 1.0F, LAYOUT, surface, jar.getLevel(), seed);
        } else if (jar.stage() == FermentingJarBlockEntity.Stage.FISH && jar.fish() != null) {
            // Fish: whole in brine (until taken out), or giving itself up into sauce
            com.mowmaster.projectcookbook.Fermenting.FishBatch fish = jar.fish();
            long now = jar.now();
            float left = fish.fishLeft(now);
            for (var entry : fish.fish().entrySet()) {
                int count = (int) Math.ceil(entry.getValue() * left);
                state.pile.add(itemModelResolver, new ItemStack(BuiltInRegistries.ITEM.getValue(entry.getKey())), count, 0.5F + 0.5F * left, LAYOUT, surface, jar.getLevel(), seed);
            }
        } else if (jar.stage() == FermentingJarBlockEntity.Stage.PICKLE && jar.pickles() != null) {
            // Vegetables in vinegar or brine, until they're taken out
            java.util.Map<net.minecraft.resources.Identifier, Integer> counts = new java.util.LinkedHashMap<>();
            for (net.minecraft.resources.Identifier id : jar.pickles().left()) counts.merge(id, 1, Integer::sum);
            for (var entry : counts.entrySet()) {
                state.pile.add(itemModelResolver, new ItemStack(BuiltInRegistries.ITEM.getValue(entry.getKey())), entry.getValue(), 1.0F, LAYOUT, surface, jar.getLevel(), seed);
            }
        } else if (jar.stage() == FermentingJarBlockEntity.Stage.FRUIT && jar.fruitItem() != null) {
            // Fruit giving itself up to the brew
            float gone = Mth.clamp(jar.fruitDays() / FruitIntensity.FULL_DAYS, 0.0F, 1.0F);
            int left = (int) Math.ceil(jar.fruitCount() * (1.0F - gone));
            ItemStack fruit = new ItemStack(BuiltInRegistries.ITEM.getValue(jar.fruitItem()));
            state.pile.add(itemModelResolver, fruit, left, 1.0F - 0.6F * gone, LAYOUT, surface, jar.getLevel(), seed);
        }
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        state.pile.submit(poseStack, collector, state.lightCoords);
    }
}
