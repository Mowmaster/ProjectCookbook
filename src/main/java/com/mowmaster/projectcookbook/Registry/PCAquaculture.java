package com.mowmaster.projectcookbook.Registry;

import com.mowmaster.projectcookbook.Aquaculture.FishCut;
import com.mowmaster.projectcookbook.Aquaculture.FishKind;
import com.mowmaster.projectcookbook.Aquaculture.FishNetBlock;
import com.mowmaster.projectcookbook.Aquaculture.LandingNetItem;
import com.mowmaster.projectcookbook.PCReferences;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.List;

/**
 * Aquaculture (Aquaculture/): fish nets to pen fish in, the landing net (the Aquaculturist's tool: reads and scoops up
 * fish), fish food and fattening pellets; fish cuts from the meat hook (FishKind x FishCut) and fish head soup; turtle
 * meat and turtle soup.
 */
public class PCAquaculture {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(PCReferences.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(PCReferences.MODID);

    /** Hung like a pane: water passes, fish don't. */
    public static final DeferredBlock<FishNetBlock> FISH_NET = BLOCKS.registerBlock("fish_net", FishNetBlock::new,
            properties -> properties.mapColor(MapColor.WOOL).strength(0.4F).sound(SoundType.WOOL).noOcclusion());
    public static final DeferredItem<BlockItem> FISH_NET_ITEM = ITEMS.registerSimpleBlockItem("fish_net", FISH_NET);

    public static final DeferredItem<LandingNetItem> LANDING_NET = ITEMS.registerItem("landing_net", LandingNetItem::new, properties -> properties.stacksTo(1));
    // Fishing: tiered rods (the vanilla rod is left alone) and a tackle box for bait
    private static final java.util.Map<com.mowmaster.projectcookbook.Aquaculture.Fishing.RodTier, DeferredItem<com.mowmaster.projectcookbook.Aquaculture.Fishing.TieredRodItem>> RODS =
            new java.util.EnumMap<>(com.mowmaster.projectcookbook.Aquaculture.Fishing.RodTier.class);

    static {
        for (var tier : com.mowmaster.projectcookbook.Aquaculture.Fishing.RodTier.values()) {
            RODS.put(tier, ITEMS.registerItem(tier.getName() + "_fishing_rod", properties -> new com.mowmaster.projectcookbook.Aquaculture.Fishing.TieredRodItem(tier, properties),
                    properties -> properties.durability(tier.durability())));
        }
    }

    public static DeferredItem<com.mowmaster.projectcookbook.Aquaculture.Fishing.TieredRodItem> rod(com.mowmaster.projectcookbook.Aquaculture.Fishing.RodTier tier) {
        return RODS.get(tier);
    }

    /** Holds bait; rods take from it first. */
    public static final DeferredItem<com.mowmaster.projectcookbook.Aquaculture.Fishing.TackleBoxItem> TACKLE_BOX = ITEMS.registerItem("tackle_box",
            com.mowmaster.projectcookbook.Aquaculture.Fishing.TackleBoxItem::new, properties -> properties.stacksTo(1));

    /** A tagged fish's daily feed (protein, vegetable and grain). */
    public static final DeferredItem<Item> FISH_FOOD = ITEMS.registerSimpleItem("fish_food");
    /** Fattening feed for fish and turtles, alongside their daily feed. */
    public static final DeferredItem<Item> FISH_PELLETS = ITEMS.registerSimpleItem("fish_pellets");

    // ---- Fish cuts (FishKind x FishCut), raw and cooked ----

    private static final java.util.Map<FishKind, java.util.Map<FishCut, DeferredItem<Item>>> CUTS = new java.util.EnumMap<>(FishKind.class);
    private static final java.util.Map<FishKind, java.util.Map<FishCut, DeferredItem<Item>>> COOKED = new java.util.EnumMap<>(FishKind.class);

    private static net.minecraft.world.food.FoodProperties nourishes(int nutrition, float saturation) {
        return new net.minecraft.world.food.FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation).build();
    }

