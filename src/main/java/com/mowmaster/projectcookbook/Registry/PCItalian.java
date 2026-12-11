package com.mowmaster.projectcookbook.Registry;

import com.mowmaster.projectcookbook.Food.QualityScaledEffects;
import com.mowmaster.projectcookbook.PCReferences;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.Consumables;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.List;

/**
 * Italian cooking (the Italian cookbook's dishes) and its bases: broth (a pot liquid, served into a bucket), tomato sauce
 * (served into a bottle); pizza and lasagna assembled raw in a mixing bowl and baked in an oven; carbonara, risotto and
 * ragù alla Bolognese from the pot, served in bowls; bistecca alla Fiorentina, a T-bone rubbed with Italian seasoning
 * and fried.
 */
public class PCItalian {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(PCReferences.MODID);

    private static net.minecraft.world.item.component.Consumable food() {
        return Consumables.defaultFood().onConsume(QualityScaledEffects.saturationOnly()).build();
    }

    private static FoodProperties nourishes(int nutrition, float saturation) {
        return new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation).build();
    }

    private static DeferredItem<Item> bowlDish(String name, int nutrition, float saturation) {
        return ITEMS.registerSimpleItem(name, properties -> properties.stacksTo(16).food(nourishes(nutrition, saturation), food())
                .usingConvertsTo(Items.BOWL).craftRemainder(Items.BOWL));
    }

    private static DeferredItem<Item> dish(String name, int nutrition, float saturation) {
        return ITEMS.registerSimpleItem(name, properties -> properties.food(nourishes(nutrition, saturation), food()));
    }

    // Bases
    public static final DeferredItem<Item> BROTH_BUCKET = ITEMS.registerSimpleItem("broth_bucket",
            properties -> properties.stacksTo(1).usingConvertsTo(Items.BUCKET).craftRemainder(Items.BUCKET));
    public static final DeferredItem<Item> TOMATO_SAUCE = ITEMS.registerSimpleItem("tomato_sauce",
            properties -> properties.stacksTo(16).food(nourishes(2, 0.3F), food()).usingConvertsTo(Items.GLASS_BOTTLE).craftRemainder(Items.GLASS_BOTTLE));

    // Assembled raw, then baked or fried
    public static final DeferredItem<Item> RAW_PIZZA = ITEMS.registerSimpleItem("raw_pizza");
    public static final DeferredItem<Item> RAW_LASAGNA = ITEMS.registerSimpleItem("raw_lasagna");
    public static final DeferredItem<Item> SEASONED_T_BONE = ITEMS.registerSimpleItem("seasoned_t_bone",
            properties -> properties.food(nourishes(4, 0.3F), food()));

    // The dishes
    public static final DeferredItem<Item> NEAPOLITAN_PIZZA = dish("neapolitan_pizza", 12, 0.8F);
    public static final DeferredItem<Item> LASAGNA = dish("lasagna", 14, 0.9F);
    public static final DeferredItem<Item> BISTECCA = dish("bistecca_alla_fiorentina", 12, 1.0F);
    public static final DeferredItem<Item> SPAGHETTI_CARBONARA = bowlDish("spaghetti_carbonara", 10, 0.8F);
    public static final DeferredItem<Item> RISOTTO = bowlDish("risotto", 9, 0.7F);
    public static final DeferredItem<Item> RAGU_BOLOGNESE = bowlDish("ragu_alla_bolognese", 11, 0.8F);

    public static List<DeferredItem<Item>> all() {
        return List.of(BROTH_BUCKET, TOMATO_SAUCE, RAW_PIZZA, RAW_LASAGNA, SEASONED_T_BONE, NEAPOLITAN_PIZZA, LASAGNA, BISTECCA,
                SPAGHETTI_CARBONARA, RISOTTO, RAGU_BOLOGNESE);
    }

    /** The finished dishes (served hot, plated). */
    public static List<DeferredItem<Item>> dishes() {
        return List.of(NEAPOLITAN_PIZZA, LASAGNA, BISTECCA, SPAGHETTI_CARBONARA, RISOTTO, RAGU_BOLOGNESE);
    }

    public static void register(IEventBus eventBus) {
        ITEMS.register(eventBus);
    }
}
