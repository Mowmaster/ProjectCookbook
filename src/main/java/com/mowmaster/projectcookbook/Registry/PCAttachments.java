package com.mowmaster.projectcookbook.Registry;

import com.mowmaster.projectcookbook.Nutrition.NutritionData;
import com.mowmaster.projectcookbook.PCReferences;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public class PCAttachments {
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, PCReferences.MODID);

    /** Player nutrition: saved, kept through death, synced to the player. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<NutritionData>> NUTRITION = ATTACHMENTS.register("nutrition",
            () -> AttachmentType.builder(() -> new NutritionData())
                    .serialize(NutritionData.CODEC)
                    .copyOnDeath()
                    .sync(NutritionData.STREAM_CODEC)
                    .build());

    public static void register(IEventBus eventBus) {
        ATTACHMENTS.register(eventBus);
    }
}
