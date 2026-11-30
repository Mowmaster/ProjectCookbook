package com.mowmaster.projectcookbook.Client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.mowmaster.projectcookbook.Butchery.CarcassEntity;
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

    public static class State extends EntityRenderState {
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

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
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
