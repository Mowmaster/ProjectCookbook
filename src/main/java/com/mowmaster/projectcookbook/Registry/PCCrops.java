package com.mowmaster.projectcookbook.Registry;

import com.mowmaster.projectcookbook.Farming.FieldCropBlock;
import com.mowmaster.projectcookbook.Farming.PlantSeedItem;
import com.mowmaster.projectcookbook.Food.QualityScaledEffects;
import com.mowmaster.projectcookbook.PCReferences;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Field crops (Farming/FieldCropBlock), planted from seeds on farmland: garlic, onions, celery and rice are cut when ripe;
 * tomatoes, chili and cayenne peppers, black pepper and saffron are picked again and again. Their seeds turn up when
 * grass is broken (HerbEvents) and their produce crafts back into seeds. Peppers dry on a curing rack and grind in a
 * quern into spices; peppercorns grind into black pepper; saffron and rice are kept in the pantry as they are.
 */
public class PCCrops {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(PCReferences.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(PCReferences.MODID);

    /** The crops: their seeds' and plant's id, their produce's id, picked again (or cut), fully watered (rice), and food (or null). */
    public enum Crop {
        GARLIC("garlic", "garlic", false, false, 1, 0.1F),
        ONION("onion", "onion", false, false, 1, 0.2F),
        CELERY("celery", "celery", false, false, 1, 0.2F),
        RICE("rice", "rice", false, true, 0, 0),
        TOMATO("tomato", "tomato", true, false, 2, 0.3F),
        CHILI_PEPPER("chili_pepper", "chili_pepper", true, false, 1, 0.1F),
        CAYENNE_PEPPER("cayenne_pepper", "cayenne_pepper", true, false, 1, 0.1F),
        BLACK_PEPPER("black_pepper", "peppercorns", true, false, 0, 0),
        SAFFRON("saffron", "saffron", true, false, 0, 0);

        private final String id;
        private final String produce;
        private final boolean picked;
        private final boolean wet;
        private final int nutrition;
        private final float saturation;

        Crop(String id, String produce, boolean picked, boolean wet, int nutrition, float saturation) {
            this.id = id;
            this.produce = produce;
            this.picked = picked;
            this.wet = wet;
            this.nutrition = nutrition;
            this.saturation = saturation;
        }

        public String id() {
            return id;
        }

        public String produceId() {
            return produce;
        }

        public boolean picked() {
            return picked;
        }

        private @Nullable FoodProperties food() {
            return nutrition > 0 ? new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation).build() : null;
        }
    }

    public static final Map<Crop, DeferredBlock<FieldCropBlock>> PLANTS = new EnumMap<>(Crop.class);
    public static final Map<Crop, DeferredItem<PlantSeedItem>> SEEDS = new EnumMap<>(Crop.class);
    public static final Map<Crop, DeferredItem<Item>> PRODUCE = new EnumMap<>(Crop.class);

    static {
        for (Crop crop : Crop.values()) {
            FoodProperties food = crop.food();
            DeferredItem<Item> produce = ITEMS.registerSimpleItem(crop.produceId(), properties -> food == null ? properties
                    : properties.food(food, Consumables.defaultFood().onConsume(QualityScaledEffects.saturationOnly()).build()));
            PRODUCE.put(crop, produce);
            DeferredBlock<FieldCropBlock> plant = BLOCKS.registerBlock(crop.id() + "_crop",
                    properties -> new FieldCropBlock(() -> SEEDS.get(crop).get(), produce, crop.picked(), crop.wet, properties),
                    properties -> properties.mapColor(MapColor.PLANT).noCollision().randomTicks().instabreak().sound(SoundType.CROP).pushReaction(PushReaction.POPPED));
            PLANTS.put(crop, plant);
            SEEDS.put(crop, ITEMS.registerItem(crop.id() + "_seeds", properties -> new PlantSeedItem(() -> plant.get(), false, properties)));
        }
    }

    // Peppers dried and ground, and peppercorns ground: spices
    public static final DeferredItem<Item> DRIED_CHILI_PEPPER = ITEMS.registerSimpleItem("dried_chili_pepper");
    public static final DeferredItem<Item> CRUSHED_RED_PEPPER = ITEMS.registerSimpleItem("crushed_red_pepper");
    public static final DeferredItem<Item> DRIED_CAYENNE_PEPPER = ITEMS.registerSimpleItem("dried_cayenne_pepper");
    public static final DeferredItem<Item> CAYENNE_POWDER = ITEMS.registerSimpleItem("cayenne_powder");
    public static final DeferredItem<Item> GROUND_BLACK_PEPPER = ITEMS.registerSimpleItem("ground_black_pepper");

    // Produce cut on the cutting board, small enough for many to share a pot slot: slices and diced tomato, sliced and diced
    // onion, minced garlic, chopped celery, diced carrot. A board cuts the plain way by itself (slices; the only way for
    // garlic, celery and carrot); a cookbook recipe set on it cuts the other (diced).
    private static DeferredItem<Item> cut(String name, int nutrition) {
        return ITEMS.registerSimpleItem(name, properties -> properties.food(new FoodProperties.Builder().nutrition(nutrition).saturationModifier(0.1F).build(),
                Consumables.defaultFood().onConsume(QualityScaledEffects.saturationOnly()).build()));
    }

    public static final DeferredItem<Item> TOMATO_SLICES = cut("tomato_slices", 1);
    public static final DeferredItem<Item> DICED_TOMATOES = cut("diced_tomatoes", 1);
    public static final DeferredItem<Item> SLICED_ONION = cut("sliced_onion", 1);
    public static final DeferredItem<Item> DICED_ONION = cut("diced_onion", 1);
    public static final DeferredItem<Item> MINCED_GARLIC = cut("minced_garlic", 1);
    public static final DeferredItem<Item> CHOPPED_CELERY = cut("chopped_celery", 1);
    public static final DeferredItem<Item> DICED_CARROT = cut("diced_carrot", 1);

    public static List<DeferredItem<Item>> cutProduce() {
        return List.of(TOMATO_SLICES, DICED_TOMATOES, SLICED_ONION, DICED_ONION, MINCED_GARLIC, CHOPPED_CELERY, DICED_CARROT);
    }

    public static List<DeferredItem<? extends Item>> items() {
        List<DeferredItem<? extends Item>> items = new ArrayList<>();
        for (Crop crop : Crop.values()) items.addAll(List.of(SEEDS.get(crop), PRODUCE.get(crop)));
        items.addAll(List.of(DRIED_CHILI_PEPPER, CRUSHED_RED_PEPPER, DRIED_CAYENNE_PEPPER, CAYENNE_POWDER, GROUND_BLACK_PEPPER));
        items.addAll(cutProduce());
        return items;
    }

    public static void register(IEventBus eventBus) {
        BLOCKS.register(eventBus);
        ITEMS.register(eventBus);
    }
}
