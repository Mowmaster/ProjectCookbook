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
        all.addAll(cuts());
        all.addAll(List.of(FISH_HEAD_SOUP, TURTLE_MEAT, COOKED_TURTLE_MEAT, TURTLE_SOUP));
        return all;
    }

    public static void register(IEventBus eventBus) {
        BLOCKS.register(eventBus);
        ITEMS.register(eventBus);
    }
}
