package com.mowmaster.projectcookbook.Registry;

import com.mowmaster.projectcookbook.Food.FoodMobEffect;
import com.mowmaster.projectcookbook.Food.HeartyEffect;
import com.mowmaster.projectcookbook.Food.SatiatedEffect;
import com.mowmaster.projectcookbook.PCReferences;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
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

    // ---- Food effects (Food/FoodEffects, FoodEffectEvents): several after Dust's spell effects ----
    // Proteins: strengthen
    /** Harder to knock back (25% a level). */
    public static final DeferredHolder<MobEffect, MobEffect> STEADFAST = EFFECTS.register("steadfast", () -> new FoodMobEffect(MobEffectCategory.BENEFICIAL, 0x8B5A2B)
            .addAttributeModifier(Attributes.KNOCKBACK_RESISTANCE, id("effect.steadfast"), 0.25, AttributeModifier.Operation.ADD_VALUE));
    /** Whatever hits you takes half a heart a level back. */
    public static final DeferredHolder<MobEffect, MobEffect> THORNS = EFFECTS.register("thorns", () -> new FoodMobEffect(MobEffectCategory.BENEFICIAL, 0x5A7A2A));
    // Dairy: resilience
    /** Physical damage cut 15% a level, up to 60%. */
    public static final DeferredHolder<MobEffect, MobEffect> STONE_SKIN = EFFECTS.register("stone_skin", () -> new FoodMobEffect(MobEffectCategory.BENEFICIAL, 0x8C8C8C));
    /** Poison, Mining Fatigue and Slowness can't take hold. */
    public static final DeferredHolder<MobEffect, MobEffect> FUNGAL = EFFECTS.register("fungal", () -> new FoodMobEffect(MobEffectCategory.BENEFICIAL, 0x9C6B4E));
    /** Can't freeze (powder snow, cold). */
    public static final DeferredHolder<MobEffect, MobEffect> WARMED = EFFECTS.register("warmed", () -> new FoodMobEffect(MobEffectCategory.BENEFICIAL, 0xE8603A, 1,
            (level, entity, amplifier) -> entity.setTicksFrozen(0)));
    /** Puts out fire, and keeps it out. */
    public static final DeferredHolder<MobEffect, MobEffect> COOLING = EFFECTS.register("cooling", () -> new FoodMobEffect(MobEffectCategory.BENEFICIAL, 0xA8E4FF, 1,
            (level, entity, amplifier) -> entity.clearFire()));
    // Vegetables: the world around you
    /** A quarter more experience a level. */
    public static final DeferredHolder<MobEffect, MobEffect> INSIGHT = EFFECTS.register("insight", () -> new FoodMobEffect(MobEffectCategory.BENEFICIAL, 0x7FFF7F));
    /** Items and experience within 3 blocks (more with level) drift in to you. */
    public static final DeferredHolder<MobEffect, MobEffect> GATHERING = EFFECTS.register("gathering", () -> new FoodMobEffect(MobEffectCategory.BENEFICIAL, 0x6A5ACD, 1,
            com.mowmaster.projectcookbook.Food.FoodEffectEvents::gatherTick));
    /** Reach a block further a level (and creatures half a block). */
    public static final DeferredHolder<MobEffect, MobEffect> REACH = EFFECTS.register("reach", () -> new FoodMobEffect(MobEffectCategory.BENEFICIAL, 0xC9A0DC)
            .addAttributeModifier(Attributes.BLOCK_INTERACTION_RANGE, id("effect.reach.block"), 1.0, AttributeModifier.Operation.ADD_VALUE)
            .addAttributeModifier(Attributes.ENTITY_INTERACTION_RANGE, id("effect.reach.entity"), 0.5, AttributeModifier.Operation.ADD_VALUE));
    /** In sunlight, heals half a heart; under cover, feeds a little. Every 2 seconds, faster with level. */
    public static final DeferredHolder<MobEffect, MobEffect> PHOTOSYNTHESIS = EFFECTS.register("photosynthesis", () -> new FoodMobEffect(MobEffectCategory.BENEFICIAL, 0x9ADB4A, 40,
            com.mowmaster.projectcookbook.Food.FoodEffectEvents::photosynthesisTick));
    /** Crops around you grow faster. */
    public static final DeferredHolder<MobEffect, MobEffect> GREEN_THUMB = EFFECTS.register("green_thumb", () -> new FoodMobEffect(MobEffectCategory.BENEFICIAL, 0x5DAA3C, 40,
            com.mowmaster.projectcookbook.Food.FoodEffectEvents::greenThumbTick));
    // Fruit: getting around
    /** Slowing ground and water slow you less. */
    public static final DeferredHolder<MobEffect, MobEffect> SURE_FOOTING = EFFECTS.register("sure_footing", () -> new FoodMobEffect(MobEffectCategory.BENEFICIAL, 0x6B4A2B)
            .addAttributeModifier(Attributes.MOVEMENT_EFFICIENCY, id("effect.sure_footing.ground"), 0.5, AttributeModifier.Operation.ADD_VALUE)
            .addAttributeModifier(Attributes.WATER_MOVEMENT_EFFICIENCY, id("effect.sure_footing.water"), 0.33, AttributeModifier.Operation.ADD_VALUE));
    /** Steps up full blocks. */
    public static final DeferredHolder<MobEffect, MobEffect> STEP_ASSIST = EFFECTS.register("step_assist", () -> new FoodMobEffect(MobEffectCategory.BENEFICIAL, 0x8FBF5A)
            .addAttributeModifier(Attributes.STEP_HEIGHT, id("effect.step_assist"), 0.5, AttributeModifier.Operation.ADD_VALUE));
    /** Falls 3 blocks further a level without harm. */
    public static final DeferredHolder<MobEffect, MobEffect> FEATHERFOOT = EFFECTS.register("featherfoot", () -> new FoodMobEffect(MobEffectCategory.BENEFICIAL, 0xF0E6C8)
            .addAttributeModifier(Attributes.SAFE_FALL_DISTANCE, id("effect.featherfoot"), 3.0, AttributeModifier.Operation.ADD_VALUE));

    // Grains: getting what you're after (each speeds one kind of tool on what it's for; Haste comes only as an evolved effect)
    /** Pickaxes mine what they're for 25% faster a level. */
    public static final DeferredHolder<MobEffect, MobEffect> QUARRYING = EFFECTS.register("quarrying", () -> new FoodMobEffect(MobEffectCategory.BENEFICIAL, 0x9A9A9A));
    /** Axes chop what they're for 25% faster a level. */
    public static final DeferredHolder<MobEffect, MobEffect> LUMBERING = EFFECTS.register("lumbering", () -> new FoodMobEffect(MobEffectCategory.BENEFICIAL, 0x8A6A3A));
    /** Shovels dig what they're for 25% faster a level. */
    public static final DeferredHolder<MobEffect, MobEffect> DIGGING = EFFECTS.register("digging", () -> new FoodMobEffect(MobEffectCategory.BENEFICIAL, 0x7A5A3A));
    /** Hoes cut what they're for 25% faster a level. */
    public static final DeferredHolder<MobEffect, MobEffect> REAPING = EFFECTS.register("reaping", () -> new FoodMobEffect(MobEffectCategory.BENEFICIAL, 0xC8B04A));
    /** Starting to break a block switches to the best tool for it on the hotbar; a tool that breaks is replaced from the inventory. */
    public static final DeferredHolder<MobEffect, MobEffect> TOOL_SENSE = EFFECTS.register("tool_sense", () -> new FoodMobEffect(MobEffectCategory.BENEFICIAL, 0xC0C0C0));
    // Herbs: health
    /** Harmful effects take hold for half as long. */
    public static final DeferredHolder<MobEffect, MobEffect> PURIFYING = EFFECTS.register("purifying", () -> new FoodMobEffect(MobEffectCategory.BENEFICIAL, 0xB8F0C8));
    /** Dropping below a third of your health heals 2 hearts a level, once (the effect is used up). */
    public static final DeferredHolder<MobEffect, MobEffect> SECOND_WIND = EFFECTS.register("second_wind", () -> new FoodMobEffect(MobEffectCategory.BENEFICIAL, 0xFF8FA0));
    // Spices: attributes for you and your gear
    /** 2 more armour a level. */
    public static final DeferredHolder<MobEffect, MobEffect> HARDENED = EFFECTS.register("hardened", () -> new FoodMobEffect(MobEffectCategory.BENEFICIAL, 0xE8E8E0)
            .addAttributeModifier(Attributes.ARMOR, id("effect.hardened"), 2.0, AttributeModifier.Operation.ADD_VALUE));
    /** Attacks 10% faster a level. */
    public static final DeferredHolder<MobEffect, MobEffect> KEEN = EFFECTS.register("keen", () -> new FoodMobEffect(MobEffectCategory.BENEFICIAL, 0x3A332C)
            .addAttributeModifier(Attributes.ATTACK_SPEED, id("effect.keen"), 0.1, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
    /** Half a heart more damage a level. */
    public static final DeferredHolder<MobEffect, MobEffect> FIERY = EFFECTS.register("fiery", () -> new FoodMobEffect(MobEffectCategory.BENEFICIAL, 0xB5301E)
            .addAttributeModifier(Attributes.ATTACK_DAMAGE, id("effect.fiery"), 1.0, AttributeModifier.Operation.ADD_VALUE));
    /** Knocks back half as much again a level. */
    public static final DeferredHolder<MobEffect, MobEffect> FORCEFUL = EFFECTS.register("forceful", () -> new FoodMobEffect(MobEffectCategory.BENEFICIAL, 0xC9461F)
            .addAttributeModifier(Attributes.ATTACK_KNOCKBACK, id("effect.forceful"), 0.5, AttributeModifier.Operation.ADD_VALUE));
    /** 1 more armour toughness a level. */
    public static final DeferredHolder<MobEffect, MobEffect> GILDED = EFFECTS.register("gilded", () -> new FoodMobEffect(MobEffectCategory.BENEFICIAL, 0xD9A41E)
            .addAttributeModifier(Attributes.ARMOR_TOUGHNESS, id("effect.gilded"), 1.0, AttributeModifier.Operation.ADD_VALUE));

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(PCReferences.MODID, path);
    }

    public static void register(IEventBus eventBus) {
        EFFECTS.register(eventBus);
    }
}
