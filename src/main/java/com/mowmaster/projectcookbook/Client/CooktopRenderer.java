package com.mowmaster.projectcookbook.Client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.mowmaster.projectcookbook.Cooking.CookingSlot;
import com.mowmaster.projectcookbook.Cooking.Cooktop;
import com.mowmaster.projectcookbook.Cooking.CooktopHolder;
import com.mowmaster.projectcookbook.Cooking.CookwareType;
import com.mowmaster.projectcookbook.Cooking.Doneness;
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
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mowmaster.projectcookbook.Cooking.LiquidLook;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Draws the pan or pot on a burner (stoves and oven/warmers), turned so its handle points the way it was set down, and the food in it
 * showing how it's doing: raw while cooking, the cooked item once done, darker while overcooking, burnt food once burnt.
 * A pot shows its liquid (Cooking/LiquidLook), rising with how full it is, with its ingredients floating low in it and
 * swirling round while it cooks; a finished dish shows as its own colour (projectcookbook:dish_looks; a soup served in a
 * bowl or bottle without one, a plain brown), not as the bowl or bottle it's served in.
 */
public class CooktopRenderer<T extends BlockEntity & CooktopHolder> implements BlockEntityRenderer<T, CooktopRenderer.State> {
    private static final int MAX_FOOD = 8;
    /** Where food sits in a pan: four round the middle, then four more between them (a netherite pan holds 8). */
    private static final float[][] PAN_SPOTS = {{-0.12F, -0.12F}, {0.12F, -0.12F}, {-0.12F, 0.12F}, {0.12F, 0.12F},
            {0.0F, -0.17F}, {0.17F, 0.0F}, {0.0F, 0.17F}, {-0.17F, 0.0F}};
    private static final float[][] POT_SPOTS = {{0.0F, 0.0F}, {-0.1F, -0.08F}, {0.1F, -0.08F}, {-0.1F, 0.08F}, {0.1F, 0.08F}, {0.0F, 0.1F}};
    /** Within this many blocks, the progress bar floats over the cookware. */
    private static final double PROGRESS_DISTANCE = 10.0;
    /** How bright overcooked food is drawn (it looks browner/darker). */
    private static final float OVERCOOKED_BRIGHTNESS = 0.55F;

    private final ItemModelResolver itemModelResolver;

