package com.mowmaster.projectcookbook.Client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.mowmaster.projectcookbook.Cooking.CommonOvenWarmerBlock;
import com.mowmaster.projectcookbook.Cooking.CookingSlot;
import com.mowmaster.projectcookbook.Cooking.Doneness;
import com.mowmaster.projectcookbook.Cooking.DualOvenWarmerBlock;
import com.mowmaster.projectcookbook.Cooking.OvenBox;
import com.mowmaster.projectcookbook.Cooking.OvenWarmerBlockEntity;
import com.mowmaster.projectcookbook.Pantry.RackLayout;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * Ovens and oven/warmers: the burner on top as for a stove (CooktopRenderer), and what's inside, lying on each box's floor
 * as its model has it (facing north, the door at z 0): a poor oven's hearth, a common oven/warmer's one box, or a fine or
 * exquisite one's oven above its shelf and warmer below. Food in the oven shows how it's doing (raw, baked, burnt), as on
 * the stove.
 */
public class OvenWarmerRenderer extends CooktopRenderer<OvenWarmerBlockEntity> {
    /** Where the 4 things in a box lie, in model pixels (x, z). */
    private static final float[][] SPOTS = {{5.0F, 6.0F}, {11.0F, 6.0F}, {5.0F, 11.0F}, {11.0F, 11.0F}};
    private static final int MAX = 4;

    private final ItemModelResolver itemModelResolver;

    public OvenWarmerRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
        this.itemModelResolver = context.itemModelResolver();
    }

    public static class OvenState extends State {
        public final ItemStackRenderState[] oven = new ItemStackRenderState[MAX];
        public final ItemStackRenderState[] warmer = new ItemStackRenderState[MAX];
        public final boolean[] ovenDark = new boolean[MAX];
        public int ovenCount;
        public int warmerCount;
        /** Each box's floor, in pixels (negative: no such box). */
        public float ovenFloor = -1;
        public float warmerFloor = -1;
        public float yRot;

        public OvenState() {
            for (int i = 0; i < MAX; i++) {
                oven[i] = new ItemStackRenderState();
                warmer[i] = new ItemStackRenderState();
            }
        }
    }

    @Override
    public State createRenderState() {
        return new OvenState();
    }

    @Override
    public void extractRenderState(OvenWarmerBlockEntity unit, State base, float partialTick, Vec3 cameraPosition, ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        super.extractRenderState(unit, base, partialTick, cameraPosition, breakProgress);
        OvenState state = (OvenState) base;
        Block block = unit.getBlockState().getBlock();
        state.yRot = RackLayout.yRotation(unit.getBlockState().getOptionalValue(BlockStateProperties.HORIZONTAL_FACING).orElse(Direction.NORTH));
        // The boxes' floors: a dual unit's oven sits on its shelf, its warmer on the bottom
        if (block instanceof DualOvenWarmerBlock) {
            state.ovenFloor = 8.0F;
            state.warmerFloor = 1.0F;
        } else if (block instanceof CommonOvenWarmerBlock) {
            state.ovenFloor = unit.hasBox(OvenBox.OVEN) ? 4.0F : -1;
            state.warmerFloor = unit.hasBox(OvenBox.WARMER) ? 4.0F : -1;
        } else {
            state.ovenFloor = 2.1F;
            state.warmerFloor = -1;
        }
        int seed = (int) unit.getBlockPos().asLong();
        state.ovenCount = 0;
        if (state.ovenFloor >= 0) {
            for (CookingSlot slot : unit.oven().slots()) {
                if (state.ovenCount >= MAX) break;
                Doneness doneness = slot.doneness();
                ItemStack shown = shown(slot.input().create(), slot.result().create(), doneness);
                state.ovenDark[state.ovenCount] = doneness == Doneness.OVERCOOKED;
                itemModelResolver.updateForTopItem(state.oven[state.ovenCount], shown, ItemDisplayContext.FIXED, unit.getLevel(), null, seed + state.ovenCount);
                state.ovenCount++;
            }
        }
        state.warmerCount = 0;
        if (state.warmerFloor >= 0) {
            List<ItemStackTemplate> stacks = unit.warmer().stacks();
            for (ItemStackTemplate stack : stacks) {
                if (state.warmerCount >= MAX) break;
                itemModelResolver.updateForTopItem(state.warmer[state.warmerCount], stack.create(), ItemDisplayContext.FIXED, unit.getLevel(), null, seed + 10 + state.warmerCount);
                state.warmerCount++;
            }
        }
    }

    @Override
    public void submit(State base, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        super.submit(base, poseStack, collector, camera);
        OvenState state = (OvenState) base;
        drawBox(state, poseStack, collector, state.oven, state.ovenDark, state.ovenCount, state.ovenFloor);
        drawBox(state, poseStack, collector, state.warmer, null, state.warmerCount, state.warmerFloor);
    }

    private static void drawBox(OvenState state, PoseStack poseStack, SubmitNodeCollector collector, ItemStackRenderState[] items, boolean @Nullable [] dark, int count, float floor) {
        for (int i = 0; i < count; i++) {
            if (items[i].isEmpty()) continue;
            poseStack.pushPose();
            poseStack.translate(0.5F, 0.0F, 0.5F);
            poseStack.rotateDegrees(Axis.YP, state.yRot);
            poseStack.translate(SPOTS[i][0] / 16.0F - 0.5F, floor / 16.0F + 0.02F, SPOTS[i][1] / 16.0F - 0.5F);
            poseStack.rotateDegrees(Axis.XP, 90.0F);
            poseStack.scale(0.3F, 0.3F, 0.3F);
            int light = dark != null && dark[i] ? darken(state.lightCoords) : state.lightCoords;
            items[i].submit(poseStack, collector, light, OverlayTexture.NO_OVERLAY, 0);
            poseStack.popPose();
        }
    }
}
