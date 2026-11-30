package com.mowmaster.projectcookbook.Client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mowmaster.mowlib.client.MobDisplayRenderer;
import com.mowmaster.mowlib.display.MobDisplay;
import com.mowmaster.projectcookbook.Husbandry.AnimalCare;
import com.mowmaster.projectcookbook.Husbandry.GuideAnimalBlockEntity;
import com.mowmaster.projectcookbook.Registry.PCAttachments;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.chicken.Chicken;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Draws a guide scene's animal (GuideAnimalBlockEntity) with MowLib's MobDisplayRenderer. In a guide the block entity
 * has no level, so the mob is made in the player's level instead, and drawn at full light like the rest of the scene.
 * Sets its breed variant, and whether it wears an Animal Tag (Client/AnimalTagLayer draws the tag).
 */
public class GuideAnimalRenderer implements BlockEntityRenderer<GuideAnimalBlockEntity, GuideAnimalRenderer.State> {
    private static final int FULL_BRIGHT = 0xF000F0;
    private static final Identifier TEMPERATE = Identifier.withDefaultNamespace("temperate");
    /** What the shown animal carries: a tag, or nothing (the shown mob is shared, so it's set every time). */
    private static final AnimalCare TAGGED = new AnimalCare();
    static {
        TAGGED.tag();
    }

    private final MobDisplayRenderer mobs = new MobDisplayRenderer();

    public GuideAnimalRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(GuideAnimalBlockEntity animal, State state, float partialTick, Vec3 cameraPos,
                                   ModelFeatureRenderer.@Nullable CrumblingOverlay crumblingOverlay) {
        BlockEntityRenderer.super.extractRenderState(animal, state, partialTick, cameraPos, crumblingOverlay);
        MobDisplay display = animal.getMobDisplay();
        Level level = animal.getLevel() != null ? animal.getLevel() : Minecraft.getInstance().level;
        state.shown = display != null && level != null;
        if (!state.shown) return;
        Vec3 feet = Vec3.atLowerCornerOf(animal.getBlockPos()).add(0.5, animal.getMobDisplayHeight(), 0.5);
        Identifier variant = animal.variant() != null ? animal.variant() : TEMPERATE;
        boolean tagged = animal.tagged();
        mobs.extract(state.mob, display, level, feet, cameraPos, partialTick, FULL_BRIGHT, entity -> {
            setVariant(entity, level, variant);
            if (tagged) entity.setData(PCAttachments.ANIMAL_CARE, TAGGED);
            else entity.removeData(PCAttachments.ANIMAL_CARE);
        });
        state.height = animal.getMobDisplayHeight();
        state.shown = !state.mob.isEmpty();
    }

    private static void setVariant(Entity entity, Level level, Identifier variant) {
        if (entity instanceof Cow) setVariant(entity, level, Registries.COW_VARIANT, DataComponents.COW_VARIANT, variant);
        else if (entity instanceof Pig) setVariant(entity, level, Registries.PIG_VARIANT, DataComponents.PIG_VARIANT, variant);
        else if (entity instanceof Chicken) setVariant(entity, level, Registries.CHICKEN_VARIANT, DataComponents.CHICKEN_VARIANT, variant);
    }

    private static <T> void setVariant(Entity entity, Level level, ResourceKey<Registry<T>> registry, DataComponentType<Holder<T>> component, Identifier variant) {
        level.registryAccess().lookupOrThrow(registry).get(ResourceKey.create(registry, variant))
                .ifPresent(holder -> entity.setComponent(component, holder));
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (!state.shown) return;
        poseStack.pushPose();
        poseStack.translate(0.5, state.height, 0.5);
        mobs.submit(state.mob, poseStack, collector, camera);
        poseStack.popPose();
    }

    @Override
    public AABB getRenderBoundingBox(GuideAnimalBlockEntity animal) {
        MobDisplay display = animal.getMobDisplay();
        double size = display != null ? display.size() : 1.0;
        return new AABB(animal.getBlockPos()).inflate(size / 2).expandTowards(0, size, 0);
    }

    public static class State extends BlockEntityRenderState {
        final MobDisplayRenderer.Shown mob = new MobDisplayRenderer.Shown();
        double height;
        boolean shown;
    }
}