    public CooktopRenderer(BlockEntityRendererProvider.Context context) {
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
        public float foodHeight;
        /** The next ingredient the cookbook recipe followed here wants, floating over the cookware (empty if none). */
        public final ItemStackRenderState guide = new ItemStackRenderState();
        public float guideBob;
        public float guideSpin;
        /** Turn around the vertical axis so the model's handle (+X) points the stored way. */
        public float rotation;
        /** A pot's liquid surface, in pixels above the burner (0: none), its colour (ARGB) and texture. */
        public float surface;
        public int liquidColor;
        public Identifier liquidTexture = LiquidLook.DEFAULT_TEXTURE;
        public boolean liquidDarkened;
        /** How far the ingredients have swirled round, in degrees (while it cooks). */
        public float swirl;

        public State() {
            for (int i = 0; i < MAX_FOOD; i++) food[i] = new ItemStackRenderState();
        }
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    /** What a food looks like at its doneness: raw, cooked, or burnt food. */
    static ItemStack shown(ItemStack raw, ItemStack cooked, Doneness doneness) {
        return switch (doneness) {
            case COOKING -> raw;
            case RARE, MEDIUM, PERFECT, OVERCOOKED -> cooked;
            case BURNT -> new ItemStack(PCCooking.BURNT_FOOD.get());
        };
    }

    private void addFood(State state, T holder, ItemStack stack, boolean darkened, int seed) {
        itemModelResolver.updateForTopItem(state.food[state.foodCount], stack, ItemDisplayContext.FIXED, holder.getLevel(), null, seed + state.foodCount + 1);
        state.darkened[state.foodCount] = darkened;
        state.foodCount++;
    }

    @Override
    public void extractRenderState(T holder, State state, float partialTick, Vec3 cameraPosition, ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(holder, state, partialTick, cameraPosition, breakProgress);
        int seed = (int) holder.getBlockPos().asLong();
        Cooktop cooktop = holder.cooktop();
        state.type = cooktop.type();
        state.cookware.clear();
        for (ItemStackRenderState food : state.food) food.clear();
        state.foodCount = 0;
        state.progress = null;
        state.guide.clear();
        state.surface = 0.0F;
        state.swirl = 0.0F;
        if (!holder.cooktopUsable() || cooktop.cookwareItem() == null || state.type == null) return;

        // The next ingredient a followed cookbook recipe wants, turning and bobbing over the cookware
        ItemStack next = cooktop.nextIngredient();
        if (!next.isEmpty()) {
            itemModelResolver.updateForTopItem(state.guide, next, ItemDisplayContext.GROUND, holder.getLevel(), null, seed);
            float time = (holder.getLevel() != null ? holder.getLevel().getGameTime() : 0) + partialTick;
            state.guideBob = (float) Math.sin(time / 10.0F) * 0.05F;
            state.guideSpin = (time * 3.0F) % 360.0F;
        }

        float ratio = cooktop.displayRatio();
        if (ratio >= 0 && cameraPosition.distanceToSqr(Vec3.atCenterOf(holder.getBlockPos())) < PROGRESS_DISTANCE * PROGRESS_DISTANCE) {
            state.progress = Doneness.progressNodes(ratio);
            state.progressHeight = state.type.progressHeight();
        }
        state.foodHeight = state.type.foodHeight() / 16.0F;

        // Model handle points east (+X); yaw east 270, north 180, west 90, south 0 -> turn 0, 90, 180, 270
        state.rotation = Math.floorMod((int) (270 - cooktop.handle().toYRot()), 360);
        // Pots have a handle on each side: turn them a quarter so they're left and right of whoever set it down
        if (state.type.isPot()) state.rotation = (state.rotation + 90) % 360;
        itemModelResolver.updateForTopItem(state.cookware, cooktop.cookwareItem().create(), ItemDisplayContext.NONE, holder.getLevel(), null, seed);

        if (state.type == CookwareType.PAN) {
            for (CookingSlot slot : cooktop.pan()) {
                if (state.foodCount >= PAN_SPOTS.length) break;
                Doneness doneness = slot.doneness();
                addFood(state, holder, shown(slot.input().create(), slot.result().create(), doneness), doneness == Doneness.OVERCOOKED, seed);
            }
        } else {
            Doneness doneness = cooktop.potDoneness();
            state.surface = cooktop.potSurface();
            if (cooktop.potServings() > 0 && cooktop.potResult() != null && doneness != null) {
                // A finished dish: its own colour, filling the pot (burnt mess still shows as burnt food)
                LiquidLook look = doneness == Doneness.BURNT ? null : LiquidLook.forDish(cooktop.potResult().item().value());
                if (look == null && doneness != Doneness.BURNT && !cooktop.potContainer().isEmpty()) look = LiquidLook.SOUP;
                if (look != null) {
                    setLiquid(state, look, doneness == Doneness.OVERCOOKED);
                } else {
                    state.surface = 0.0F;
                    addFood(state, holder, shown(cooktop.potResult().create(), cooktop.potResult().create(), doneness), doneness == Doneness.OVERCOOKED, seed);
                }
            } else {
                if (state.surface > 0.0F) setLiquid(state, LiquidLook.forLiquid(cooktop.potLiquid()), false);
                for (var ingredient : cooktop.potIngredients()) {
                    if (state.foodCount >= POT_SPOTS.length) break;
                    addFood(state, holder, ingredient.create(), false, seed);
                }
                // Cooking: the ingredients swirl round, faster the hotter it is
                if (doneness == Doneness.COOKING && cooktop.heatFactor() > 0.0F) {
                    float time = (holder.getLevel() != null ? holder.getLevel().getGameTime() : 0) + partialTick;
                    state.swirl = (time * 2.0F * Math.min(2.0F, cooktop.heatFactor())) % 360.0F;
                }
            }
        }
    }

    private static void setLiquid(State state, LiquidLook look, boolean darkened) {
        state.liquidColor = look.argb();
        state.liquidTexture = look.textureOrDefault();
        state.liquidDarkened = darkened;
    }

    // The inside of a pot, from its centre, in blocks (the models' insides are pixels 4 to 12)
    private static final float POT_INSIDE = 3.95F / 16.0F;

    private static void liquidVertex(PoseStack.Pose pose, VertexConsumer consumer, int light, int color, float x, float y, float z, float u, float v) {
        consumer.addVertex(pose, x, y, z).setColor(color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0, 1, 0);
    }

    static int darken(int light) {
        return LightCoordsUtil.pack(Math.round(LightCoordsUtil.block(light) * OVERCOOKED_BRIGHTNESS), Math.round(LightCoordsUtil.sky(light) * OVERCOOKED_BRIGHTNESS));
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.cookware.isEmpty()) return;
        if (!state.guide.isEmpty()) {
            poseStack.pushPose();
            poseStack.translate(0.5F, 1.55F + state.guideBob, 0.5F);
            poseStack.rotateDegrees(Axis.YP, state.guideSpin);
            poseStack.scale(0.8F, 0.8F, 0.8F);
            state.guide.submit(poseStack, collector, LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0);
            poseStack.popPose();
        }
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
        // A pot's liquid (or finished dish)
        if (!pan && state.surface > 0.0F && state.liquidColor != 0) {
            float y = state.surface / 16.0F, lo = -POT_INSIDE, hi = POT_INSIDE;
            int light = state.liquidDarkened ? darken(state.lightCoords) : state.lightCoords, color = state.liquidColor;
            collector.submitCustomGeometry(poseStack, RenderTypes.entityTranslucent(state.liquidTexture), (pose, consumer) -> {
                liquidVertex(pose, consumer, light, color, lo, y, hi, 0, 1);
                liquidVertex(pose, consumer, light, color, hi, y, hi, 1, 1);
                liquidVertex(pose, consumer, light, color, hi, y, lo, 1, 0);
                liquidVertex(pose, consumer, light, color, lo, y, lo, 0, 0);
            });
        }
        // In a pot, food lies low: floating just under the liquid's surface, or on the bottom
        float potFood = (state.surface > 0.0F ? state.surface - 0.6F : CookwareType.POT_FLOOR + 0.3F) / 16.0F;
        if (!pan && state.swirl != 0.0F) poseStack.rotateDegrees(Axis.YP, state.swirl);
        for (int i = 0; i < state.foodCount; i++) {
            float[] spot = pan ? PAN_SPOTS[i] : POT_SPOTS[i];
            float scale = pan ? 0.3F : (state.foodCount == 1 && i == 0 ? 0.35F : 0.22F);
            poseStack.pushPose();
            poseStack.translate(spot[0], (pan ? state.foodHeight : potFood) + i * 0.003F, spot[1]);
            poseStack.rotateDegrees(Axis.XP, 90.0F);
            poseStack.scale(scale, scale, scale);
            int light = state.darkened[i] ? darken(state.lightCoords) : state.lightCoords;
            state.food[i].submit(poseStack, collector, light, OverlayTexture.NO_OVERLAY, 0);
            poseStack.popPose();
        }
        poseStack.popPose();
    }
}
