package com.mowmaster.projectcookbook.Client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Pantry.PantryContents;
import com.mowmaster.projectcookbook.Pantry.PantryIngredient;
import com.mowmaster.projectcookbook.Pantry.PantryLabel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

/** Labels on kitchen containers: a flat card with the ingredient's letter (textures/item/cooking/label_<icon>.png). */
public final class PantryLabels {
    private PantryLabels() {}

    public static final Identifier BLANK = Identifier.fromNamespaceAndPath(PCReferences.MODID, "textures/item/cooking/label_blank.png");

    /** The texture for a label: its ingredient's letter (or what's in, until it has one), or a blank card. Null for no label. */
    public static @Nullable Identifier texture(@Nullable PantryLabel label, PantryContents contents) {
        if (label == null) return null;
        var item = label.filter().isPresent() ? label.filter() : contents.item();
        PantryIngredient ingredient = item.map(PantryIngredient::of).orElse(null);
        return ingredient != null ? ingredient.labelTexture() : BLANK;
    }

    /** A card from (x0, y0) to (x1, y1) at depth z, facing +z, in the pose's units. */
    public static void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, Identifier texture, float x0, float y0, float x1, float y1, float z) {
        collector.submitCustomGeometry(poseStack, RenderTypes.entityCutout(texture), (pose, consumer) -> {
            vertex(pose, consumer, light, x0, y0, z, 0, 1);
            vertex(pose, consumer, light, x1, y0, z, 1, 1);
            vertex(pose, consumer, light, x1, y1, z, 1, 0);
            vertex(pose, consumer, light, x0, y1, z, 0, 0);
        });
    }

    private static void vertex(PoseStack.Pose pose, VertexConsumer consumer, int light, float x, float y, float z, float u, float v) {
        consumer.addVertex(pose, x, y, z).setColor(0xFFFFFFFF).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0, 0, 1);
    }
}
