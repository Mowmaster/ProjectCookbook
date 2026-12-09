package com.mowmaster.projectcookbook.Registry;

import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Pantry.MeasuringToolItem;
import com.mowmaster.projectcookbook.Pantry.SpiceJarItem;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.List;

/**
 * The pantry: measuring spoons and cups, spice jars (and, next, spice racks, canisters and storage bags) for keeping
 * and measuring spices, flours, sugars and the like (Pantry/).
 */
public class PCPantry {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(PCReferences.MODID);

    // Measuring tools: their measure, and what they hold heaped (scooped)
    public static final DeferredItem<MeasuringToolItem> MEASURING_SPOON_SM = tool("measuring_spoon_sm", 1, 2);
    public static final DeferredItem<MeasuringToolItem> MEASURING_SPOON_LG = tool("measuring_spoon_lg", 2, 3);
    public static final DeferredItem<MeasuringToolItem> MEASURING_CUP_SM = tool("measuring_cup_sm", 4, 5);
    public static final DeferredItem<MeasuringToolItem> MEASURING_CUP_MD = tool("measuring_cup_md", 8, 10);
    public static final DeferredItem<MeasuringToolItem> MEASURING_CUP_LG = tool("measuring_cup_lg", 16, 20);

    // Spice jars: small 8 units, large 32
    public static final DeferredItem<SpiceJarItem> SPICE_JAR_SM = ITEMS.registerItem("spice_jar_sm", properties -> new SpiceJarItem(8, properties), properties -> properties.stacksTo(16));
    public static final DeferredItem<SpiceJarItem> SPICE_JAR_LG = ITEMS.registerItem("spice_jar_lg", properties -> new SpiceJarItem(32, properties), properties -> properties.stacksTo(16));

    private static DeferredItem<MeasuringToolItem> tool(String name, int base, int scoop) {
        return ITEMS.registerItem(name, properties -> new MeasuringToolItem(base, scoop, properties), properties -> properties.stacksTo(1));
    }

    public static List<DeferredItem<MeasuringToolItem>> measuringTools() {
        return List.of(MEASURING_SPOON_SM, MEASURING_SPOON_LG, MEASURING_CUP_SM, MEASURING_CUP_MD, MEASURING_CUP_LG);
    }

    public static List<DeferredItem<SpiceJarItem>> spiceJars() {
        return List.of(SPICE_JAR_SM, SPICE_JAR_LG);
    }

    public static void register(IEventBus eventBus) {
        ITEMS.register(eventBus);
    }
}
