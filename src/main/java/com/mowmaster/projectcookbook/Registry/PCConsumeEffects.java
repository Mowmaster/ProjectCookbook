package com.mowmaster.projectcookbook.Registry;

import com.mowmaster.projectcookbook.Food.QualityScaledEffects;
import com.mowmaster.projectcookbook.PCReferences;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.consume_effects.ConsumeEffect;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class PCConsumeEffects {
    public static final DeferredRegister<ConsumeEffect.Type<?>> CONSUME_EFFECTS = DeferredRegister.create(Registries.CONSUME_EFFECT_TYPE, PCReferences.MODID);

    public static final DeferredHolder<ConsumeEffect.Type<?>, ConsumeEffect.Type<QualityScaledEffects>> QUALITY_SCALED_EFFECTS = CONSUME_EFFECTS.register("quality_scaled_effects",
            () -> new ConsumeEffect.Type<>(QualityScaledEffects.CODEC, QualityScaledEffects.STREAM_CODEC));

    public static void register(IEventBus eventBus) {
        CONSUME_EFFECTS.register(eventBus);
    }
}
