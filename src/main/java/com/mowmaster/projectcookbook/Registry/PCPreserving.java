package com.mowmaster.projectcookbook.Registry;

import com.mowmaster.projectcookbook.Food.QualityScaledEffects;
import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Preserving.PreserversNotebookItem;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.item.component.Consumables;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.List;

/**
 * Preserving (part of Cooking): jams, jellies and fruit butters cooked in a cooking pot and served into glass bottles;
 * fruit dried on a curing rack (no salt); fruit simmered in syrup in a pot, then dried into candied fruit. The
 * Preserver's Notebook reads preserving and fermenting.
 */
public class PCPreserving {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(PCReferences.MODID);

    /** The HUD item for preserving and fermenting. */
    public static final DeferredItem<PreserversNotebookItem> PRESERVERS_NOTEBOOK = ITEMS.registerItem("preservers_notebook", PreserversNotebookItem::new,
            properties -> properties.stacksTo(1));

    private static Consumable food(float seconds) {
        return Consumables.defaultFood().consumeSeconds(seconds).onConsume(QualityScaledEffects.saturationOnly()).build();
    }

    private static FoodProperties nourishes(int nutrition, float saturation) {
        return new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation).build();
    }

    /** A jar (glass bottle) of jam, jelly or fruit butter: eaten by the spoonful, the bottle back. */
    private static DeferredItem<Item> jar(String name, int nutrition, float saturation) {
        return ITEMS.registerSimpleItem(name, properties -> properties.stacksTo(16).food(nourishes(nutrition, saturation), food(1.6F))
                .usingConvertsTo(Items.GLASS_BOTTLE).craftRemainder(Items.GLASS_BOTTLE));
    }

    private static DeferredItem<Item> snack(String name, int nutrition, float saturation, float seconds) {
        return ITEMS.registerSimpleItem(name, properties -> properties.food(nourishes(nutrition, saturation), food(seconds)));
    }

    // Jams and jellies
    public static final DeferredItem<Item> SWEET_BERRY_JAM = jar("sweet_berry_jam", 4, 0.4F);
    public static final DeferredItem<Item> GLOW_BERRY_JAM = jar("glow_berry_jam", 4, 0.4F);
    public static final DeferredItem<Item> APPLE_JELLY = jar("apple_jelly", 4, 0.4F);
    public static final DeferredItem<Item> MELON_JAM = jar("melon_jam", 4, 0.4F);
    // Fruit butters: cooked down long and slow, thicker and more filling
    public static final DeferredItem<Item> APPLE_BUTTER = jar("apple_butter", 5, 0.6F);
    public static final DeferredItem<Item> PUMPKIN_BUTTER = jar("pumpkin_butter", 5, 0.6F);

    // Dried fruit (curing rack, no salt): keeps, and more filling for its size
    public static final DeferredItem<Item> DRIED_APPLE = snack("dried_apple", 3, 0.6F, 1.2F);
    public static final DeferredItem<Item> DRIED_SWEET_BERRIES = snack("dried_sweet_berries", 2, 0.6F, 0.8F);
    public static final DeferredItem<Item> DRIED_GLOW_BERRIES = snack("dried_glow_berries", 2, 0.6F, 0.8F);
    public static final DeferredItem<Item> DRIED_MELON = snack("dried_melon", 2, 0.6F, 1.0F);

    // Candied fruit: simmered in syrup in a cooking pot, then dried on a curing rack
    public static final DeferredItem<Item> SYRUP_APPLE = snack("syrup_apple", 2, 0.2F, 1.6F);
    public static final DeferredItem<Item> SYRUP_MELON_RIND = snack("syrup_melon_rind", 1, 0.2F, 1.6F);
    public static final DeferredItem<Item> SYRUP_CHORUS_FRUIT = snack("syrup_chorus_fruit", 2, 0.2F, 1.6F);
    public static final DeferredItem<Item> CANDIED_APPLE = snack("candied_apple", 3, 0.4F, 0.8F);
    public static final DeferredItem<Item> CANDIED_MELON_RIND = snack("candied_melon_rind", 2, 0.4F, 0.8F);
    public static final DeferredItem<Item> CANDIED_CHORUS_FRUIT = snack("candied_chorus_fruit", 3, 0.4F, 0.8F);

    /** Everything, in the order shown. */
    public static List<DeferredItem<? extends Item>> all() {
        return List.of(PRESERVERS_NOTEBOOK, SWEET_BERRY_JAM, GLOW_BERRY_JAM, APPLE_JELLY, MELON_JAM, APPLE_BUTTER, PUMPKIN_BUTTER,
                DRIED_APPLE, DRIED_SWEET_BERRIES, DRIED_GLOW_BERRIES, DRIED_MELON,
                SYRUP_APPLE, SYRUP_MELON_RIND, SYRUP_CHORUS_FRUIT, CANDIED_APPLE, CANDIED_MELON_RIND, CANDIED_CHORUS_FRUIT);
    }

    /** The foods that get item models from their textures (textures/item/preserving/<name>). */
    public static List<DeferredItem<? extends Item>> foods() {
        return all().subList(1, all().size());
    }

    public static void register(IEventBus eventBus) {
        ITEMS.register(eventBus);
    }
}
