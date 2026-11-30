package com.mowmaster.projectcookbook.Client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mowmaster.projectcookbook.Husbandry.HusbandryEvents;
import com.mowmaster.projectcookbook.PCReferences;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.renderstate.RegisterRenderStateModifiersEvent;
import org.jspecify.annotations.Nullable;

/**
 * A small red tag on the ear of tagged farm animals (Husbandry). Added to every mob renderer; draws only for mobs
 * whose render state says they're tagged. The tag sits on the side of the model's "head" part (its biggest box),
 * near the top and back, so it follows the head as it turns and eats.
 */
public class AnimalTagLayer<S extends LivingEntityRenderState, M extends EntityModel<? super S>> extends RenderLayer<S, M> {
    /** Render state data: this mob is tagged. */
    public static final ContextKey<Boolean> TAGGED = new ContextKey<>(Identifier.fromNamespaceAndPath(PCReferences.MODID, "animal_tagged"));
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(PCReferences.MODID, "textures/entity/animal_tag.png");
    /** The tag's size and how far it stands out from the head, in model pixels. */
    private static final float SIZE = 1.5F;
    private static final float DEPTH = 0.5F;

    public AnimalTagLayer(RenderLayerParent<S, M> renderer) {
        super(renderer);
    }

    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, S state, float yRot, float xRot) {
        if (state.getRenderData(TAGGED) == null) return;
        Head head = findHead(getParentModel().root(), poseStack);
        if (head == null) return;

        // On the head's side (+x), near its top (model y points down) and back (+z), in block units
        float x = head.cube.maxX / 16.0F;
        float y = (head.cube.minY + 1.0F) / 16.0F;
        float z = (head.cube.maxZ - 1.0F - SIZE) / 16.0F;
        float size = SIZE / 16.0F, depth = DEPTH / 16.0F;
        PoseStack tagPose = new PoseStack();
        tagPose.last().set(head.pose);
        RenderType renderType = RenderTypes.entitySolid(TEXTURE);
        collector.submitCustomGeometry(tagPose, renderType, (pose, consumer) -> box(pose, consumer, light, x, y, z, x + depth, y + size, z + size));
    }

    private record Head(PoseStack.Pose pose, ModelPart.Cube cube) {}

    /** The biggest box of the part named "head" (wherever it is in the model), posed as the model is now. */
    private static @Nullable Head findHead(ModelPart root, PoseStack poseStack) {
        Head[] found = new Head[1];
        poseStack.pushPose();
        root.visit(poseStack, (pose, path, index, cube) -> {
            if (!path.equals("head") && !path.endsWith("/head")) return;
            if (found[0] == null || volume(cube) > volume(found[0].cube)) found[0] = new Head(pose.copy(), cube);
        });
        poseStack.popPose();
        return found[0];
    }

    private static float volume(ModelPart.Cube cube) {
        return (cube.maxX - cube.minX) * (cube.maxY - cube.minY) * (cube.maxZ - cube.minZ);
    }

    /** A small solid box between two corners. */
    private static void box(PoseStack.Pose pose, VertexConsumer consumer, int light, float x0, float y0, float z0, float x1, float y1, float z1) {
        // +x (outside), -x, -y (top in model space), +y, -z, +z
        quad(pose, consumer, light, 1, 0, 0, x1, y0, z0, x1, y1, z0, x1, y1, z1, x1, y0, z1);
        quad(pose, consumer, light, -1, 0, 0, x0, y0, z1, x0, y1, z1, x0, y1, z0, x0, y0, z0);
        quad(pose, consumer, light, 0, -1, 0, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1);
        quad(pose, consumer, light, 0, 1, 0, x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0);
        quad(pose, consumer, light, 0, 0, -1, x0, y1, z0, x1, y1, z0, x1, y0, z0, x0, y0, z0);
        quad(pose, consumer, light, 0, 0, 1, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1);
    }

    private static void quad(PoseStack.Pose pose, VertexConsumer consumer, int light, float nx, float ny, float nz,
                             float ax, float ay, float az, float bx, float by, float bz, float cx, float cy, float cz, float dx, float dy, float dz) {
        vertex(pose, consumer, light, nx, ny, nz, ax, ay, az, 0, 0);
        vertex(pose, consumer, light, nx, ny, nz, bx, by, bz, 1, 0);
        vertex(pose, consumer, light, nx, ny, nz, cx, cy, cz, 1, 1);
        vertex(pose, consumer, light, nx, ny, nz, dx, dy, dz, 0, 1);
    }

    private static void vertex(PoseStack.Pose pose, VertexConsumer consumer, int light, float nx, float ny, float nz, float x, float y, float z, float u, float v) {
        consumer.addVertex(pose, x, y, z).setColor(0xFFFFFFFF).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
    }

    // ---- Registration ----

    @EventBusSubscriber(modid = PCReferences.MODID, value = Dist.CLIENT)
    public static class Events {
        /** Tells mob render states whether the mob is a tagged farm animal. */
        @SubscribeEvent
        @SuppressWarnings({"unchecked", "rawtypes"})
        public static void registerRenderStateModifiers(RegisterRenderStateModifiersEvent event) {
            event.<LivingEntity, LivingEntityRenderState>registerEntityModifier((Class) LivingEntityRenderer.class, (entity, state) -> {
                if (entity instanceof Animal && HusbandryEvents.care(entity) != null) state.setRenderData(TAGGED, Boolean.TRUE);
            });
        }

        @SubscribeEvent
        public static void addLayers(EntityRenderersEvent.AddLayers event) {
            for (var type : event.getEntityTypes()) {
                EntityRenderer<?, ?> renderer = event.getRenderer(type);
                if (renderer instanceof LivingEntityRenderer<?, ?, ?> living) addTo(living);
            }
        }

        private static <T extends LivingEntity, S extends LivingEntityRenderState, M extends EntityModel<? super S>> void addTo(LivingEntityRenderer<T, S, M> renderer) {
            renderer.addLayer(new AnimalTagLayer<>(renderer));
        }
    }
}
