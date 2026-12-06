package com.mowmaster.projectcookbook.Registry;

import com.mowmaster.projectcookbook.Food.HeartyEffect;
import com.mowmaster.projectcookbook.Food.SatiatedEffect;
import com.mowmaster.projectcookbook.PCReferences;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class PCMobEffects {
    public static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, PCReferences.MODID);

    /** Comfort effects from well-presented meals (Plating/Presentation). */
    public static final DeferredHolder<MobEffect, SatiatedEffect> SATIATED = EFFECTS.register("satiated", SatiatedEffect::new);
    public static final DeferredHolder<MobEffect, HeartyEffect> HEARTY = EFFECTS.register("hearty", HeartyEffect::new);

    /** From deep, well aged drinks: hits heal you (Brewing/LifestealEffect). */
    public static final DeferredHolder<MobEffect, com.mowmaster.projectcookbook.Brewing.LifestealEffect> LIFESTEAL = EFFECTS.register("lifesteal", com.mowmaster.projectcookbook.Brewing.LifestealEffect::new);

    /** From drinking more than you can handle (Brewing/Tipsy). */
    public static final DeferredHolder<MobEffect, com.mowmaster.projectcookbook.Brewing.TipsyEffect> TIPSY = EFFECTS.register("tipsy", com.mowmaster.projectcookbook.Brewing.TipsyEffect::new);

    public static void register(IEventBus eventBus) {
        EFFECTS.register(eventBus);
    }
}
