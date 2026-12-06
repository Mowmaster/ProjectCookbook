package com.mowmaster.projectcookbook.Registry;

import com.mowmaster.projectcookbook.Brewing.ClimbingVineBlock;
import com.mowmaster.projectcookbook.Brewing.ClimbingVinePlantBlock;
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
    public static final DeferredBlock<ClimbingVineBlock> HOPS = BLOCKS.registerBlock("hops",
            properties -> new ClimbingVineBlock(properties, () -> PCBrewing.HOPS_PLANT.get(), () -> PCBrewing.HOP_CONES.get(), () -> PCBrewing.HOPS_RHIZOME.get(), 4, 2), PCBrewing::vineProperties);
    public static final DeferredBlock<ClimbingVinePlantBlock> HOPS_PLANT = BLOCKS.registerBlock("hops_plant",
            properties -> new ClimbingVinePlantBlock(properties, () -> PCBrewing.HOPS.get()), PCBrewing::vineProperties);
    /** Plants hops (on farmland, a fertilizer block, or dirt). Found in grass. */
    public static final DeferredItem<com.mowmaster.projectcookbook.Farming.PlantSeedItem> HOPS_RHIZOME = ITEMS.registerItem("hops_rhizome",
            properties -> new com.mowmaster.projectcookbook.Farming.PlantSeedItem(() -> PCBrewing.HOPS.get(), false, properties));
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

    // ---- Wine: grape vines, crushed fruit, the clay jar ----

    /** Red and white grape vines: climbing vines like hops, a little shorter. */
    public static final DeferredBlock<ClimbingVineBlock> RED_GRAPE_VINE = BLOCKS.registerBlock("red_grape_vine",
            properties -> new ClimbingVineBlock(properties, () -> PCBrewing.RED_GRAPE_VINE_PLANT.get(), () -> PCBrewing.RED_GRAPES.get(), () -> PCBrewing.RED_GRAPE_CUTTING.get(), 3, 3), PCBrewing::vineProperties);
    public static final DeferredBlock<ClimbingVinePlantBlock> RED_GRAPE_VINE_PLANT = BLOCKS.registerBlock("red_grape_vine_plant",
            properties -> new ClimbingVinePlantBlock(properties, () -> PCBrewing.RED_GRAPE_VINE.get()), PCBrewing::vineProperties);
    public static final DeferredBlock<ClimbingVineBlock> WHITE_GRAPE_VINE = BLOCKS.registerBlock("white_grape_vine",
            properties -> new ClimbingVineBlock(properties, () -> PCBrewing.WHITE_GRAPE_VINE_PLANT.get(), () -> PCBrewing.WHITE_GRAPES.get(), () -> PCBrewing.WHITE_GRAPE_CUTTING.get(), 3, 3), PCBrewing::vineProperties);
    public static final DeferredBlock<ClimbingVinePlantBlock> WHITE_GRAPE_VINE_PLANT = BLOCKS.registerBlock("white_grape_vine_plant",
            properties -> new ClimbingVinePlantBlock(properties, () -> PCBrewing.WHITE_GRAPE_VINE.get()), PCBrewing::vineProperties);
    public static final DeferredItem<Item> RED_GRAPES = ITEMS.registerSimpleItem("red_grapes",
            properties -> properties.food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(2).saturationModifier(0.1F).build()));
    public static final DeferredItem<Item> WHITE_GRAPES = ITEMS.registerSimpleItem("white_grapes",
            properties -> properties.food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(2).saturationModifier(0.1F).build()));
    /** Plant grape vines (on farmland, a fertilizer block, or dirt). Found in grass, or from grapes. */
    public static final DeferredItem<com.mowmaster.projectcookbook.Farming.PlantSeedItem> RED_GRAPE_CUTTING = ITEMS.registerItem("red_grape_cutting",
            properties -> new com.mowmaster.projectcookbook.Farming.PlantSeedItem(() -> PCBrewing.RED_GRAPE_VINE.get(), false, properties));
    public static final DeferredItem<com.mowmaster.projectcookbook.Farming.PlantSeedItem> WHITE_GRAPE_CUTTING = ITEMS.registerItem("white_grape_cutting",
            properties -> new com.mowmaster.projectcookbook.Farming.PlantSeedItem(() -> PCBrewing.WHITE_GRAPE_VINE.get(), false, properties));
    /** Grape and berry must from the crushing tub: red grapes and berries ferment on their skins in the jar; white grapes are pressed first. */
    public static final DeferredItem<Item> CRUSHED_RED_GRAPES = ITEMS.registerSimpleItem("crushed_red_grapes");
    public static final DeferredItem<Item> CRUSHED_WHITE_GRAPES = ITEMS.registerSimpleItem("crushed_white_grapes");
    public static final DeferredItem<Item> CRUSHED_SWEET_BERRIES = ITEMS.registerSimpleItem("crushed_sweet_berries");
    public static final DeferredItem<Item> CRUSHED_GLOW_BERRIES = ITEMS.registerSimpleItem("crushed_glow_berries");
    /**
     * A clay jar: a fermenting jar of clay. Wine fermented in it is a little rougher; sealed (a clay ball) it rests a
     * finished wine (6 to 12 days), which a glass jar can't.
     */
    public static final DeferredBlock<com.mowmaster.projectcookbook.Brewing.ClayJarBlock> CLAY_JAR = BLOCKS.registerBlock("clay_jar", com.mowmaster.projectcookbook.Brewing.ClayJarBlock::new,
            properties -> properties.mapColor(MapColor.TERRACOTTA_ORANGE).strength(1.0F).sound(SoundType.DECORATED_POT).noOcclusion());
    public static final DeferredItem<BlockItem> CLAY_JAR_ITEM = ITEMS.registerSimpleBlockItem("clay_jar", CLAY_JAR);

    /** Distils finished brews into spirits (and pomace into grappa), over heat, into a fermenting jar beside it. */
    public static final DeferredBlock<com.mowmaster.projectcookbook.Brewing.AlcoholStillBlock> ALCOHOL_STILL = BLOCKS.registerBlock("alcohol_still", com.mowmaster.projectcookbook.Brewing.AlcoholStillBlock::new,
            properties -> properties.mapColor(MapColor.COLOR_ORANGE).strength(2.0F).sound(SoundType.COPPER).noOcclusion().requiresCorrectToolForDrops());
    public static final DeferredItem<BlockItem> ALCOHOL_STILL_ITEM = ITEMS.registerSimpleBlockItem("alcohol_still", ALCOHOL_STILL);

    /** Natural yeast: a log with mushrooms growing on it. */
    public static final DeferredItem<Item> YEAST_LOG = ITEMS.registerSimpleItem("yeast_log");
    public static final DeferredItem<HydrometerItem> HYDROMETER = ITEMS.registerItem("hydrometer", HydrometerItem::new, properties -> properties.stacksTo(1));
    /** Filters a finished brew (used up). */
    public static final DeferredItem<Item> FILTER_CLOTH = ITEMS.registerSimpleItem("filter_cloth");

    /** Bottles of a finished drink (projectcookbook:drink), tinted its colour, in each bottle shape (BottleShape). */
    public static final DeferredItem<DrinkItem> DRINK_BOTTLE = drinkBottle("drink_bottle", com.mowmaster.projectcookbook.Brewing.BottleShape.CLASSIC);
    public static final DeferredItem<DrinkItem> DRINK_TALL_BOTTLE = drinkBottle("drink_tall_bottle", com.mowmaster.projectcookbook.Brewing.BottleShape.TALL);
    public static final DeferredItem<DrinkItem> DRINK_FLASK = drinkBottle("drink_flask", com.mowmaster.projectcookbook.Brewing.BottleShape.FLASK);
    public static final DeferredItem<DrinkItem> DRINK_JUG = drinkBottle("drink_jug", com.mowmaster.projectcookbook.Brewing.BottleShape.JUG);

    private static DeferredItem<DrinkItem> drinkBottle(String name, com.mowmaster.projectcookbook.Brewing.BottleShape shape) {
        return ITEMS.registerItem(name, properties -> new DrinkItem(shape, properties),
                properties -> properties.stacksTo(16).component(DataComponents.TOOLTIP_DISPLAY, TooltipDisplay.DEFAULT.withHidden(DataComponents.DYED_COLOR, true)));
    }

    /** Drinking glasses (Brewing/GlassItem): wine glasses and a rocks glass hold 50 mB, a highball 100. */
    public static final DeferredItem<com.mowmaster.projectcookbook.Brewing.GlassItem> GLASS_WINE_WHITE = glass(com.mowmaster.projectcookbook.Brewing.GlassType.WINE_WHITE);
    public static final DeferredItem<com.mowmaster.projectcookbook.Brewing.GlassItem> GLASS_WINE_RED = glass(com.mowmaster.projectcookbook.Brewing.GlassType.WINE_RED);
    public static final DeferredItem<com.mowmaster.projectcookbook.Brewing.GlassItem> GLASS_ROCKS = glass(com.mowmaster.projectcookbook.Brewing.GlassType.ROCKS);
    public static final DeferredItem<com.mowmaster.projectcookbook.Brewing.GlassItem> GLASS_HIGHBALL = glass(com.mowmaster.projectcookbook.Brewing.GlassType.HIGHBALL);

    private static DeferredItem<com.mowmaster.projectcookbook.Brewing.GlassItem> glass(com.mowmaster.projectcookbook.Brewing.GlassType type) {
        return ITEMS.registerItem(type.getName(), properties -> new com.mowmaster.projectcookbook.Brewing.GlassItem(type, properties),
                properties -> properties.stacksTo(16).component(DataComponents.TOOLTIP_DISPLAY, TooltipDisplay.DEFAULT.withHidden(DataComponents.DYED_COLOR, true)));
    }

    public static java.util.List<DeferredItem<com.mowmaster.projectcookbook.Brewing.GlassItem>> glasses() {
        return java.util.List.of(GLASS_WINE_WHITE, GLASS_WINE_RED, GLASS_ROCKS, GLASS_HIGHBALL);
    }

    /** Empty bottles to draw drinks into, besides the plain glass bottle. */
    public static final DeferredItem<com.mowmaster.projectcookbook.Brewing.EmptyBottleItem> TALL_BOTTLE = ITEMS.registerItem("tall_bottle", com.mowmaster.projectcookbook.Brewing.EmptyBottleItem::new);
    public static final DeferredItem<com.mowmaster.projectcookbook.Brewing.EmptyBottleItem> FLASK = ITEMS.registerItem("flask", com.mowmaster.projectcookbook.Brewing.EmptyBottleItem::new);
    public static final DeferredItem<com.mowmaster.projectcookbook.Brewing.EmptyBottleItem> JUG = ITEMS.registerItem("jug", com.mowmaster.projectcookbook.Brewing.EmptyBottleItem::new);
    /** A label for a bottle of a drink: dye it, write on it (right-click), and craft it with the bottle (BottleLabel). */
    public static final DeferredItem<com.mowmaster.projectcookbook.Brewing.LabelItem> BOTTLE_LABEL = ITEMS.registerItem("bottle_label", com.mowmaster.projectcookbook.Brewing.LabelItem::new);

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

    private static net.minecraft.world.level.block.state.BlockBehaviour.Properties vineProperties(net.minecraft.world.level.block.state.BlockBehaviour.Properties properties) {
        return properties.mapColor(MapColor.PLANT).noCollision().randomTicks().instabreak().sound(SoundType.CAVE_VINES)
                .pushReaction(net.minecraft.world.level.material.PushReaction.POPPED);
    }

    /** The climbing vines' tops (each with its lower blocks): hops and grapes. */
    public static java.util.List<DeferredBlock<ClimbingVineBlock>> vines() {
        return java.util.List.of(HOPS, RED_GRAPE_VINE, WHITE_GRAPE_VINE);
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