    private static net.minecraft.world.item.component.Consumable food() {
        return net.minecraft.world.item.component.Consumables.defaultFood().onConsume(com.mowmaster.projectcookbook.Food.QualityScaledEffects.saturationOnly()).build();
    }

    static {
        for (FishKind kind : FishKind.values()) {
            java.util.Map<FishCut, DeferredItem<Item>> raw = new java.util.EnumMap<>(FishCut.class), cooked = new java.util.EnumMap<>(FishCut.class);
            for (FishCut cut : FishCut.values()) {
                // A pufferfish's head and caviar poison as the whole fish does
                boolean poison = kind == FishKind.PUFFER && (cut == FishCut.HEAD || cut == FishCut.CAVIAR);
                net.minecraft.world.item.component.Consumable eaten = poison ? net.minecraft.world.item.component.Consumables.PUFFERFISH : food();
                raw.put(cut, ITEMS.registerSimpleItem(kind.getName() + "_" + cut.getName(), properties -> properties.food(nourishes(cut.nutrition(), cut.saturation()), eaten)));
                if (cut.cooks()) {
                    cooked.put(cut, ITEMS.registerSimpleItem("cooked_" + kind.getName() + "_" + cut.getName(),
                            properties -> properties.food(nourishes(cut.cookedNutrition(), cut.cookedSaturation()), food())));
                }
            }
            CUTS.put(kind, raw);
            COOKED.put(kind, cooked);
        }
    }

    public static DeferredItem<Item> cut(FishKind kind, FishCut cut) {
        return CUTS.get(kind).get(cut);
    }

    /** The cooked cut, for those that cook (bellies, fillets, tails), or null. */
    public static DeferredItem<Item> cooked(FishKind kind, FishCut cut) {
        return COOKED.get(kind).get(cut);
    }

    /** Fish heads simmered into soup (any fish's). */
    public static final DeferredItem<Item> FISH_HEAD_SOUP = ITEMS.registerSimpleItem("fish_head_soup", properties -> properties.stacksTo(16)
            .food(nourishes(8, 0.8F), food()).usingConvertsTo(net.minecraft.world.item.Items.BOWL).craftRemainder(net.minecraft.world.item.Items.BOWL));

    // ---- Turtles ----

    public static final DeferredItem<Item> TURTLE_MEAT = ITEMS.registerSimpleItem("turtle_meat", properties -> properties.food(nourishes(2, 0.3F), food()));
    public static final DeferredItem<Item> COOKED_TURTLE_MEAT = ITEMS.registerSimpleItem("cooked_turtle_meat", properties -> properties.food(nourishes(7, 0.8F), food()));
    public static final DeferredItem<Item> TURTLE_SOUP = ITEMS.registerSimpleItem("turtle_soup", properties -> properties.stacksTo(16)
            .food(nourishes(9, 0.9F), food()).usingConvertsTo(net.minecraft.world.item.Items.BOWL).craftRemainder(net.minecraft.world.item.Items.BOWL));

    // ---- Squid, glow squid, dolphins, frogs, axolotls, nautiluses ----

