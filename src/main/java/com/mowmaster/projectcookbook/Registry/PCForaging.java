package com.mowmaster.projectcookbook.Registry;

import com.mowmaster.projectcookbook.Foraging.ForagingKnifeItem;
import com.mowmaster.projectcookbook.PCReferences;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.List;

/** Foraging: the knife (the foraging HUD item and harvesting tool), and the wild food it cuts. */
public class PCForaging {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(PCReferences.MODID);

    // Knives: half the damage of the same tier's butcher's knife and twice as fast; no durability, not enchantable.
    // Numbers are the total attack damage and attacks per second they show.
    public static final DeferredItem<ForagingKnifeItem> KNIFE_WOOD = knife("knife_wood", 2.0F, 3.6F, false);
    public static final DeferredItem<ForagingKnifeItem> KNIFE_STONE = knife("knife_stone", 2.5F, 3.6F, false);
    public static final DeferredItem<ForagingKnifeItem> KNIFE_COPPER = knife("knife_copper", 2.75F, 3.6F, false);
    public static final DeferredItem<ForagingKnifeItem> KNIFE_IRON = knife("knife_iron", 3.0F, 3.6F, false);
    public static final DeferredItem<ForagingKnifeItem> KNIFE_GOLD = knife("knife_gold", 3.5F, 6.0F, false);
    public static final DeferredItem<ForagingKnifeItem> KNIFE_NETHERITE = knife("knife_netherite", 4.0F, 3.6F, true);

    private static DeferredItem<ForagingKnifeItem> knife(String name, float damage, float speed, boolean fireResistant) {
        return ITEMS.registerItem(name, properties -> {
            properties.stacksTo(1).attributes(ForagingKnifeItem.attributes(damage, speed));
            if (fireResistant) properties.fireResistant();
            return new ForagingKnifeItem(properties);
        });
    }

    // ---- Wild food (Foraging/Forage: cut with a knife, or broken with one for a little more) ----

    private static net.minecraft.world.item.component.Consumable food(net.minecraft.world.item.consume_effects.ConsumeEffect... effects) {
        var builder = net.minecraft.world.item.component.Consumables.defaultFood().onConsume(com.mowmaster.projectcookbook.Food.QualityScaledEffects.saturationOnly());
        for (var effect : effects) builder.onConsume(effect);
        return builder.build();
    }

