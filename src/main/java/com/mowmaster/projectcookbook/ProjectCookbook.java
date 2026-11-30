package com.mowmaster.projectcookbook;

import com.mowmaster.projectcookbook.Items.FirstDraftItemRegistry;
import com.mowmaster.projectcookbook.Registry.PCAttachments;
import com.mowmaster.projectcookbook.Registry.PCBlockEntities;
import com.mowmaster.projectcookbook.Registry.PCBlocks;
import com.mowmaster.projectcookbook.Registry.PCButchery;
import com.mowmaster.projectcookbook.Registry.PCCooking;
import com.mowmaster.projectcookbook.Registry.PCMobEffects;
import com.mowmaster.projectcookbook.Registry.PCConsumeEffects;
import com.mowmaster.projectcookbook.Registry.PCDataComponents;
import com.mowmaster.projectcookbook.Registry.PCEntities;
import com.mowmaster.projectcookbook.Registry.PCDataMaps;
import com.mowmaster.projectcookbook.Registry.PCRecipeSerializers;
import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import net.minecraft.world.item.CreativeModeTabs;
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
        PCButchery.register(modEventBus);
        PCMobEffects.register(modEventBus);


        NeoForge.EVENT_BUS.register(this);
        modEventBus.addListener(this::addCreative);
        modContainer.registerConfig(ModConfig.Type.LOCAL, Config.SPEC);
        modContainer.registerConfig(ModConfig.Type.SYNCED, PCServerConfig.SPEC);
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        // Some common setup code
        LOGGER.info("HELLO FROM COMMON SETUP");


        LOGGER.info("{}{}", Config.MAGIC_NUMBER_INTRODUCTION.get(), Config.MAGIC_NUMBER.getAsInt());

        Config.ITEM_STRINGS.get().forEach((item) -> LOGGER.info("ITEM >> {}", item));
    }

    private void addCreative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FOOD_AND_DRINKS) {
            event.accept(FirstDraftItemRegistry.FIRSTDRAFT_MORTAR_AND_PESTLE.get());
            event.accept(FirstDraftItemRegistry.STONE_MORTAR_AND_PESTLE.get());
            event.accept(FirstDraftItemRegistry.FIRSTDRAFT_TOOL_YEAST_PRIMITIVE.get());
            event.accept(FirstDraftItemRegistry.FIRSTDRAFT_WATER.get());
            event.accept(FirstDraftItemRegistry.FIRSTDRAFT_SALT.get());
            event.accept(FirstDraftItemRegistry.FIRSTDRAFT_YEAST_PRIMITIVE.get());
            event.accept(FirstDraftItemRegistry.FIRSTDRAFT_FLOUR_WHEAT_WHOLE.get());
            event.accept(FirstDraftItemRegistry.FIRSTDRAFT_DOUGH_SOURDOUGH_PRIMITIVE.get());
            event.accept(FirstDraftItemRegistry.FIRSTDRAFT_BREAD_SOURDOUGH.get());
            PCBlocks.PLATE_ITEMS.values().forEach(item -> event.accept(item.get()));
            event.accept(PCBlocks.SERVING_DISH_ITEM.get());
            event.accept(PCBlocks.SILVERWARE.get());
            event.accept(PCCooking.STOVE_ITEM.get());
            event.accept(PCCooking.FRYING_PAN.get());
            event.accept(PCCooking.COOKING_POT.get());
            event.accept(PCCooking.CUTTING_BOARD_ITEM.get());
            event.accept(PCCooking.KITCHEN_KNIFE.get());
            event.accept(PCCooking.FRIED_EGG.get());
            event.accept(PCCooking.BURNT_FOOD.get());
            event.accept(PCButchery.BUTCHER_KNIFE.get());
            event.accept(PCButchery.GUIDE_TO_BUTCHERING.get());
            event.accept(PCButchery.MEAT_HOOK_ITEM.get());
            event.accept(PCButchery.CURING_RACK_ITEM.get());
            event.accept(PCButchery.RAW_BACON.get());
            event.accept(PCButchery.COOKED_BACON.get());
            event.accept(PCButchery.JERKY.get());
            event.accept(PCButchery.SALT_PORK.get());
            event.accept(PCButchery.DRIED_FISH.get());
            event.accept(PCBlocks.UNFIRED_CLAY_PLATE.get());
            event.accept(PCBlocks.UNFIRED_PORCELAIN_PLATE.get());
        }
    }

    // You can use SubscribeEvent and let the Event Bus discover methods to call
    @SubscribeEvent
    public void onServerStarting(ServerStartingEvent event) {
        // Do something when the server starts
        //LOGGER.info("HELLO from server starting");
    }
}
