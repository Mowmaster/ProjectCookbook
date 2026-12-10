package com.mowmaster.projectcookbook.Registry;

import com.mowmaster.projectcookbook.Dairy.ButterChurnBlock;
import com.mowmaster.projectcookbook.Dairy.CheesePressBlock;
import com.mowmaster.projectcookbook.Dairy.CheeseWheelItem;
import com.mowmaster.projectcookbook.Food.QualityScaledEffects;
import com.mowmaster.projectcookbook.PCReferences;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.List;

/**
 * Dairy (Dairy/): cream; cultured milks and creams made in fermenting and clay jars (DairyBatch), served in bowls and
 * bottles; strained curd cheeses; cultures (kefir grains, rennet); butter from the churn; and cheese from the press,
 * aged as wheels and cut into wedges.
 */
public class PCDairy {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(PCReferences.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(PCReferences.MODID);

    private static Consumable food() {
        return Consumables.defaultFood().onConsume(QualityScaledEffects.saturationOnly()).build();
    }

    private static Consumable drink() {
        return Consumables.defaultDrink().onConsume(QualityScaledEffects.saturationOnly()).build();
    }

    private static FoodProperties nourishes(int nutrition, float saturation) {
        return new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation).build();
    }

    /** A bowl of something (the bowl comes back, eaten or used as a culture in crafting). */
    private static DeferredItem<Item> bowl(String name, int nutrition, float saturation) {
        return ITEMS.registerSimpleItem(name, properties -> properties.stacksTo(16).food(nourishes(nutrition, saturation), food())
                .usingConvertsTo(Items.BOWL).craftRemainder(Items.BOWL));
    }

    /** A bottle of something to drink (the bottle comes back). */
    private static DeferredItem<Item> bottle(String name, int nutrition, float saturation) {
        return ITEMS.registerSimpleItem(name, properties -> properties.stacksTo(16).food(nourishes(nutrition, saturation), drink())
                .usingConvertsTo(Items.GLASS_BOTTLE).craftRemainder(Items.GLASS_BOTTLE));
    }

    /** Skimmed off fresh milk (a glass bottle on a jar of it): for sour cream, crème fraîche and butter. */
    public static final DeferredItem<Item> CREAM = ITEMS.registerSimpleItem("cream", properties -> properties.stacksTo(16).craftRemainder(Items.GLASS_BOTTLE));

    // Cultured, from the jars
    public static final DeferredItem<Item> YOGURT = bowl("yogurt", 4, 0.4F);
    public static final DeferredItem<Item> SOUR_CREAM = bowl("sour_cream", 2, 0.3F);
    public static final DeferredItem<Item> CREME_FRAICHE = bowl("creme_fraiche", 3, 0.3F);
    public static final DeferredItem<Item> KEFIR = bottle("kefir", 3, 0.4F);
    public static final DeferredItem<Item> FILMJOLK = bottle("filmjolk", 3, 0.3F);
    public static final DeferredItem<Item> AMASI = bottle("amasi", 3, 0.4F);
    public static final DeferredItem<Item> KUMIS = bottle("kumis", 3, 0.3F);
    // Strained
    public static final DeferredItem<Item> SKYR = bowl("skyr", 5, 0.6F);
    public static final DeferredItem<Item> LABNEH = bowl("labneh", 5, 0.6F);
    public static final DeferredItem<Item> QUARK = bowl("quark", 4, 0.5F);
    public static final DeferredItem<Item> COTTAGE_CHEESE = bowl("cottage_cheese", 4, 0.5F);
    /** Strained from curdled milk: pressed into cheese. */
    public static final DeferredItem<Item> CURDS = ITEMS.registerSimpleItem("curds", properties -> properties.food(nourishes(2, 0.2F), food()));

    // Cultures
    /** Grow in naturally soured milk now and then; culture kefir, and come back from it (sometimes more of them). */
    public static final DeferredItem<Item> KEFIR_GRAINS = ITEMS.registerSimpleItem("kefir_grains");
    /** From skinning a calf or lamb (not grown animals): curdles milk for cheese. */
    public static final DeferredItem<Item> RENNET = ITEMS.registerSimpleItem("rennet");

    // Churned
    public static final DeferredItem<Item> BUTTER = ITEMS.registerSimpleItem("butter", properties -> properties.food(nourishes(2, 0.4F), food()));
    public static final DeferredItem<Item> CULTURED_BUTTER = ITEMS.registerSimpleItem("cultured_butter", properties -> properties.food(nourishes(2, 0.5F), food()));
    public static final DeferredItem<Item> BUTTERMILK = bottle("buttermilk", 2, 0.3F);