    private static DeferredItem<net.minecraft.world.item.Item> wild(String name, int nutrition, float saturation, net.minecraft.world.item.consume_effects.ConsumeEffect... effects) {
        return ITEMS.registerSimpleItem(name, properties -> properties.food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation).build(), food(effects)));
    }

    /** Eaten raw, some mushrooms make you ill: cook them first. */
    private static net.minecraft.world.item.consume_effects.ConsumeEffect ill(net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> effect, int seconds, float chance) {
        return new net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect(new net.minecraft.world.effect.MobEffectInstance(effect, seconds * 20), chance);
    }

    // Greens and herbs
    public static final DeferredItem<net.minecraft.world.item.Item> WILD_GREENS = wild("wild_greens", 2, 0.3F);
    public static final DeferredItem<net.minecraft.world.item.Item> FIDDLEHEADS = wild("fiddleheads", 2, 0.3F);
    public static final DeferredItem<net.minecraft.world.item.Item> DANDELION_GREENS = wild("dandelion_greens", 1, 0.3F);
    public static final DeferredItem<net.minecraft.world.item.Item> EDIBLE_FLOWERS = wild("edible_flowers", 1, 0.2F);
    public static final DeferredItem<net.minecraft.world.item.Item> SEA_GREENS = wild("sea_greens", 1, 0.3F);

    // Mushrooms: caps, raw (red and warped make you ill raw) and fried
    public static final DeferredItem<net.minecraft.world.item.Item> BROWN_MUSHROOM_CAP = wild("brown_mushroom_cap", 1, 0.2F);
    public static final DeferredItem<net.minecraft.world.item.Item> RED_MUSHROOM_CAP = wild("red_mushroom_cap", 1, 0.2F,
            ill(net.minecraft.world.effect.MobEffects.POISON, 5, 0.8F));
    public static final DeferredItem<net.minecraft.world.item.Item> CRIMSON_CAP = wild("crimson_cap", 1, 0.2F);
    public static final DeferredItem<net.minecraft.world.item.Item> WARPED_CAP = wild("warped_cap", 1, 0.2F,
            ill(net.minecraft.world.effect.MobEffects.NAUSEA, 10, 0.8F));
    public static final DeferredItem<net.minecraft.world.item.Item> COOKED_BROWN_MUSHROOM_CAP = wild("cooked_brown_mushroom_cap", 3, 0.5F);
    public static final DeferredItem<net.minecraft.world.item.Item> COOKED_RED_MUSHROOM_CAP = wild("cooked_red_mushroom_cap", 3, 0.5F);
    public static final DeferredItem<net.minecraft.world.item.Item> COOKED_CRIMSON_CAP = wild("cooked_crimson_cap", 3, 0.5F);
    public static final DeferredItem<net.minecraft.world.item.Item> COOKED_WARPED_CAP = wild("cooked_warped_cap", 3, 0.5F);

    // Nuts, cut from (natural) leaves and roasted in a pan: acorns are bitter raw
    public static final DeferredItem<net.minecraft.world.item.Item> ACORNS = wild("acorns", 1, 0.2F,
            ill(net.minecraft.world.effect.MobEffects.HUNGER, 10, 0.6F));
    public static final DeferredItem<net.minecraft.world.item.Item> PINE_NUTS = wild("pine_nuts", 1, 0.4F);
    public static final DeferredItem<net.minecraft.world.item.Item> BEECHNUTS = wild("beechnuts", 1, 0.4F);
    public static final DeferredItem<net.minecraft.world.item.Item> ROASTED_ACORNS = wild("roasted_acorns", 3, 0.6F);
    public static final DeferredItem<net.minecraft.world.item.Item> ROASTED_PINE_NUTS = wild("roasted_pine_nuts", 3, 0.7F);
    public static final DeferredItem<net.minecraft.world.item.Item> ROASTED_BEECHNUTS = wild("roasted_beechnuts", 3, 0.7F);

    // Shoots and pads: bamboo shoots are bitter raw; nopales (cactus pads) prickle raw
    public static final DeferredItem<net.minecraft.world.item.Item> BAMBOO_SHOOT = wild("bamboo_shoot", 1, 0.2F,
            ill(net.minecraft.world.effect.MobEffects.HUNGER, 10, 0.6F));
    public static final DeferredItem<net.minecraft.world.item.Item> COOKED_BAMBOO_SHOOT = wild("cooked_bamboo_shoot", 3, 0.5F);
    public static final DeferredItem<net.minecraft.world.item.Item> NOPAL = wild("nopal", 1, 0.2F,
            ill(net.minecraft.world.effect.MobEffects.INSTANT_DAMAGE, 0, 0.3F));
    public static final DeferredItem<net.minecraft.world.item.Item> GRILLED_NOPAL = wild("grilled_nopal", 3, 0.5F);
    public static final DeferredItem<net.minecraft.world.item.Item> SUGAR_CANE_ROOT = wild("sugar_cane_root", 2, 0.3F);
    public static final DeferredItem<net.minecraft.world.item.Item> LILY_PAD_STEM = wild("lily_pad_stem", 2, 0.3F);

    /** Every wild food, in the order shown. */
    public static List<DeferredItem<net.minecraft.world.item.Item>> wildFoods() {
        return List.of(WILD_GREENS, FIDDLEHEADS, DANDELION_GREENS, EDIBLE_FLOWERS, SEA_GREENS,
                BROWN_MUSHROOM_CAP, RED_MUSHROOM_CAP, CRIMSON_CAP, WARPED_CAP,
                COOKED_BROWN_MUSHROOM_CAP, COOKED_RED_MUSHROOM_CAP, COOKED_CRIMSON_CAP, COOKED_WARPED_CAP,
                ACORNS, PINE_NUTS, BEECHNUTS, ROASTED_ACORNS, ROASTED_PINE_NUTS, ROASTED_BEECHNUTS,
                BAMBOO_SHOOT, COOKED_BAMBOO_SHOOT, NOPAL, GRILLED_NOPAL, SUGAR_CANE_ROOT, LILY_PAD_STEM);
    }

    /** The nuts (protein and grain rather than vegetables). */
    public static List<DeferredItem<net.minecraft.world.item.Item>> nuts() {
        return List.of(ACORNS, PINE_NUTS, BEECHNUTS, ROASTED_ACORNS, ROASTED_PINE_NUTS, ROASTED_BEECHNUTS);
    }

    /** Every knife, worst to best. */
    public static List<DeferredItem<ForagingKnifeItem>> knives() {
        return List.of(KNIFE_WOOD, KNIFE_STONE, KNIFE_COPPER, KNIFE_IRON, KNIFE_GOLD, KNIFE_NETHERITE);
    }

    public static void register(IEventBus eventBus) {
        ITEMS.register(eventBus);
    }
}
