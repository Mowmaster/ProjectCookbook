package com.mowmaster.projectcookbook.Client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.mowmaster.projectcookbook.Butchery.CarcassData;
import com.mowmaster.projectcookbook.Butchery.CarcassEntity;
import com.mowmaster.projectcookbook.Butchery.CutRegion;
import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Registry.PCButchery;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import java.util.ArrayList;
import java.util.List;
import com.mowmaster.projectcookbook.Butchery.CarcassMob;
import com.mowmaster.projectcookbook.Butchery.HangingCarcassEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.TagValueInput;
import org.jspecify.annotations.Nullable;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Draws a carcass as the mob it came from: a client-only copy of the mob is rebuilt from the carcass's saved data
 * (so variants and colours match), then drawn by the mob's own renderer. Lying on its side on the ground; head-down
 * on a meat hook, reddened (and a sheep shorn) once skinned.
 */
public class CarcassRenderer<T extends Entity> extends EntityRenderer<T, CarcassRenderer.State> {
    /** The rebuilt mob for each carcass, kept while it looks the same. */
    private static final Map<Entity, Copy> COPIES = new WeakHashMap<>();
    /** Ids for the copies (never added to the world), counting down from far below real entity ids. */
    private static int nextCopyId = -1_000_000;

    private record Copy(CarcassMob mob, boolean skinned, Entity entity) {}

