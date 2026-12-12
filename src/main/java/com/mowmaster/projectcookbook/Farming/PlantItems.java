package com.mowmaster.projectcookbook.Farming;

import com.mowmaster.projectcookbook.Registry.PCBrewing;
import com.mowmaster.projectcookbook.Registry.PCCooking;
import com.mowmaster.projectcookbook.Registry.PCCrops;
import com.mowmaster.projectcookbook.Registry.PCFarming;
import com.mowmaster.projectcookbook.Registry.PCHerbs;
import com.mowmaster.projectcookbook.Registry.PCPantry;
import com.mowmaster.projectcookbook.Registry.PCPreserving;
import net.minecraft.world.item.Item;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Our plants' items by kind, for the common tags (c:seeds, c:crops: PCItemTagProvider) and composting (vanilla's composter:
 * PlantComposting; our compost bin: projectcookbook:compostables). Each list holds suppliers, so it can be built before
 * the items exist.
 */
public final class PlantItems {
    private PlantItems() {}

    /** What's planted: seeds, the hops rhizome and grape cuttings. */
    public static List<Supplier<? extends Item>> seeds() {
        List<Supplier<? extends Item>> items = new ArrayList<>();
        items.addAll(PCCrops.SEEDS.values());
        items.addAll(PCHerbs.SEEDS.values());
        items.addAll(PCFarming.seeds());
        items.add(PCBrewing.HOPS_RHIZOME);
        items.add(PCBrewing.RED_GRAPE_CUTTING);
        items.add(PCBrewing.WHITE_GRAPE_CUTTING);
        return items;
    }

    /** What's harvested: produce and peppercorns, fresh herbs, hop cones and grapes. */
    public static List<Supplier<? extends Item>> crops() {
        List<Supplier<? extends Item>> items = new ArrayList<>();
        items.addAll(PCCrops.PRODUCE.values());
        items.addAll(PCHerbs.FRESH.values());
        items.add(PCBrewing.HOP_CONES);
        items.add(PCBrewing.RED_GRAPES);
        items.add(PCBrewing.WHITE_GRAPES);
        return items;
    }

    /** Fresh herbs (leafy: nitrogen in the compost bin). */
    public static List<Supplier<? extends Item>> freshHerbs() {
        return new ArrayList<>(PCHerbs.FRESH.values());
    }

    /** Dried and crushed herbs, and the pantry's mixed herbs (leafy: nitrogen). */
    public static List<Supplier<? extends Item>> driedHerbs() {
        List<Supplier<? extends Item>> items = new ArrayList<>();
        items.addAll(PCHerbs.DRIED.values());
        items.addAll(PCHerbs.CRUSHED.values());
        items.add(PCPantry.DRIED_HERBS);
        items.add(PCPantry.GROUND_HERBS);
        return items;
    }

    /** Spices: dried and ground peppers (seed and fruit: phosphorus). */
    public static List<Supplier<? extends Item>> spices() {
        return List.of(PCCrops.DRIED_CHILI_PEPPER, PCCrops.CRUSHED_RED_PEPPER, PCCrops.DRIED_CAYENNE_PEPPER, PCCrops.CAYENNE_POWDER, PCCrops.GROUND_BLACK_PEPPER);
    }

    /** Dried fruit, and cut produce (potassium). */
    public static List<Supplier<? extends Item>> driedAndCut() {
        List<Supplier<? extends Item>> items = new ArrayList<>();
        items.add(PCPreserving.DRIED_APPLE);
        items.add(PCPreserving.DRIED_SWEET_BERRIES);
        items.add(PCPreserving.DRIED_GLOW_BERRIES);
        items.add(PCPreserving.DRIED_MELON);
        items.addAll(PCCrops.cutProduce());
        items.add(PCCooking.APPLE_SLICE);
        return items;
    }
}
