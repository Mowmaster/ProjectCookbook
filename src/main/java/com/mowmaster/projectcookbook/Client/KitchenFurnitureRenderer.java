package com.mowmaster.projectcookbook.Client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.mowmaster.projectcookbook.Pantry.KitchenFurnitureBlockEntity;
import com.mowmaster.projectcookbook.Pantry.MeasuringToolItem;
import com.mowmaster.projectcookbook.Pantry.PantryStorageItem;
import com.mowmaster.projectcookbook.Pantry.RackLayout;
import com.mowmaster.projectcookbook.Pantry.SpiceJarItem;
import com.mowmaster.projectcookbook.Registry.PCPantry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import com.mowmaster.projectcookbook.Pantry.KitchenFurnitureBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.VoxelShape;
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
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * Draws what's kept in a cabinet or counter, one of each stack, in its slots (KitchenFurnitureBlockEntity): 4 to a shelf,
 * left and right, front and back; big things (cookware, spice jars, canisters) one to a side, near the front. Jars,
 * While it's open, the slot the crosshair is on (what a click would put into or take from) is outlined: its quarter of
 * the shelf, or the whole side for a big thing.
 * measuring tools and canisters stand (canisters and large jars smaller to fit); anything else lies as on the ground.
 */
public class KitchenFurnitureRenderer implements BlockEntityRenderer<KitchenFurnitureBlockEntity, KitchenFurnitureRenderer.State> {
    /** In model pixels: the shelves' tops (a cabinet's floor and shelf; a counter has the floor), slot centres across and deep. */
    private static final float[] FLOORS = {1.0F, 8.0F};
    private static final float[] X = {4.5F, 11.5F};
    private static final float[] Z = {4.5F, 11.5F};
    /** How deep a big thing sits: towards the front. */
    private static final float BIG_Z = 5.5F;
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
        public int count;
        public float yRot;
        /** The outline of the slot looked at, or null. */
        public @Nullable VoxelShape highlight;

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
        List<ItemStack> slots = furniture.slots();
        state.highlight = highlight(furniture);
        state.count = 0;
        for (int slot = 0; slot < slots.size() && state.count < MAX; slot++) {
            ItemStack stack = slots.get(slot);
            if (stack.isEmpty()) continue;
            int shelf = slot / KitchenFurnitureBlockEntity.PER_SHELF, column = (slot / 2) % 2, depth = slot % 2;
            if (shelf >= FLOORS.length) break;
            int n = state.count++;
            boolean standing = stack.getItem() instanceof SpiceJarItem || stack.getItem() instanceof MeasuringToolItem || stack.getItem() instanceof PantryStorageItem;
            state.standing[n] = standing;
            state.scale[n] = stack.getItem() instanceof PantryStorageItem || stack.is(PCPantry.SPICE_JAR_LG.get()) ? 0.55F : 1.0F;
            state.at[n][0] = X[column];
            state.at[n][1] = FLOORS[shelf];
            state.at[n][2] = KitchenFurnitureBlockEntity.big(stack) ? BIG_Z : Z[depth];
            itemModelResolver.updateForTopItem(state.items[n], stack, standing ? ItemDisplayContext.NONE : ItemDisplayContext.GROUND,
                    furniture.getLevel(), null, (int) furniture.getBlockPos().asLong() + slot);
        }
    }


    /** The slot the player is looking at in this open cabinet or counter, as a shape in the block (null if none). */
    private static @Nullable VoxelShape highlight(KitchenFurnitureBlockEntity furniture) {
        BlockState block = furniture.getBlockState();
        if (!block.getOptionalValue(BlockStateProperties.OPEN).orElse(false)) return null;
        if (!(Minecraft.getInstance().hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK
                || !hit.getBlockPos().equals(furniture.getBlockPos())) return null;
        int slot = KitchenFurnitureBlock.slotAt(block, furniture.getBlockPos(), hit.getLocation());
        if (furniture.holder(slot) < 0) return null;
        int shelf = slot / KitchenFurnitureBlockEntity.PER_SHELF, column = (slot / 2) % 2, depth = slot % 2;
        boolean cabinet = block.getBlock() instanceof KitchenFurnitureBlock kitchen && kitchen.style() == KitchenFurnitureBlock.Style.CABINET;
        float bottom = FLOORS[Math.min(shelf, FLOORS.length - 1)];
        float top = !cabinet ? 11.0F : shelf == 0 ? 7.5F : 15.0F;
        float x0 = column == 0 ? 1.0F : 8.0F;
        // A big thing fills the side, front to back
        boolean whole = KitchenFurnitureBlockEntity.big(furniture.at(slot));
        float z0 = whole || depth == 0 ? 1.0F : 8.0F, z1 = whole || depth == 1 ? 15.0F : 8.0F;
        Direction facing = block.getOptionalValue(BlockStateProperties.HORIZONTAL_FACING).orElse(Direction.NORTH);
        return RackLayout.shape(facing, x0, bottom, z0, x0 + 7.0F, top, z1);
    }

    private static final int HIGHLIGHT_COLOR = 0xFFFFD84A;
    private static final float HIGHLIGHT_WIDTH = 2.5F;

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.highlight != null) {
            // As MowLib's OutlineRenderer: shape outlines became a render feature in 26.2; before that, ShapeRenderer
            // drew the lines straight into the game's line buffer
            //? if >=26.2 {
            collector.submitShapeOutline(poseStack, state.highlight, RenderTypes.lines(), HIGHLIGHT_COLOR, HIGHLIGHT_WIDTH, false);
            //?} else {
            /*com.mojang.blaze3d.vertex.VertexConsumer lines = Minecraft.getInstance().renderBuffers().bufferSource().getBuffer(RenderTypes.lines());
            net.minecraft.client.renderer.ShapeRenderer.renderShape(poseStack, lines, state.highlight, 0, 0, 0, HIGHLIGHT_COLOR, HIGHLIGHT_WIDTH);
            *///?}
        }

        for (int n = 0; n < state.count; n++) {
            if (state.items[n].isEmpty()) continue;
            float[] at = state.at[n];
            poseStack.pushPose();
            poseStack.translate(0.5F, 0.0F, 0.5F);
            poseStack.rotateDegrees(Axis.YP, state.yRot);
            poseStack.translate(at[0] / 16.0F - 0.5F, at[1] / 16.0F, at[2] / 16.0F - 0.5F);
            poseStack.scale(state.scale[n], state.scale[n], state.scale[n]);
            // Item models are centred on the origin: lift them so they sit on the shelf
            poseStack.translate(0.0F, state.standing[n] ? STAND_LIFT : GROUND_LIFT, 0.0F);
            if (state.standing[n]) poseStack.rotateDegrees(Axis.YP, 180.0F);
            state.items[n].submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
            poseStack.popPose();
        }
    }

    /** Lifts to put an item model's bottom on the shelf: standing (no display transform) and lying (ground transform). */
    private static final float STAND_LIFT = 7.0F / 16.0F, GROUND_LIFT = 1.0F / 16.0F;
}