    public CarcassRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.0F;
    }

    /** One highlighted part for the Guide to Butchering: its box (relative to the entity), colour and label. */
    public record GuideBox(AABB box, int color, Component label) {}

    /** Within this many blocks, a held Guide to Butchering shows the parts of hanging carcasses. */
    private static final double GUIDE_DISTANCE = 8.0;
    private static final int GUIDE_PART = 0xFF55FF55;
    private static final int GUIDE_AIMED = 0xFFFFE040;
    private static final int GUIDE_SKIN = 0xFFFF9030;

    public static class State extends EntityRenderState {
        public final List<GuideBox> guide = new ArrayList<>();
        public @Nullable EntityRenderState mob;
        public boolean hanging;
        public float yRotation;
        public float length;
        public float mobHeight;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    private static @Nullable Entity copyOf(Entity carcass, CarcassMob mob, boolean skinned) {
        Copy copy = COPIES.get(carcass);
        if (copy != null && copy.mob().equals(mob) && copy.skinned() == skinned) return copy.entity();
        Level level = Minecraft.getInstance().level;
        EntityType<?> type = mob.entityType();
        if (level == null || type == null) return null;
        Entity entity = EntityType.create(type, TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), mob.data()), level, EntitySpawnReason.LOAD).orElse(null);
        if (entity == null) return null;
        // Renderers ask for the entity id (item models, animations); copies aren't in the world, so give them one
        entity.setId(nextCopyId--);
        if (skinned && entity instanceof Sheep sheep) sheep.setSheared(true);
        COPIES.put(carcass, new Copy(mob, skinned, entity));
        return entity;
    }

    @Override
    public void extractRenderState(T entity, State state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.mob = null;
        state.guide.clear();
        if (entity instanceof HangingCarcassEntity hanging) extractGuide(hanging, state);
        CarcassMob mob;
        boolean skinned = false;
        if (entity instanceof HangingCarcassEntity hanging) {
            mob = hanging.mob();
            skinned = hanging.isSkinned();
            state.hanging = true;
            state.length = hanging.length();
        } else if (entity instanceof CarcassEntity carcass) {
            mob = carcass.mob();
            state.hanging = false;
        } else {
            return;
        }
        if (mob == null) return;
        Entity copy = copyOf(entity, mob, skinned);
        if (copy == null) return;
        // At the carcass, so anything the mob's renderer looks up (light, biome) is right
        copy.setPos(entity.getX(), entity.getY(), entity.getZ());

        state.yRotation = entity.getYRot();
        state.mobHeight = copy.getBbHeight();
        EntityRenderState mobState = entityRenderDispatcher.extractEntity(copy, partialTick);
        mobState.lightCoords = state.lightCoords;
        mobState.shadowPieces.clear();
        mobState.shadowRadius = 0.0F;
        mobState.nameTag = null;
        mobState.displayFireAnimation = false;
        if (mobState instanceof LivingEntityRenderState living) {
            living.bodyRot = state.hanging ? 0.0F : state.yRotation;
            living.yRot = 0.0F;
            living.xRot = 0.0F;
            living.walkAnimationSpeed = 0.0F;
            // On the ground: the death pose (on its side). Skinned on the hook: the red hurt tint.
            living.deathTime = state.hanging ? 0.0F : 20.0F;
            living.hasRedOverlay = skinned;
        }
        state.mob = mobState;
    }

    /**
     * With a Guide to Butchering in the off hand: a box for each part of the carcass that still has cuts (the one
     * aimed at in yellow), labelled with the cut and how many are left; before skinning, one box saying to skin it.
     */
    private static void extractGuide(HangingCarcassEntity carcass, State state) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || !minecraft.player.getOffhandItem().is(PCButchery.GUIDE_TO_BUTCHERING.get())) return;
        if (minecraft.player.distanceToSqr(carcass) > GUIDE_DISTANCE * GUIDE_DISTANCE) return;
        CarcassData data = carcass.data();
        if (data == null) return;

        AABB body = carcass.getBoundingBox().move(-carcass.getX(), -carcass.getY(), -carcass.getZ());
        if (!carcass.isSkinned()) {
            state.guide.add(new GuideBox(body, GUIDE_SKIN, Component.translatable("guide." + PCReferences.MODID + ".skin_first")));
            return;
        }
        CutRegion aimed = null;
        if (minecraft.hitResult instanceof EntityHitResult hit && hit.getEntity() == carcass) {
            aimed = data.regionAt(carcass.alongBody(hit.getLocation().y));
        }
        Map<String, Integer> taken = carcass.cutsTaken();
        boolean anyLeft = carcass.totalCutsTaken() < carcass.totalCuts();
        for (CutRegion region : data.regions()) {
            int left = carcass.maxCuts(region) - taken.getOrDefault(region.name(), 0);
            if (left <= 0 || !anyLeft) continue; // used up: no highlight
            double height = body.getYsize();
            AABB part = new AABB(body.minX, body.minY + region.from() * height, body.minZ, body.maxX, body.minY + region.to() * height, body.maxZ).deflate(0.01);
            Component label = Component.empty().append(region.displayName()).append(" (" + left + ")");
            state.guide.add(new GuideBox(part, region == aimed ? GUIDE_AIMED : GUIDE_PART, label));
        }
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        for (GuideBox box : state.guide) {
            collector.submitShapeOutline(poseStack, Shapes.create(box.box()), RenderTypes.lines(), box.color(), 2.0F, false);
            Vec3 labelAt = new Vec3(box.box().maxX + 0.35, (box.box().minY + box.box().maxY) / 2.0 - 0.25, (box.box().minZ + box.box().maxZ) / 2.0);
            collector.submitNameTag(poseStack, labelAt, 0, box.label().copy().withColor(box.color() & 0xFFFFFF), false, LightCoordsUtil.FULL_BRIGHT, camera);
        }
        if (state.mob == null) return;
        poseStack.pushPose();
        if (state.hanging) {
            // From just under the hook, head down, belly toward the way the hook faces
            poseStack.translate(0.0F, 0.55F - state.length / 2.0F, 0.0F);
            poseStack.rotateDegrees(Axis.YP, 180.0F - state.yRotation);
            poseStack.rotateDegrees(Axis.XP, 90.0F);
            poseStack.translate(0.0F, -state.mobHeight / 2.0F, 0.0F);
        }
        entityRenderDispatcher.submit(state.mob, camera, 0.0, 0.0, 0.0, poseStack, collector);
        poseStack.popPose();
    }
}