    /** Glowing for eating glow squid: cooked brings it out for longer; quality lengthens it (QualityScaledEffects). */
    private static net.minecraft.world.item.component.Consumable glowing(int seconds) {
        return net.minecraft.world.item.component.Consumables.defaultFood().onConsume(com.mowmaster.projectcookbook.Food.QualityScaledEffects.of(
                new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.GLOWING, seconds * 20), 1.0F)).build();
    }

    public static final int GLOW_RAW_SECONDS = 20;
    public static final int GLOW_COOKED_SECONDS = 60;

    public static final DeferredItem<Item> SQUID_MANTLE = ITEMS.registerSimpleItem("squid_mantle", properties -> properties.food(nourishes(2, 0.2F), food()));
    public static final DeferredItem<Item> COOKED_SQUID_MANTLE = ITEMS.registerSimpleItem("cooked_squid_mantle", properties -> properties.food(nourishes(6, 0.7F), food()));
    public static final DeferredItem<Item> SQUID_TENTACLES = ITEMS.registerSimpleItem("squid_tentacles", properties -> properties.food(nourishes(1, 0.2F), food()));
    public static final DeferredItem<Item> COOKED_SQUID_TENTACLES = ITEMS.registerSimpleItem("cooked_squid_tentacles", properties -> properties.food(nourishes(4, 0.6F), food()));
    public static final DeferredItem<Item> GLOW_SQUID_MANTLE = ITEMS.registerSimpleItem("glow_squid_mantle", properties -> properties.food(nourishes(2, 0.2F), glowing(GLOW_RAW_SECONDS)));
    public static final DeferredItem<Item> COOKED_GLOW_SQUID_MANTLE = ITEMS.registerSimpleItem("cooked_glow_squid_mantle", properties -> properties.food(nourishes(6, 0.7F), glowing(GLOW_COOKED_SECONDS)));
    public static final DeferredItem<Item> GLOW_SQUID_TENTACLES = ITEMS.registerSimpleItem("glow_squid_tentacles", properties -> properties.food(nourishes(1, 0.2F), glowing(GLOW_RAW_SECONDS)));
    public static final DeferredItem<Item> COOKED_GLOW_SQUID_TENTACLES = ITEMS.registerSimpleItem("cooked_glow_squid_tentacles", properties -> properties.food(nourishes(4, 0.6F), glowing(GLOW_COOKED_SECONDS)));
    public static final DeferredItem<Item> DOLPHIN_MEAT = ITEMS.registerSimpleItem("dolphin_meat", properties -> properties.food(nourishes(3, 0.3F), food()));
    public static final DeferredItem<Item> COOKED_DOLPHIN_MEAT = ITEMS.registerSimpleItem("cooked_dolphin_meat", properties -> properties.food(nourishes(8, 0.8F), food()));
    public static final DeferredItem<Item> FROG_LEGS = ITEMS.registerSimpleItem("frog_legs", properties -> properties.food(nourishes(1, 0.2F), food()));
    public static final DeferredItem<Item> COOKED_FROG_LEGS = ITEMS.registerSimpleItem("cooked_frog_legs", properties -> properties.food(nourishes(4, 0.7F), food()));
    public static final DeferredItem<Item> AXOLOTL_MEAT = ITEMS.registerSimpleItem("axolotl_meat", properties -> properties.food(nourishes(2, 0.2F), food()));
    public static final DeferredItem<Item> COOKED_AXOLOTL_MEAT = ITEMS.registerSimpleItem("cooked_axolotl_meat", properties -> properties.food(nourishes(5, 0.6F), food()));
    public static final DeferredItem<Item> NAUTILUS_MEAT = ITEMS.registerSimpleItem("nautilus_meat", properties -> properties.food(nourishes(2, 0.3F), food()));
    public static final DeferredItem<Item> COOKED_NAUTILUS_MEAT = ITEMS.registerSimpleItem("cooked_nautilus_meat", properties -> properties.food(nourishes(6, 0.7F), food()));

    // ---- From the sea: kelp and sea pickles ----

    /** Kelp dressed with vinegar. */
    public static final DeferredItem<Item> KELP_SALAD = ITEMS.registerSimpleItem("kelp_salad", properties -> properties.stacksTo(16)
            .food(nourishes(5, 0.6F), food()).usingConvertsTo(net.minecraft.world.item.Items.BOWL).craftRemainder(net.minecraft.world.item.Items.BOWL));
    /** Dried kelp crisped in oil with salt. */
    public static final DeferredItem<Item> SEAWEED_SNACKS = ITEMS.registerSimpleItem("seaweed_snacks", properties -> properties.food(nourishes(2, 0.3F), food()));
    /** Sea pickles pickled in vinegar (yes, really). */
    public static final DeferredItem<Item> PICKLED_SEA_PICKLES = ITEMS.registerSimpleItem("pickled_sea_pickles", properties -> properties.food(nourishes(3, 0.4F), food()));

    // ---- Sharks ----

    public static final DeferredItem<Item> SHARK_MEAT = ITEMS.registerSimpleItem("shark_meat", properties -> properties.food(nourishes(3, 0.3F), food()));
    public static final DeferredItem<Item> COOKED_SHARK_MEAT = ITEMS.registerSimpleItem("cooked_shark_meat", properties -> properties.food(nourishes(8, 0.8F), food()));
    /** For shark fin soup. */
    public static final DeferredItem<Item> SHARK_FIN = ITEMS.registerSimpleItem("shark_fin");
    public static final DeferredItem<Item> SHARK_FIN_SOUP = ITEMS.registerSimpleItem("shark_fin_soup", properties -> properties.stacksTo(16)
            .food(nourishes(10, 1.0F), food()).usingConvertsTo(net.minecraft.world.item.Items.BOWL).craftRemainder(net.minecraft.world.item.Items.BOWL));
    public static final DeferredItem<net.minecraft.world.item.SpawnEggItem> SHARK_SPAWN_EGG = ITEMS.registerItem("shark_spawn_egg", net.minecraft.world.item.SpawnEggItem::new,
            properties -> properties.spawnEgg(PCEntities.SHARK.get()));

    /** Each raw meat from the water's creatures and what it cooks into. */
    public static java.util.Map<DeferredItem<Item>, DeferredItem<Item>> creatureMeats() {
        java.util.Map<DeferredItem<Item>, DeferredItem<Item>> meats = new java.util.LinkedHashMap<>();
        meats.put(SQUID_MANTLE, COOKED_SQUID_MANTLE);
        meats.put(SQUID_TENTACLES, COOKED_SQUID_TENTACLES);
        meats.put(GLOW_SQUID_MANTLE, COOKED_GLOW_SQUID_MANTLE);
        meats.put(GLOW_SQUID_TENTACLES, COOKED_GLOW_SQUID_TENTACLES);
        meats.put(DOLPHIN_MEAT, COOKED_DOLPHIN_MEAT);
        meats.put(FROG_LEGS, COOKED_FROG_LEGS);
        meats.put(AXOLOTL_MEAT, COOKED_AXOLOTL_MEAT);
        meats.put(NAUTILUS_MEAT, COOKED_NAUTILUS_MEAT);
        meats.put(SHARK_MEAT, COOKED_SHARK_MEAT);
        return meats;
    }

    /** Every raw and cooked cut. */
    public static List<DeferredItem<Item>> cuts() {
        List<DeferredItem<Item>> all = new java.util.ArrayList<>();
        for (FishKind kind : FishKind.values()) {
            all.addAll(CUTS.get(kind).values());
            all.addAll(COOKED.get(kind).values());
        }
        return all;
    }

    public static List<DeferredItem<? extends Item>> all() {
        List<DeferredItem<? extends Item>> all = new java.util.ArrayList<>(List.of(LANDING_NET, FISH_NET_ITEM, FISH_FOOD, FISH_PELLETS));
        all.addAll(RODS.values());
        all.add(TACKLE_BOX);
        all.addAll(cuts());
        all.addAll(List.of(FISH_HEAD_SOUP, TURTLE_MEAT, COOKED_TURTLE_MEAT, TURTLE_SOUP));
        for (var meat : creatureMeats().entrySet()) {
            all.add(meat.getKey());
            all.add(meat.getValue());
        }
        all.addAll(List.of(KELP_SALAD, SEAWEED_SNACKS, PICKLED_SEA_PICKLES, SHARK_FIN, SHARK_FIN_SOUP, SHARK_SPAWN_EGG));
        return all;
    }

    public static void register(IEventBus eventBus) {
        BLOCKS.register(eventBus);
        ITEMS.register(eventBus);
    }
}
