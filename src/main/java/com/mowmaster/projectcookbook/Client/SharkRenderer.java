package com.mowmaster.projectcookbook.Client;

import com.mowmaster.projectcookbook.PCReferences;
import net.minecraft.client.renderer.entity.DolphinRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.DolphinRenderState;
import net.minecraft.resources.Identifier;

/** A shark (Aquaculture/Shark): the dolphin's body, in a shark's grey (textures/entity/shark.png). */
public class SharkRenderer extends DolphinRenderer {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(PCReferences.MODID, "textures/entity/shark.png");

    public SharkRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public Identifier getTextureLocation(DolphinRenderState state) {
        return TEXTURE;
    }
}
