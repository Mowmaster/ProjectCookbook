package com.mowmaster.projectcookbook.Registry;

import com.mowmaster.projectcookbook.Brewing.DrinkItem;
import com.mowmaster.projectcookbook.Brewing.FermentingJarBlock;
import com.mowmaster.projectcookbook.Brewing.HydrometerItem;
import com.mowmaster.projectcookbook.PCReferences;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Brewing: hops, malt and wort for beer; the fermenting jar, yeast (a yeast log is natural yeast; a fermented spider eye is regular yeast), the
 * hydrometer, filter cloth, and bottled drinks.
 */
public class PCBrewing {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(PCReferences.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(PCReferences.MODID);

    public static final DeferredBlock<FermentingJarBlock> FERMENTING_JAR = BLOCKS.registerBlock("fermenting_jar", FermentingJarBlock::new,
            properties -> properties.mapColor(MapColor.NONE).strength(0.5F).sound(SoundType.GLASS).noOcclusion());
    public static final DeferredItem<BlockItem> FERMENTING_JAR_ITEM = ITEMS.registerSimpleBlockItem("fermenting_jar", FERMENTING_JAR);

    /** Crushes fruit (jump on it, or click it) for the fruit press. */
    public static final DeferredBlock<com.mowmaster.projectcookbook.Brewing.CrushingTubBlock> CRUSHING_TUB = BLOCKS.registerBlock("crushing_tub", com.mowmaster.projectcookbook.Brewing.CrushingTubBlock::new,
            properties -> properties.mapColor(MapColor.WOOD).strength(1.5F).sound(SoundType.WOOD).noOcclusion());
    public static final DeferredItem<BlockItem> CRUSHING_TUB_ITEM = ITEMS.registerSimpleBlockItem("crushing_tub", CRUSHING_TUB);
    /** Presses crushed fruit into the fermenting jar below. */
    public static final DeferredBlock<com.mowmaster.projectcookbook.Brewing.FruitPressBlock> FRUIT_PRESS = BLOCKS.registerBlock("fruit_press", com.mowmaster.projectcookbook.Brewing.FruitPressBlock::new,
            properties -> properties.mapColor(MapColor.WOOD).strength(1.5F).sound(SoundType.WOOD).noOcclusion());
    public static final DeferredItem<BlockItem> FRUIT_PRESS_ITEM = ITEMS.registerSimpleBlockItem("fruit_press", FRUIT_PRESS);
    public static final DeferredItem<Item> CRUSHED_APPLES = ITEMS.registerSimpleItem("crushed_apples");
    /** What's left of pressed fruit: compost (and later, grappa). */
    public static final DeferredItem<Item> POMACE = ITEMS.registerSimpleItem("pomace");

    // ---- Beer: hops, malt, wort ----

    /** Hops: a vine climbing up from the soil (its growing top; HOPS_PLANT is the rest of it), ripening cones. */
    public static final DeferredBlock<com.mowmaster.projectcookbook.Brewing.HopsBlock> HOPS = BLOCKS.registerBlock("hops", com.mowmaster.projectcookbook.Brewing.HopsBlock::new,
            properties -> properties.mapColor(MapColor.PLANT).noCollision().randomTicks().instabreak().sound(SoundType.CAVE_VINES)
                    .pushReaction(net.minecraft.world.level.material.PushReaction.POPPED));
    public static final DeferredBlock<com.mowmaster.projectcookbook.Brewing.HopsPlantBlock> HOPS_PLANT = BLOCKS.registerBlock("hops_plant", com.mowmaster.projectcookbook.Brewing.HopsPlantBlock::new,
            properties -> properties.mapColor(MapColor.PLANT).noCollision().randomTicks().instabreak().sound(SoundType.CAVE_VINES)
                    .pushReaction(net.minecraft.world.level.material.PushReaction.POPPED));
    /** Plants hops (on farmland, a fertilizer block, or dirt). Found in grass. */
    public static final DeferredItem<com.mowmaster.projectcookbook.Farming.PlantSeedItem> HOPS_RHIZOME = ITEMS.registerItem("hops_rhizome",
            properties -> new com.mowmaster.projectcookbook.Farming.PlantSeedItem(() -> HOPS.get(), false, properties));
    public static final DeferredItem<Item> HOP_CONES = ITEMS.registerSimpleItem("hop_cones");
    /** Wheat sprouted in a fermenting jar of water (2 days). */
    public static final DeferredItem<Item> MALT = ITEMS.registerSimpleItem("malt");
    /** Wheat from the crushing tub: brews a weaker wort than crushed malt. */
    public static final DeferredItem<Item> CRUSHED_GRAIN = ITEMS.registerSimpleItem("crushed_grain");
    public static final DeferredItem<Item> CRUSHED_MALT = ITEMS.registerSimpleItem("crushed_malt");
    /** Boiled in a pot from crushed malt or grain (hops and spices go in during the boil), served into a bucket. */
    public static final DeferredItem<com.mowmaster.projectcookbook.Brewing.WortBucketItem> WORT_BUCKET = ITEMS.registerItem("wort_bucket", com.mowmaster.projectcookbook.Brewing.WortBucketItem::new,
            properties -> properties.stacksTo(1)
                    .component(DataComponents.USE_REMAINDER, new net.minecraft.world.item.component.UseRemainder(new net.minecraft.world.item.ItemStackTemplate(net.minecraft.world.item.Items.BUCKET))));

    /** Natural yeast: a log with mushrooms growing on it. */
    public static final DeferredItem<Item> YEAST_LOG = ITEMS.registerSimpleItem("yeast_log");
    public static final DeferredItem<HydrometerItem> HYDROMETER = ITEMS.registerItem("hydrometer", HydrometerItem::new, properties -> properties.stacksTo(1));
    /** Filters a finished brew (used up). */
    public static final DeferredItem<Item> FILTER_CLOTH = ITEMS.registerSimpleItem("filter_cloth");

    /** A bottle of a finished drink (projectcookbook:drink), tinted its colour. */
    public static final DeferredItem<DrinkItem> DRINK_BOTTLE = ITEMS.registerItem("drink_bottle", DrinkItem::new,
            properties -> properties.stacksTo(16).component(DataComponents.TOOLTIP_DISPLAY, TooltipDisplay.DEFAULT.withHidden(DataComponents.DYED_COLOR, true)));

    /** A bucket of a finished drink, to fill a cask with. */
    public static final DeferredItem<com.mowmaster.projectcookbook.Brewing.DrinkBucketItem> DRINK_BUCKET = ITEMS.registerItem("drink_bucket", com.mowmaster.projectcookbook.Brewing.DrinkBucketItem::new,
            properties -> properties.stacksTo(1)
                    .component(DataComponents.TOOLTIP_DISPLAY, TooltipDisplay.DEFAULT.withHidden(DataComponents.DYED_COLOR, true)));

    // ---- The drink fluid: what pipes carry out of (and into) casks; each stack carries its drink (projectcookbook:drink) ----

    public static final DeferredRegister<net.neoforged.neoforge.fluids.FluidType> FLUID_TYPES = DeferredRegister.create(net.neoforged.neoforge.registries.NeoForgeRegistries.Keys.FLUID_TYPES, PCReferences.MODID);
    public static final DeferredRegister<net.minecraft.world.level.material.Fluid> FLUIDS = DeferredRegister.create(net.minecraft.core.registries.Registries.FLUID, PCReferences.MODID);

    public static final net.neoforged.neoforge.registries.DeferredHolder<net.neoforged.neoforge.fluids.FluidType, net.neoforged.neoforge.fluids.FluidType> DRINK_FLUID_TYPE = FLUID_TYPES.register("drink",
            () -> new net.neoforged.neoforge.fluids.FluidType(net.neoforged.neoforge.fluids.FluidType.Properties.create().descriptionId("fluid." + PCReferences.MODID + ".drink").density(1000).viscosity(1200)));
    public static final net.neoforged.neoforge.registries.DeferredHolder<net.minecraft.world.level.material.Fluid, net.neoforged.neoforge.fluids.BaseFlowingFluid.Source> DRINK_FLUID = FLUIDS.register("drink",
            () -> new net.neoforged.neoforge.fluids.BaseFlowingFluid.Source(drinkFluidProperties()));
    public static final net.neoforged.neoforge.registries.DeferredHolder<net.minecraft.world.level.material.Fluid, net.neoforged.neoforge.fluids.BaseFlowingFluid.Flowing> DRINK_FLOWING = FLUIDS.register("flowing_drink",
            () -> new net.neoforged.neoforge.fluids.BaseFlowingFluid.Flowing(drinkFluidProperties()));

    private static net.neoforged.neoforge.fluids.BaseFlowingFluid.Properties drinkFluidProperties() {
        return new net.neoforged.neoforge.fluids.BaseFlowingFluid.Properties(DRINK_FLUID_TYPE, DRINK_FLUID, DRINK_FLOWING);
    }

    public static void register(IEventBus eventBus) {
        BLOCKS.register(eventBus);
        ITEMS.register(eventBus);
        FLUID_TYPES.register(eventBus);
        FLUIDS.register(eventBus);
        eventBus.addListener(PCBrewing::registerCapabilities);
    }

    /** Pipes can fill casks with the drink fluid, and draw it (aged) out of them. */
    private static void registerCapabilities(net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(net.neoforged.neoforge.capabilities.Capabilities.Fluid.BLOCK, PCBlockEntities.CASK.get(), (cask, side) -> cask.tank());
    }
}
