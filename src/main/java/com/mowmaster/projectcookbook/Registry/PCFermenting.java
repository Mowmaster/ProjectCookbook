package com.mowmaster.projectcookbook.Registry;

import com.mowmaster.projectcookbook.Fermenting.VinegarItem;
import com.mowmaster.projectcookbook.Food.QualityScaledEffects;
import com.mowmaster.projectcookbook.PCReferences;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.TooltipDisplay;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.List;

/**
 * Fermented foods (Fermenting/): vinegars soured from finished brews in the jars (VinegarBatch), and the mother of
 * vinegar that starts them; fish sauce and brined fish (FishBatch); kvass, boza and tarhana (GrainBatch).
 * Pickled and fermented vegetables, eggs and mushrooms (PickleBatch, by projectcookbook:pickling).
 */
public class PCFermenting {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(PCReferences.MODID);

    /** A bottle of vinegar, named and coloured for its kind (projectcookbook:vinegar_kind). */
    public static final DeferredItem<VinegarItem> VINEGAR = ITEMS.registerItem("vinegar", VinegarItem::new, properties -> properties.stacksTo(16)
            .craftRemainder(Items.GLASS_BOTTLE).component(DataComponents.TOOLTIP_DISPLAY, TooltipDisplay.DEFAULT.withHidden(DataComponents.DYED_COLOR, true)));
    /** Grows on souring vinegar (the first bottle drawn brings it up): starts the next batch faster and better. */
    public static final DeferredItem<Item> MOTHER_OF_VINEGAR = ITEMS.registerSimpleItem("mother_of_vinegar");

    // Fermented fish (FishBatch)
    /** Drawn off fish fermented in salt: a seasoning. */
    public static final DeferredItem<Item> FISH_SAUCE = ITEMS.registerSimpleItem("fish_sauce", properties -> properties.stacksTo(16).craftRemainder(Items.GLASS_BOTTLE));
    /** Salmon brined until soft and sour (Norway). */
    public static final DeferredItem<Item> RAKFISK = ITEMS.registerSimpleItem("rakfisk", properties -> properties.food(
            new FoodProperties.Builder().nutrition(6).saturationModifier(0.8F).build(), Consumables.defaultFood().onConsume(QualityScaledEffects.saturationOnly()).build()));
    /** Cod brined until sour and pungent (Sweden): eating it sickens everyone else nearby. */
    public static final DeferredItem<com.mowmaster.projectcookbook.Fermenting.SurstrommingItem> SURSTROMMING = ITEMS.registerItem("surstromming",
            com.mowmaster.projectcookbook.Fermenting.SurstrommingItem::new, properties -> properties.food(
                    new FoodProperties.Builder().nutrition(6).saturationModifier(0.8F).build(), Consumables.defaultFood().onConsume(QualityScaledEffects.saturationOnly()).build()));

    // Fermented grain (GrainBatch)
    private static net.minecraft.world.item.component.Consumable food() {
        return Consumables.defaultFood().onConsume(QualityScaledEffects.saturationOnly()).build();
    }

    private static FoodProperties nourishes(int nutrition, float saturation) {
        return new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation).build();
    }

    /** Bread fermented in sweetened water (Russia): a tangy drink. */
    public static final DeferredItem<Item> KVASS = ITEMS.registerSimpleItem("kvass", properties -> properties.stacksTo(16)
            .food(nourishes(3, 0.4F), Consumables.defaultDrink().onConsume(QualityScaledEffects.saturationOnly()).build())
            .usingConvertsTo(Items.GLASS_BOTTLE).craftRemainder(Items.GLASS_BOTTLE));
    /** Crushed grain fermented thick (the Balkans, Turkey): a bowl of it. */
    public static final DeferredItem<Item> BOZA = ITEMS.registerSimpleItem("boza", properties -> properties.stacksTo(16)
            .food(nourishes(5, 0.5F), food()).usingConvertsTo(Items.BOWL).craftRemainder(Items.BOWL));
    /** Flour and yogurt fermented together (Turkey): dried on a curing rack into tarhana. */
    public static final DeferredItem<Item> TARHANA_DOUGH = ITEMS.registerSimpleItem("tarhana_dough");
    /** Dried tarhana: keeps a long time; cooked in a pot into soup. */
    public static final DeferredItem<Item> TARHANA = ITEMS.registerSimpleItem("tarhana");
    public static final DeferredItem<Item> TARHANA_SOUP = ITEMS.registerSimpleItem("tarhana_soup", properties -> properties.stacksTo(16)
            .food(nourishes(7, 0.7F), food()).usingConvertsTo(Items.BOWL).craftRemainder(Items.BOWL));

    // Pickles (PickleBatch): pickled in vinegar, or fermented in brine
    public static final DeferredItem<Item> PICKLED_BEETROOT = ITEMS.registerSimpleItem("pickled_beetroot", properties -> properties.food(nourishes(3, 0.5F), food()));
    public static final DeferredItem<Item> PICKLED_CARROTS = ITEMS.registerSimpleItem("pickled_carrots", properties -> properties.food(nourishes(3, 0.5F), food()));
    public static final DeferredItem<Item> FERMENTED_CARROTS = ITEMS.registerSimpleItem("fermented_carrots", properties -> properties.food(nourishes(4, 0.6F), food()));
    public static final DeferredItem<Item> PICKLED_EGG = ITEMS.registerSimpleItem("pickled_egg", properties -> properties.food(nourishes(4, 0.6F), food()));
    public static final DeferredItem<Item> PICKLED_MUSHROOMS = ITEMS.registerSimpleItem("pickled_mushrooms", properties -> properties.food(nourishes(2, 0.4F), food()));
    public static final DeferredItem<Item> PICKLED_MELON_RIND = ITEMS.registerSimpleItem("pickled_melon_rind", properties -> properties.food(nourishes(2, 0.4F), food()));
    public static final DeferredItem<Item> FERMENTED_KELP = ITEMS.registerSimpleItem("fermented_kelp", properties -> properties.food(nourishes(2, 0.5F), food()));

    /** Every pickle, for the creative tab and data. */
    public static List<DeferredItem<Item>> pickles() {
        return List.of(PICKLED_BEETROOT, PICKLED_CARROTS, FERMENTED_CARROTS, PICKLED_EGG, PICKLED_MUSHROOMS, PICKLED_MELON_RIND, FERMENTED_KELP);
    }

    /** Every fermenting item, for the creative tab. */
    public static List<DeferredItem<? extends Item>> all() {
        return List.of(MOTHER_OF_VINEGAR, VINEGAR, FISH_SAUCE, RAKFISK, SURSTROMMING, KVASS, BOZA, TARHANA_DOUGH, TARHANA, TARHANA_SOUP);
    }

    public static void register(IEventBus eventBus) {
        ITEMS.register(eventBus);
    }
}
