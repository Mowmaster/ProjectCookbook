package com.mowmaster.projectcookbook.Client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.mowmaster.projectcookbook.Cooking.CookingSlot;
import com.mowmaster.projectcookbook.Cooking.CookwareType;
import com.mowmaster.projectcookbook.Cooking.Doneness;
import com.mowmaster.projectcookbook.Cooking.StoveBlockEntity;
import com.mowmaster.projectcookbook.Registry.PCCooking;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Draws the pan or pot on top of a stove, turned so its handle points the way it was set down, and the food in it
 * showing how it's doing: raw while cooking, the cooked item once done, darker while overcooking, burnt food once burnt.
 */
public class StoveRenderer implements BlockEntityRenderer<StoveBlockEntity, StoveRenderer.State> {
    private static final int MAX_FOOD = 6;
    private static final float[][] PAN_SPOTS = {{-0.12F, -0.12F}, {0.12F, -0.12F}, {-0.12F, 0.12F}, {0.12F, 0.12F}};
    private static final float[][] POT_SPOTS = {{0.0F, 0.0F}, {-0.1F, -0.08F}, {0.1F, -0.08F}, {-0.1F, 0.08F}, {0.1F, 0.08F}, {0.0F, 0.1F}};
    /** Within this many blocks, the progress bar floats over the cookware. */
    private static final double PROGRESS_DISTANCE = 10.0;
    /** How bright overcooked food is drawn (it looks browner/darker). */
    private static final float OVERCOOKED_BRIGHTNESS = 0.55F;

    private final ItemModelResolver itemModelResolver;

    public StoveRenderer(BlockEntityRendererProvider.Context context) {
        this.itemModelResolver = context.itemModelResolver();
    }

    public static class State extends BlockEntityRenderState {
        public final ItemStackRenderState cookware = new ItemStackRenderState();
        public final ItemStackRenderState[] food = new ItemStackRenderState[MAX_FOOD];
        public final boolean[] darkened = new boolean[MAX_FOOD];
        public @Nullable CookwareType type;
        public int foodCount;
        /** The progress nodes floating over the cookware, or null when there's nothing cooking or the camera is far away. */
        public net.minecraft.network.chat.@Nullable Component progress;
        public float progressHeight;
        /** Turn around the vertical axis so the model's handle (+X) points the stored way. */
        public float rotation;

        public State() {
            for (int i = 0; i < MAX_FOOD; i++) food[i] = new ItemStackRenderState();
        }
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    /** What a food looks like at its doneness: raw, cooked, or burnt food. */
    private static ItemStack shown(ItemStack raw, ItemStack cooked, Doneness doneness) {
        return switch (doneness) {
            case COOKING -> raw;
            case PERFECT, OVERCOOKED -> cooked;
            case BURNT -> new ItemStack(PCCooking.BURNT_FOOD.get());
        };
    }

    private void addFood(State state, StoveBlockEntity stove, ItemStack stack, boolean darkened, int seed) {
        itemModelResolver.updateForTopItem(state.food[state.foodCount], stack, ItemDisplayContext.FIXED, stove.getLevel(), null, seed + state.foodCount + 1);
        state.darkened[state.foodCount] = darkened;
        state.foodCount++;
    }

    @Override
    public void extractRenderState(StoveBlockEntity stove, State state, float partialTick, Vec3 cameraPosition, ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(stove, state, partialTick, cameraPosition, breakProgress);
        int seed = (int) stove.getBlockPos().asLong();
        state.type = stove.cookware();
        state.cookware.clear();
        for (ItemStackRenderState food : state.food) food.clear();
        state.foodCount = 0;
        state.progress = null;
        if (stove.cookwareItem() == null) return;

        float ratio = stove.displayRatio();
        if (ratio >= 0 && cameraPosition.distanceToSqr(Vec3.atCenterOf(stove.getBlockPos())) < PROGRESS_DISTANCE * PROGRESS_DISTANCE) {
            state.progress = Doneness.progressNodes(ratio);
            state.progressHeight = stove.cookware() == CookwareType.POT ? 1.5F : 1.25F;
        }

        // Model handle points east (+X); yaw east 270, north 180, west 90, south 0 -> turn 0, 90, 180, 270
        state.rotation = Math.floorMod((int) (270 - stove.handle().toYRot()), 360);
        // The pot has a handle on each side: turn it a quarter so they're left and right of whoever set it down
        if (state.type == CookwareType.POT) state.rotation = (state.rotation + 90) % 360;
        itemModelResolver.updateForTopItem(state.cookware, stove.cookwareItem().create(), ItemDisplayContext.NONE, stove.getLevel(), null, seed);

        if (state.type == CookwareType.PAN) {
            for (CookingSlot slot : stove.pan()) {
                if (state.foodCount >= CookwareType.PAN_SLOTS) break;
                Doneness doneness = slot.doneness();
                addFood(state, stove, shown(slot.input().create(), slot.result().create(), doneness), doneness == Doneness.OVERCOOKED, seed);
            }
        } else if (state.type == CookwareType.POT) {
            Doneness doneness = stove.potDoneness();
            if (stove.potServings() > 0 && stove.potResult() != null && doneness != null) {
                addFood(state, stove, shown(stove.potResult().create(), stove.potResult().create(), doneness), doneness == Doneness.OVERCOOKED, seed);
            } else {
                for (var ingredient : stove.potIngredients()) {
                    if (state.foodCount >= MAX_FOOD) break;
                    addFood(state, stove, ingredient.create(), false, seed);
                }
            }
        }
    }

    private static int darken(int light) {
        return LightCoordsUtil.pack(Math.round(LightCoordsUtil.block(light) * OVERCOOKED_BRIGHTNESS), Math.round(LightCoordsUtil.sky(light) * OVERCOOKED_BRIGHTNESS));
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.cookware.isEmpty()) return;
        // A name-tag style label facing the camera, hidden behind walls
        if (state.progress != null) {
            collector.submitNameTag(poseStack, new Vec3(0.5, state.progressHeight, 0.5), 0, state.progress, false, LightCoordsUtil.FULL_BRIGHT, camera);
        }
        poseStack.pushPose();
        poseStack.translate(0.5F, 1.0F, 0.5F);
        poseStack.rotateDegrees(Axis.YP, state.rotation);

        poseStack.pushPose();
        // Item models are centred on the origin: lift by half a block to sit on the stove top
        poseStack.translate(0.0F, 0.5F, 0.0F);
        state.cookware.submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
        poseStack.popPose();

        boolean pan = state.type == CookwareType.PAN;
        for (int i = 0; i < state.foodCount; i++) {
            float[] spot = pan ? PAN_SPOTS[i] : POT_SPOTS[i];
            float scale = pan ? 0.3F : (state.foodCount == 1 && i == 0 ? 0.35F : 0.22F);
            poseStack.pushPose();
            poseStack.translate(spot[0], (pan ? 1.6F : 4.5F) / 16.0F + i * 0.003F, spot[1]);
            poseStack.rotateDegrees(Axis.XP, 90.0F);
            poseStack.scale(scale, scale, scale);
            int light = state.darkened[i] ? darken(state.lightCoords) : state.lightCoords;
            state.food[i].submit(poseStack, collector, light, OverlayTexture.NO_OVERLAY, 0);
            poseStack.popPose();
        }
        poseStack.popPose();
    }
}
