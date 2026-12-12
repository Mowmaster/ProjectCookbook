package com.mowmaster.projectcookbook.Registry;

import com.mowmaster.projectcookbook.Farming.SoilMap;
import com.mowmaster.projectcookbook.Skills.SkillData;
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
    /** Each chunk's farmland soil (Farming/Soil; server only, saved with the chunk). */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<SoilMap>> SOIL = ATTACHMENTS.register("soil",
            () -> AttachmentType.builder(() -> new SoilMap())
                    .serialize(SoilMap.CODEC.fieldOf("soil"))
                    .build());

    /** Genes of crops planted in farmland from seeds with genes (Farming/PlantedGenes; server only, saved with the chunk). */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<com.mowmaster.projectcookbook.Farming.PlantedGenes.ChunkGenes>> CROP_GENES = ATTACHMENTS.register("crop_genes",
            () -> AttachmentType.builder(() -> new com.mowmaster.projectcookbook.Farming.PlantedGenes.ChunkGenes())
                    .serialize(com.mowmaster.projectcookbook.Farming.PlantedGenes.ChunkGenes.CODEC.fieldOf("crops"))
                    .build());

    /** Trees grown from saplings, and their genes (Arborist/TreeRecords; server only, saved with the chunk). */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<com.mowmaster.projectcookbook.Arborist.TreeRecords.ChunkTrees>> TREES = ATTACHMENTS.register("trees",
            () -> AttachmentType.builder(() -> new com.mowmaster.projectcookbook.Arborist.TreeRecords.ChunkTrees())
                    .serialize(com.mowmaster.projectcookbook.Arborist.TreeRecords.ChunkTrees.CODEC.fieldOf("trees"))
                    .build());

    /** Beehives' recent flowers and smoking (Apiarist/HiveRecords; server only, saved with the chunk). */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<com.mowmaster.projectcookbook.Apiarist.HiveRecords.ChunkHives>> HIVES = ATTACHMENTS.register("hives",
            () -> AttachmentType.builder(() -> new com.mowmaster.projectcookbook.Apiarist.HiveRecords.ChunkHives())
                    .serialize(com.mowmaster.projectcookbook.Apiarist.HiveRecords.ChunkHives.CODEC.fieldOf("hives"))
                    .build());

    /** Wild plants cut with a knife and when they regrow (Foraging/ForageRecords; saved with the chunk, synced). */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<com.mowmaster.projectcookbook.Foraging.ForageRecords.ChunkForage>> FORAGED = ATTACHMENTS.register("foraged",
            () -> AttachmentType.builder(() -> new com.mowmaster.projectcookbook.Foraging.ForageRecords.ChunkForage())
                    .serialize(com.mowmaster.projectcookbook.Foraging.ForageRecords.ChunkForage.CODEC.fieldOf("foraged"))
                    .sync(net.minecraft.network.codec.ByteBufCodecs.fromCodecWithRegistries(com.mowmaster.projectcookbook.Foraging.ForageRecords.ChunkForage.CODEC))
                    .build());

    /** The alcohol a player has had, towards getting tipsy (Brewing/Tipsy; server only, saved). */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<com.mowmaster.projectcookbook.Brewing.Tipsy.AlcoholData>> ALCOHOL = ATTACHMENTS.register("alcohol",
            () -> AttachmentType.builder(() -> new com.mowmaster.projectcookbook.Brewing.Tipsy.AlcoholData())
                    .serialize(com.mowmaster.projectcookbook.Brewing.Tipsy.AlcoholData.CODEC.fieldOf("alcohol"))
                    .build());

    /** Where each kind of tool's readings show for a player: full on the left, or compact at the top (Hud/ToolHud; saved, kept, synced). */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<java.util.Map<String, com.mowmaster.projectcookbook.Hud.ToolHud.Mode>>> TOOL_HUD = ATTACHMENTS.register("tool_hud",
            () -> AttachmentType.<java.util.Map<String, com.mowmaster.projectcookbook.Hud.ToolHud.Mode>>builder(() -> java.util.Map.of())
                    .serialize(com.mowmaster.projectcookbook.Hud.ToolHud.CODEC.fieldOf("modes"))
                    .copyOnDeath()
                    .sync(net.minecraft.network.codec.ByteBufCodecs.fromCodec(com.mowmaster.projectcookbook.Hud.ToolHud.CODEC))
                    .build());

    /** The food effects a player has had (Food/FoodEffects: they unlock in the cookbook's Effects tab; saved, kept, synced). */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<java.util.List<net.minecraft.resources.Identifier>>> KNOWN_EFFECTS = ATTACHMENTS.register("known_effects",
            () -> AttachmentType.<java.util.List<net.minecraft.resources.Identifier>>builder(() -> java.util.List.of())
                    .serialize(net.minecraft.resources.Identifier.CODEC.listOf().fieldOf("effects"))
                    .copyOnDeath()
                    .sync(net.minecraft.network.codec.ByteBufCodecs.fromCodec(net.minecraft.resources.Identifier.CODEC.listOf()))
                    .build());

    /** Whether a player has found the mod: held the cookbook or a tool (Hud/Discovery; saved, kept, synced). */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Boolean>> DISCOVERED = ATTACHMENTS.register("discovered",
            () -> AttachmentType.builder(() -> false)
                    .serialize(com.mojang.serialization.Codec.BOOL.fieldOf("discovered"))
                    .copyOnDeath()
                    .sync(net.minecraft.network.codec.ByteBufCodecs.BOOL)
                    .build());

    /** A player's experience in each skill (Skills). */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<SkillData>> SKILLS = ATTACHMENTS.register("skills",
            () -> AttachmentType.builder(() -> new SkillData())
                    .serialize(SkillData.CODEC.fieldOf("xp"))
                    .copyOnDeath()
                    .sync(SkillData.STREAM_CODEC)
                    .build());

    /** The cookbook recipes a player has unlocked (Cookbook/CookbookKnowledge). */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<com.mowmaster.projectcookbook.Cookbook.CookbookKnowledge>> COOKBOOK_KNOWLEDGE = ATTACHMENTS.register("cookbook_knowledge",
            () -> AttachmentType.builder(() -> com.mowmaster.projectcookbook.Cookbook.CookbookKnowledge.NONE)
                    .serialize(com.mowmaster.projectcookbook.Cookbook.CookbookKnowledge.CODEC.fieldOf("known"))
                    .copyOnDeath()
                    .sync(com.mowmaster.projectcookbook.Cookbook.CookbookKnowledge.STREAM_CODEC)
                    .build());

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

    /** The day a horse was last milked (Dairy/DairyEvents: once a day). */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Long>> MILKED_DAY = ATTACHMENTS.register("milked_day",
            () -> AttachmentType.builder(() -> -1L)
                    .serialize(com.mojang.serialization.Codec.LONG.fieldOf("day"))
                    .build());

    /** A farmed fish's growth and breeding (Aquaculture/FishLife). */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<com.mowmaster.projectcookbook.Aquaculture.FishLife>> FISH_LIFE = ATTACHMENTS.register("fish_life",
            () -> AttachmentType.builder(() -> new com.mowmaster.projectcookbook.Aquaculture.FishLife())
                    .serialize(com.mowmaster.projectcookbook.Aquaculture.FishLife.CODEC.fieldOf("life"))
                    .sync(com.mowmaster.projectcookbook.Aquaculture.FishLife.STREAM_CODEC)
                    .build());

    /** A fish on the line being reeled in (Aquaculture/Fishing/FishFight): synced for the HUD, not saved. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<com.mowmaster.projectcookbook.Aquaculture.Fishing.FishFight>> FISH_FIGHT = ATTACHMENTS.register("fish_fight",
            () -> AttachmentType.builder(() -> new com.mowmaster.projectcookbook.Aquaculture.Fishing.FishFight())
                    .sync(com.mowmaster.projectcookbook.Aquaculture.Fishing.FishFight.STREAM_CODEC)
                    .build());

    public static void register(IEventBus eventBus) {
        ATTACHMENTS.register(eventBus);
    }
}
