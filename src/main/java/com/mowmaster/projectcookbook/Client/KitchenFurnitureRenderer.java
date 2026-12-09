package com.mowmaster.projectcookbook.Client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.mowmaster.projectcookbook.Pantry.KitchenFurnitureBlockEntity;
import com.mowmaster.projectcookbook.Pantry.MeasuringToolItem;
import com.mowmaster.projectcookbook.Pantry.PantryStorageItem;
import com.mowmaster.projectcookbook.Pantry.RackLayout;
import com.mowmaster.projectcookbook.Pantry.SpiceJarItem;
import com.mowmaster.projectcookbook.Registry.PCPantry;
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
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * Draws what's kept in a cabinet or counter, in its spaces: jars, measuring tools and canisters as they stand (canisters
 * and large jars smaller to fit), anything else (a pan, a pot) at the size it lies on the ground. A stack shows as a
 * pile: two of it, or three for a big stack (standing things side by side, lying things on top of each other).
 */
public class KitchenFurnitureRenderer implements BlockEntityRenderer<KitchenFurnitureBlockEntity, KitchenFurnitureRenderer.State> {
    /** Space centres in model pixels (x, y): a cabinet's 4 on two shelves, a counter's 2 on its floor. */
    private static final float[][] CABINET = {{5, 1}, {11, 1}, {5, 8}, {11, 8}};
    private static final float[][] COUNTER = {{5, 1}, {11, 1}};
    private static final int MAX = 8;

    private final ItemModelResolver itemModelResolver;

    public KitchenFurnitureRenderer(BlockEntityRendererProvider.Context context) {
        this.itemModelResolver = context.itemModelResolver();
    }

    public static class State extends BlockEntityRenderState {
        public final ItemStackRenderState[] items = new ItemStackRenderState[MAX];
        public final float[][] at = new float[MAX][3];
        public final float[] scale = new float[MAX];
        public final boolean[] standing = new boolean[MAX];
        public final int[] copies = new int[MAX];
        public int count;
        public float yRot;

        public State() {
            for (int i = 0; i < MAX; i++) items[i] = new ItemStackRenderState();
        }
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(KitchenFurnitureBlockEntity furniture, State state, float partialTick, Vec3 cameraPosition, ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(furniture, state, partialTick, cameraPosition, breakProgress);
        state.yRot = RackLayout.yRotation(furniture.getBlockState().getOptionalValue(BlockStateProperties.HORIZONTAL_FACING).orElse(Direction.NORTH));
        List<List<ItemStack>> spaces = furniture.spaces();
        float[][] centres = spaces.size() > 2 ? CABINET : COUNTER;
        state.count = 0;
        for (int s = 0; s < spaces.size() && s < centres.length; s++) {
            List<ItemStack> space = spaces.get(s);
            for (int i = 0; i < space.size() && state.count < MAX; i++) {
                ItemStack stack = space.get(i);
                int n = state.count++;
                boolean standing = stack.getItem() instanceof SpiceJarItem || stack.getItem() instanceof MeasuringToolItem || stack.getItem() instanceof PantryStorageItem;
                state.standing[n] = standing;
                state.copies[n] = stack.getCount() >= 32 ? 3 : stack.getCount() > 1 ? 2 : 1;
                state.scale[n] = stack.getItem() instanceof PantryStorageItem || stack.is(PCPantry.SPICE_JAR_LG.get()) ? 0.55F : 1.0F;
                // Two small things side by side, front and back
                float z = space.size() > 1 ? (i == 0 ? 6.0F : 10.0F) : 8.0F;
                state.at[n][0] = centres[s][0];
                state.at[n][1] = centres[s][1];
                state.at[n][2] = z;
                itemModelResolver.updateForTopItem(state.items[n], stack, standing ? ItemDisplayContext.NONE : ItemDisplayContext.GROUND,
                        furniture.getLevel(), null, (int) furniture.getBlockPos().asLong() + n);
            }
        }
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        for (int n = 0; n < state.count; n++) {
            if (state.items[n].isEmpty()) continue;
            float[] at = state.at[n];
            poseStack.pushPose();
            poseStack.translate(0.5F, 0.0F, 0.5F);
            poseStack.rotateDegrees(Axis.YP, state.yRot);
            poseStack.translate(at[0] / 16.0F - 0.5F, at[1] / 16.0F, at[2] / 16.0F - 0.5F);
            poseStack.scale(state.scale[n], state.scale[n], state.scale[n]);
            // Item models are centred on the origin: lift them so they stand on the shelf
            poseStack.translate(0.0F, state.standing[n] ? 0.5F : 0.125F, 0.0F);
            if (state.standing[n]) poseStack.rotateDegrees(Axis.YP, 180.0F);
            for (int copy = 0; copy < state.copies[n]; copy++) {
                state.items[n].submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
                // The next of the pile: lying things a little higher and turned, standing ones a little to the side
                if (state.standing[n]) poseStack.translate(0.12F, 0.0F, 0.0F);
                else {
                    poseStack.translate(0.03F, 0.07F, -0.02F);
                    poseStack.rotateDegrees(Axis.YP, 25.0F);
                }
            }
            poseStack.popPose();
        }
    }
}
