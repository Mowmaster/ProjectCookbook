package com.mowmaster.projectcookbook.Registry;

import com.mowmaster.projectcookbook.Farming.HerbBlock;
import com.mowmaster.projectcookbook.Farming.PlantSeedItem;
import com.mowmaster.projectcookbook.PCReferences;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Herbs (Farming/HerbBlock): each a plant grown from its seeds and cut with a foraging knife for fresh leaves, which dry
 * on a curing rack and grind in a quern into a spice for jars and racks (PantryIngredient). Their seeds turn up when
 * grass is broken (HerbEvents), and fresh leaves craft back into seeds.
 */
public class PCHerbs {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(PCReferences.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(PCReferences.MODID);

    /** The herbs: their colour (pantry jars, textures) and their letter on a pantry label. */
    public enum Herb {
        BASIL(0x3E8E3A, "b"),
        OREGANO(0x5D7F3B, "o"),
        ROSEMARY(0x4E6E5A, "r"),
        THYME(0x6B7F4E, "t"),
        PARSLEY(0x3FA34D, "p"),
        SAGE(0x8A9C82, "sg"),
        MARJORAM(0x7E9A5A, "m"),
        FENNEL(0x9BB86A, "fn");

        private final int color;
        private final String label;

        Herb(int color, String label) {
            this.color = color;
            this.label = label;
        }

        public String id() {
            return name().toLowerCase();
        }

        public int color() {
            return color;
        }

        public String label() {
            return label;
        }
    }

    public static final Map<Herb, DeferredBlock<HerbBlock>> PLANTS = new EnumMap<>(Herb.class);
    public static final Map<Herb, DeferredItem<PlantSeedItem>> SEEDS = new EnumMap<>(Herb.class);
    public static final Map<Herb, DeferredItem<Item>> FRESH = new EnumMap<>(Herb.class);
    public static final Map<Herb, DeferredItem<Item>> DRIED = new EnumMap<>(Herb.class);
    public static final Map<Herb, DeferredItem<Item>> CRUSHED = new EnumMap<>(Herb.class);

    static {
        for (Herb herb : Herb.values()) {
            String id = herb.id();
            DeferredItem<Item> fresh = ITEMS.registerSimpleItem("fresh_" + id);
            FRESH.put(herb, fresh);
            DRIED.put(herb, ITEMS.registerSimpleItem("dried_" + id));
            CRUSHED.put(herb, ITEMS.registerSimpleItem("crushed_" + id));
            DeferredBlock<HerbBlock> plant = BLOCKS.registerBlock(id, properties -> new HerbBlock(fresh, () -> SEEDS.get(herb).get(), properties),
                    properties -> properties.mapColor(MapColor.PLANT).noCollision().instabreak().randomTicks().sound(SoundType.CROP).pushReaction(PushReaction.POPPED));
            PLANTS.put(herb, plant);
            SEEDS.put(herb, ITEMS.registerItem(id + "_seeds", properties -> new PlantSeedItem(() -> plant.get(), false, properties)));
        }
    }

    public static List<DeferredItem<? extends Item>> items() {
        List<DeferredItem<? extends Item>> items = new ArrayList<>();
        for (Herb herb : Herb.values()) items.addAll(List.of(SEEDS.get(herb), FRESH.get(herb), DRIED.get(herb), CRUSHED.get(herb)));
        return items;
    }

    public static void register(IEventBus eventBus) {
        BLOCKS.register(eventBus);
        ITEMS.register(eventBus);
    }
}
