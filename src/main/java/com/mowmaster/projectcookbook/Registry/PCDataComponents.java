package com.mowmaster.projectcookbook.Registry;

import com.mojang.serialization.Codec;
import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Quality.QualityTier;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class PCDataComponents {
    public static final DeferredRegister.DataComponents COMPONENTS = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, PCReferences.MODID);

    /** Quality level of an ingredient or food, 0 (Poor 1 star) to 14 (Masterwork 3 stars). Missing means 0. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> QUALITY = COMPONENTS.registerComponentType("quality",
            builder -> builder.persistent(Codec.intRange(QualityTier.MIN_LEVEL, QualityTier.MAX_LEVEL)).networkSynchronized(ByteBufCodecs.VAR_INT));

    public static void register(IEventBus eventBus) {
        COMPONENTS.register(eventBus);
    }
}
