package com.mowmaster.projectcookbook.Registry;

import com.mowmaster.projectcookbook.Husbandry.AnimalCare;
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

    /** A farm animal's care (Husbandry): saved, synced to players who can see it. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<AnimalCare>> ANIMAL_CARE = ATTACHMENTS.register("animal_care",
            () -> AttachmentType.builder(() -> new AnimalCare())
                    .serialize(AnimalCare.CODEC)
                    .sync(AnimalCare.STREAM_CODEC)
                    .build());

    public static void register(IEventBus eventBus) {
        ATTACHMENTS.register(eventBus);
    }
}
