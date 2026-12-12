package com.mowmaster.projectcookbook;

import com.mowmaster.mowlib.reading.ReadingSight;
import com.mowmaster.projectcookbook.Farming.SoilReadings;
import com.mowmaster.projectcookbook.Registry.PCFarming;
import com.mowmaster.projectcookbook.Husbandry.GuideToAnimalHusbandryItem;
import com.mowmaster.projectcookbook.Items.FirstDraftItemRegistry;
import com.mowmaster.projectcookbook.Registry.PCAttachments;
import com.mowmaster.projectcookbook.Registry.PCBlockEntities;
import com.mowmaster.projectcookbook.Registry.PCBlocks;
import com.mowmaster.projectcookbook.Registry.PCButchery;
import com.mowmaster.projectcookbook.Registry.PCCooking;
import com.mowmaster.projectcookbook.Registry.PCCreativeTabs;
import com.mowmaster.projectcookbook.Registry.PCHusbandry;
import com.mowmaster.projectcookbook.Registry.PCMobEffects;
import com.mowmaster.projectcookbook.Registry.PCConsumeEffects;
import com.mowmaster.projectcookbook.Registry.PCDataComponents;
import com.mowmaster.projectcookbook.Registry.PCEntities;
import com.mowmaster.projectcookbook.Registry.PCDataMaps;
import com.mowmaster.projectcookbook.Registry.PCRecipeSerializers;
import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;

// The value here should match an entry in the META-INF/neoforge.mods.toml file
@Mod(PCReferences.MODID)
public class ProjectCookbook {
    // Directly reference a slf4j logger
    public static final Logger LOGGER = LogUtils.getLogger();

    public ProjectCookbook(IEventBus modEventBus, ModContainer modContainer) {
        // Register the commonSetup method for modloading
        modEventBus.addListener(this::commonSetup);

        FirstDraftItemRegistry.register(modEventBus);
        PCDataComponents.register(modEventBus);
        PCDataMaps.register(modEventBus);
        PCRecipeSerializers.register(modEventBus);
        PCConsumeEffects.register(modEventBus);
        PCAttachments.register(modEventBus);
        PCBlocks.register(modEventBus);
        PCBlockEntities.register(modEventBus);
        PCEntities.register(modEventBus);
        PCCooking.register(modEventBus);
        com.mowmaster.projectcookbook.Cookbook.RegionalCookbookLoot.register(modEventBus);
        PCButchery.register(modEventBus);
        PCHusbandry.register(modEventBus);
        PCFarming.register(modEventBus);
        com.mowmaster.projectcookbook.Registry.PCArborist.register(modEventBus);
        com.mowmaster.projectcookbook.Registry.PCTrees.register(modEventBus);
        com.mowmaster.projectcookbook.Registry.PCBrewing.register(modEventBus);
        com.mowmaster.projectcookbook.Registry.PCApiarist.register(modEventBus);
        com.mowmaster.projectcookbook.Registry.PCDairy.register(modEventBus);
        com.mowmaster.projectcookbook.Registry.PCFermenting.register(modEventBus);
        com.mowmaster.projectcookbook.Registry.PCAquaculture.register(modEventBus);
        com.mowmaster.projectcookbook.Registry.PCForaging.register(modEventBus);
        com.mowmaster.projectcookbook.Registry.PCSmoking.register(modEventBus);
        com.mowmaster.projectcookbook.Registry.PCPreserving.register(modEventBus);
        com.mowmaster.projectcookbook.Registry.PCPantry.register(modEventBus);
        com.mowmaster.projectcookbook.Registry.PCHerbs.register(modEventBus);
        com.mowmaster.projectcookbook.Registry.PCCrops.register(modEventBus);
        com.mowmaster.projectcookbook.Registry.PCItalian.register(modEventBus);
        modEventBus.addListener(SoilReadings::register);
        modEventBus.addListener(com.mowmaster.projectcookbook.Brewing.LabelItem::register);
        modEventBus.addListener(com.mowmaster.projectcookbook.Apiarist.HiveReadings::register);
        modEventBus.addListener(com.mowmaster.projectcookbook.Cookbook.CookbookItem::register);
        modEventBus.addListener(com.mowmaster.projectcookbook.Cookbook.CookbookLocate::register);
        PCCreativeTabs.register(modEventBus);
        PCMobEffects.register(modEventBus);


        NeoForge.EVENT_BUS.register(this);
        modContainer.registerConfig(ModConfig.Type.LOCAL, Config.SPEC);
        modContainer.registerConfig(ModConfig.Type.SYNCED, PCServerConfig.SPEC);
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        // Some common setup code
        LOGGER.info("HELLO FROM COMMON SETUP");

        // Holding the Guide to Animal Husbandry shows MowLib's reading HUD (the guide's paper lists the animal's care)
        ReadingSight.addCondition(GuideToAnimalHusbandryItem::isHeld);
        // So does holding the Guide to Farming or a Cookbook hoe (their paper shows the soil being looked at)
        ReadingSight.addCondition(SoilReadings::readsSoil);
        // So does holding a hydrometer (its paper reads the fermenting jar being looked at)
        ReadingSight.addCondition(com.mowmaster.projectcookbook.Brewing.HydrometerItem::isHeld);
        // So does holding a bee smoker (its paper shows the hive being looked at)
        ReadingSight.addCondition(com.mowmaster.projectcookbook.Apiarist.HiveReadings::isHeld);
        // So does holding a dairy thermometer (its paper reads a jar of milk or cream, the churn or the press)
        ReadingSight.addCondition(com.mowmaster.projectcookbook.Dairy.DairyThermometerItem::isHeld);
        // So does holding a landing net (its paper reads the fish or turtle being looked at)
        ReadingSight.addCondition(com.mowmaster.projectcookbook.Aquaculture.LandingNetItem::isHeld);
        // So do the Preserver's Notebook, a foraging knife and a measuring spoon or cup (the container looked at)
        ReadingSight.addCondition(com.mowmaster.projectcookbook.Preserving.PreserversNotebookItem::isHeld);
        ReadingSight.addCondition(com.mowmaster.projectcookbook.Foraging.ForagingKnifeItem::isHeld);
        ReadingSight.addCondition(com.mowmaster.projectcookbook.Pantry.MeasuringToolItem::isHeld);
        // And the cookbook, which reads what all the cooking tools above read (CookbookItem.read)
        ReadingSight.addCondition(com.mowmaster.projectcookbook.Cookbook.CookbookItem::isHeld);
        // And the butcher's knife (its paper reads the carcass looked at: ItemButchersKnife)
        ReadingSight.addCondition(com.mowmaster.projectcookbook.Butchery.ItemButchersKnife::isHeld);
        // Dispensers harvest hives and apiaries with their honey kind and some quality
        event.enqueueWork(com.mowmaster.projectcookbook.Apiarist.HiveDispensing::register);


        LOGGER.info("{}{}", Config.MAGIC_NUMBER_INTRODUCTION.get(), Config.MAGIC_NUMBER.getAsInt());

        Config.ITEM_STRINGS.get().forEach((item) -> LOGGER.info("ITEM >> {}", item));
    }


    // You can use SubscribeEvent and let the Event Bus discover methods to call
    @SubscribeEvent
    public void onServerStarting(ServerStartingEvent event) {
        // Do something when the server starts
        //LOGGER.info("HELLO from server starting");
    }
}