    // Drinks
    public static final DeferredItem<Item> LASSI = bottle("lassi", 4, 0.5F);
    public static final DeferredItem<Item> AYRAN = bottle("ayran", 3, 0.4F);

    // Cheese
    public static final DeferredItem<CheeseWheelItem> CHEESE_WHEEL = ITEMS.registerItem("cheese_wheel", CheeseWheelItem::new, properties -> properties.stacksTo(16)
            .component(net.minecraft.core.component.DataComponents.TOOLTIP_DISPLAY, net.minecraft.world.item.component.TooltipDisplay.DEFAULT.withHidden(net.minecraft.core.component.DataComponents.DYED_COLOR, true)));
    public static final DeferredItem<Item> CHEESE_WEDGE = ITEMS.registerSimpleItem("cheese_wedge", properties -> properties.food(nourishes(3, 0.6F), food()));
    /** From a blue cheese wheel. */
    public static final DeferredItem<Item> BLUE_CHEESE_WEDGE = ITEMS.registerSimpleItem("blue_cheese_wedge", properties -> properties.food(nourishes(3, 0.7F), food()));
    /** Blue mould spores (from bread and a brown mushroom, or crumbled blue cheese): rubbed into a young wheel, then pierced, makes blue cheese. */
    // Italian cheeses: Romano wedges (from a double-salted wheel), mozzarella (curds stretched in hot water), and
    // ricotta (milk curdled with vinegar), the last two made in a pot from the Italian cookbook
    public static final DeferredItem<Item> ROMANO_WEDGE = ITEMS.registerSimpleItem("romano_wedge", properties -> properties.food(nourishes(3, 0.7F), food()));
    public static final DeferredItem<Item> MOZZARELLA = ITEMS.registerSimpleItem("mozzarella", properties -> properties.food(nourishes(3, 0.5F), food()));
    public static final DeferredItem<Item> RICOTTA = ITEMS.registerSimpleItem("ricotta", properties -> properties.food(nourishes(3, 0.4F), food()));

    public static final DeferredItem<Item> BLUE_MOULD = ITEMS.registerSimpleItem("blue_mould");

    /** Reads jars of milk or cream, the churn and the press (Dairy/DairyThermometerItem). */
    public static final DeferredItem<com.mowmaster.projectcookbook.Dairy.DairyThermometerItem> DAIRY_THERMOMETER = ITEMS.registerItem("dairy_thermometer",
            com.mowmaster.projectcookbook.Dairy.DairyThermometerItem::new, properties -> properties.stacksTo(1));

    // Blocks
    public static final DeferredBlock<ButterChurnBlock> BUTTER_CHURN = BLOCKS.registerBlock("butter_churn", ButterChurnBlock::new,
            properties -> properties.mapColor(MapColor.WOOD).strength(1.5F).sound(SoundType.WOOD).noOcclusion());
    /** A cask and a stick: named and tinted for the cask's wood (projectcookbook:wood). */
    public static final DeferredItem<com.mowmaster.projectcookbook.Dairy.ButterChurnItem> BUTTER_CHURN_ITEM = ITEMS.registerItem("butter_churn",
            properties -> new com.mowmaster.projectcookbook.Dairy.ButterChurnItem(BUTTER_CHURN.get(), properties),
            properties -> PCArborist.woodTinted(properties.useBlockDescriptionPrefix()));
    public static final DeferredBlock<CheesePressBlock> CHEESE_PRESS = BLOCKS.registerBlock("cheese_press", CheesePressBlock::new,
            properties -> properties.mapColor(MapColor.WOOD).strength(2.0F).sound(SoundType.WOOD).noOcclusion());
    public static final DeferredItem<BlockItem> CHEESE_PRESS_ITEM = ITEMS.registerSimpleBlockItem("cheese_press", CHEESE_PRESS);

    /** Every dairy item, for the creative tab. */
    public static List<DeferredItem<? extends Item>> all() {
        return List.of(DAIRY_THERMOMETER, BUTTER_CHURN_ITEM, CHEESE_PRESS_ITEM, CREAM, KEFIR_GRAINS, RENNET, YOGURT, SKYR, LABNEH, SOUR_CREAM, CREME_FRAICHE, QUARK, COTTAGE_CHEESE,
                KEFIR, FILMJOLK, AMASI, KUMIS, BUTTERMILK, LASSI, AYRAN, BUTTER, CULTURED_BUTTER, CURDS, CHEESE_WHEEL, CHEESE_WEDGE, BLUE_MOULD, BLUE_CHEESE_WEDGE, ROMANO_WEDGE, MOZZARELLA, RICOTTA);
    }

    public static void register(IEventBus eventBus) {
        BLOCKS.register(eventBus);
        ITEMS.register(eventBus);
    }
}
