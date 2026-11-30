package com.mowmaster.projectcookbook.Butchery;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.mowmaster.projectcookbook.PCReferences;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStackTemplate;

/**
 * Part of a hanging carcass that can be cut off: where it is along the body (from 0, the head end at the bottom, to 1,
 * the hind end at the top), the cut it gives each time, and how many times it can be cut.
 */
public record CutRegion(String name, float from, float to, ItemStackTemplate cut, int maxCuts) {
    public static final Codec<CutRegion> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.fieldOf("name").forGetter(CutRegion::name),
            Codec.floatRange(0.0F, 1.0F).fieldOf("from").forGetter(CutRegion::from),
            Codec.floatRange(0.0F, 1.0F).fieldOf("to").forGetter(CutRegion::to),
            ItemStackTemplate.CODEC.fieldOf("cut").forGetter(CutRegion::cut),
            Codec.intRange(1, 16).optionalFieldOf("max_cuts", 1).forGetter(CutRegion::maxCuts)
    ).apply(instance, CutRegion::new));

    public boolean contains(float along) {
        return along >= from && along <= to;
    }

    public Component displayName() {
        return Component.translatable("cut." + PCReferences.MODID + "." + name);
    }
}
