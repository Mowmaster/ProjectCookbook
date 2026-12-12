package com.mowmaster.projectcookbook.Registry;

import com.mowmaster.projectcookbook.Items.FirstDraftItemRegistry;
import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Plating.PlateTier;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * One creative tab per major feature, in this order. A new feature gets its own tab here (title in the lang file
 * as itemGroup.projectcookbook.<name>); new items go in the tab of the feature they belong to.
 */
public class PCCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, PCReferences.MODID);

    /** Cooked and finished foods, ready to eat. */
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> FOODS = TABS.register("foods", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup." + PCReferences.MODID + ".foods"))
            .icon(() -> new ItemStack(PCButchery.COOKED_RIBEYE.get()))
            .displayItems((parameters, output) -> {
                // Nothing (so the tab is hidden) until the player has found the mod (Hud/Discovery)
                if (!com.mowmaster.projectcookbook.Hud.Discovery.clientDiscovered) return;
                output.accept(FirstDraftItemRegistry.FIRSTDRAFT_BREAD_SOURDOUGH.get());
                output.accept(PCCooking.FRIED_EGG.get());
                output.accept(PCCooking.APPLE_SLICE.get());
                for (var italian : PCItalian.all()) output.accept(italian.get());
                output.accept(PCCooking.FOOD_GOO.get());
                output.accept(PCButchery.COOKED_BACON.get());
                output.accept(PCButchery.COOKED_RIBEYE.get());
                output.accept(PCButchery.COOKED_SIRLOIN.get());
                output.accept(PCButchery.COOKED_BRISKET.get());
                output.accept(PCButchery.COOKED_PORK_LOIN.get());
                output.accept(PCButchery.COOKED_HAM.get());
                output.accept(PCButchery.COOKED_LAMB_RACK.get());
                output.accept(PCButchery.ROAST_LEG_OF_LAMB.get());
                output.accept(PCButchery.ROAST_LAMB_SHOULDER.get());
                output.accept(PCButchery.COOKED_MUTTON_CHOP.get());
                output.accept(PCButchery.ROAST_LEG_OF_MUTTON.get());
                output.accept(PCButchery.COOKED_VEAL_CHOP.get());
                output.accept(PCButchery.COOKED_VEAL_CUTLET.get());
                output.accept(PCButchery.BRAISED_VEAL_SHANK.get());
                output.accept(PCButchery.COOKED_CHICKEN_BREAST.get());
                output.accept(PCButchery.COOKED_DRUMSTICK.get());
                output.accept(PCButchery.JERKY.get());
                output.accept(PCButchery.SALT_PORK.get());
                output.accept(PCButchery.DRIED_FISH.get());
            })
            .build());

    /** Raw ingredients and in-between steps: flour, dough, raw cuts, liquids. */
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> INGREDIENTS = TABS.register("ingredients", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup." + PCReferences.MODID + ".ingredients"))
            .icon(() -> new ItemStack(FirstDraftItemRegistry.FIRSTDRAFT_FLOUR_WHEAT_WHOLE.get()))
            .withTabsBefore(FOODS.key())
            .displayItems((parameters, output) -> {
                // Nothing (so the tab is hidden) until the player has found the mod (Hud/Discovery)
                if (!com.mowmaster.projectcookbook.Hud.Discovery.clientDiscovered) return;
                output.accept(FirstDraftItemRegistry.FIRSTDRAFT_FLOUR_WHEAT_WHOLE.get());
                for (var milled : PCPantry.millingItems()) output.accept(milled.get());
                for (var prepared : PCCooking.preparedItems()) output.accept(prepared.get());
                for (var herb : PCHerbs.items()) output.accept(herb.get());
                for (var crop : PCCrops.items()) output.accept(crop.get());
                output.accept(FirstDraftItemRegistry.FIRSTDRAFT_YEAST_PRIMITIVE.get());
                output.accept(FirstDraftItemRegistry.FIRSTDRAFT_DOUGH_SOURDOUGH_PRIMITIVE.get());
                output.accept(FirstDraftItemRegistry.FIRSTDRAFT_WATER.get());
                output.accept(PCButchery.RAW_BACON.get());
                output.accept(PCButchery.RIBEYE.get());
                for (var meat : PCButchery.italianMeats()) output.accept(meat.get());
                output.accept(PCButchery.SIRLOIN.get());
                output.accept(PCButchery.BRISKET.get());
                output.accept(PCButchery.PORK_LOIN.get());
                output.accept(PCButchery.RAW_HAM.get());
                output.accept(PCButchery.LAMB_RACK.get());
                output.accept(PCButchery.LEG_OF_LAMB.get());
                output.accept(PCButchery.LAMB_SHOULDER.get());
                output.accept(PCButchery.MUTTON_CHOP.get());
                output.accept(PCButchery.LEG_OF_MUTTON.get());
                output.accept(PCButchery.VEAL_CHOP.get());
                output.accept(PCButchery.VEAL_CUTLET.get());
                output.accept(PCButchery.VEAL_SHANK.get());
                output.accept(PCButchery.CHICKEN_BREAST.get());
                output.accept(PCButchery.DRUMSTICK.get());
                output.accept(PCButchery.BLOOD_BOTTLE.get());
                output.accept(PCButchery.BLOOD_BUCKET.get());
            })
            .build());

    /** Spices and seasonings. */
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> SEASONINGS = TABS.register("seasonings", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup." + PCReferences.MODID + ".seasonings"))
            .icon(() -> new ItemStack(FirstDraftItemRegistry.FIRSTDRAFT_SALT.get()))
            .withTabsBefore(INGREDIENTS.key())
            .displayItems((parameters, output) -> {
                // Nothing (so the tab is hidden) until the player has found the mod (Hud/Discovery)
                if (!com.mowmaster.projectcookbook.Hud.Discovery.clientDiscovered) return;
                output.accept(FirstDraftItemRegistry.FIRSTDRAFT_SALT.get());
            })
            .build());

    /** Butchery: the knife, the guide, the hook, rack and basin. */
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> BUTCHERY = TABS.register("butchery", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup." + PCReferences.MODID + ".butchery"))
            .icon(() -> new ItemStack(PCButchery.BUTCHER_KNIFE_IRON.get()))
            .withTabsBefore(SEASONINGS.key())
            .displayItems((parameters, output) -> {
                // Nothing (so the tab is hidden) until the player has found the mod (Hud/Discovery)
                if (!com.mowmaster.projectcookbook.Hud.Discovery.clientDiscovered) return;
                for (var knife : PCButchery.butcherKnives()) output.accept(knife.get());
                output.accept(PCButchery.MEAT_HOOK_ITEM.get());
                output.accept(PCButchery.BLOOD_BASIN_ITEM.get());
                output.accept(PCButchery.CURING_RACK_ITEM.get());
                output.accept(PCSmoking.SMOKER_FIREBOX_ITEM.get());
                output.accept(PCSmoking.SMOKER_BOX_ITEM.get());
                output.accept(PCSmoking.SMOKING_CHAIN_ITEM.get());
                output.accept(PCSmoking.SMOKING_HOOK_ITEM.get());
            })
            .build());

    /** Husbandry: animal tags, the guide, fattening feeds. */
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> HUSBANDRY = TABS.register("husbandry", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup." + PCReferences.MODID + ".husbandry"))
            .icon(() -> new ItemStack(PCHusbandry.FATTENING_GRAIN_MIX.get()))
            .withTabsBefore(BUTCHERY.key())
            .displayItems((parameters, output) -> {
                // Nothing (so the tab is hidden) until the player has found the mod (Hud/Discovery)
                if (!com.mowmaster.projectcookbook.Hud.Discovery.clientDiscovered) return;
                output.accept(PCHusbandry.ANIMAL_TAG.get());
                output.accept(PCHusbandry.GUIDE_TO_ANIMAL_HUSBANDRY.get());
                output.accept(PCHusbandry.FATTENING_GRAIN_MIX.get());
                output.accept(PCHusbandry.HOG_SLOP.get());
                output.accept(PCHusbandry.POULTRY_MASH.get());
            })
            .build());

    /** Farming: Cookbook hoes, the compost bin and compost, the guide. */
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> FARMING = TABS.register("farming", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup." + PCReferences.MODID + ".farming"))
            .icon(() -> new ItemStack(PCFarming.COMPOST.get()))
            .withTabsBefore(HUSBANDRY.key())
            .displayItems((parameters, output) -> {
                // Nothing (so the tab is hidden) until the player has found the mod (Hud/Discovery)
                if (!com.mowmaster.projectcookbook.Hud.Discovery.clientDiscovered) return;
                output.accept(PCFarming.GUIDE_TO_FARMING.get());
                for (var hoe : PCFarming.hoes()) output.accept(hoe.get());
                output.accept(PCFarming.COMPOST_BIN_ITEM.get());
                output.accept(PCFarming.COMPOST.get());
                output.accept(PCFarming.COMPOST_BAG.get());
                output.accept(PCFarming.FERTILIZER_BLOCK_ITEM.get());
                output.accept(PCFarming.CROP_STICKS_ITEM.get());
                output.accept(PCFarming.CROP_BREEDER_STICKS_ITEM.get());
                for (var axe : PCArborist.axes()) output.accept(axe.get());
                output.accept(PCArborist.CHOPPING_BLOCK_ITEM.get());
                for (PCTrees.Tree tree : PCTrees.TREES) {
                    for (var block : tree.blocks()) output.accept(block.get());
                }
                for (String wood : new String[] {"oak", "dark_oak", "cherry", "acacia"}) {
                    net.minecraft.resources.Identifier id = net.minecraft.resources.Identifier.withDefaultNamespace(wood);
                    output.accept(com.mowmaster.projectcookbook.Arborist.WoodItems.withWood(new ItemStack(PCArborist.CASK_ITEM.get()), id));
                }
                output.accept(com.mowmaster.projectcookbook.Arborist.WoodItems.withWood(new ItemStack(PCArborist.STAVE.get()), net.minecraft.resources.Identifier.withDefaultNamespace("oak")));
                output.accept(com.mowmaster.projectcookbook.Arborist.WoodItems.withWood(new ItemStack(PCArborist.BARREL_LID.get()), net.minecraft.resources.Identifier.withDefaultNamespace("oak")));
                for (var can : PCFarming.wateringCans()) {
                    output.accept(can.get());
                    ItemStack full = new ItemStack(can.get());
                    com.mowmaster.projectcookbook.Farming.WateringCanItem.setWater(full, can.get().capacity());
                    output.accept(full);
                }
                for (var seed : PCFarming.seeds()) output.accept(seed.get());
            })
            .build());

    /** Cooking blocks and kitchen tools: stoves, ovens, warmers, their fuels, cookware, cutting board, knives, mortars. */
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> KITCHEN = TABS.register("kitchen", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup." + PCReferences.MODID + ".kitchen"))
            .icon(() -> new ItemStack(PCCooking.STOVE_COMMON_ITEM.get()))
            .withTabsBefore(FARMING.key())
            .displayItems((parameters, output) -> {
                // Nothing (so the tab is hidden) until the player has found the mod (Hud/Discovery)
                if (!com.mowmaster.projectcookbook.Hud.Discovery.clientDiscovered) return;
                for (var station : PCCooking.stationItems()) output.accept(station.get());
                output.accept(PCCooking.COOKING_OIL.get());
                output.accept(PCCooking.SYN_GAS.get());
                output.accept(PCCooking.RED_WATER.get());
                output.accept(PCCooking.BOTTLED_LIGHTNING.get());
                for (var cookware : PCCooking.allCookware()) output.accept(cookware.get());
                output.accept(PCCooking.COOKBOOK.get());
                output.accept(PCCooking.ITALIAN_COOKBOOK.get());
                output.accept(PCCooking.CUTTING_BOARD_ITEM.get());
                output.accept(PCCooking.MIXING_BOWL_ITEM.get());
                output.accept(PCCooking.KITCHEN_KNIFE.get());
                for (var knife : PCCooking.chefKnives()) output.accept(knife.get());
                for (var tool : PCPantry.measuringTools()) output.accept(tool.get());
                for (var jar : PCPantry.spiceJars()) output.accept(jar.get());
                for (var storage : PCPantry.storageItems()) output.accept(storage.get());
                output.accept(FirstDraftItemRegistry.FIRSTDRAFT_MORTAR_AND_PESTLE.get());
                output.accept(FirstDraftItemRegistry.STONE_MORTAR_AND_PESTLE.get());
                output.accept(FirstDraftItemRegistry.FIRSTDRAFT_TOOL_YEAST_PRIMITIVE.get());
                output.accept(PCCooking.BURNT_FOOD.get());
            })
            .build());

    /** Dining: plates, the serving dish, silverware. */
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> DINING = TABS.register("dining", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup." + PCReferences.MODID + ".dining"))
            .icon(() -> new ItemStack(PCBlocks.PLATE_ITEMS.get(PlateTier.PORCELAIN).get()))
            .withTabsBefore(KITCHEN.key())
            .displayItems((parameters, output) -> {
                // Nothing (so the tab is hidden) until the player has found the mod (Hud/Discovery)
                if (!com.mowmaster.projectcookbook.Hud.Discovery.clientDiscovered) return;
                for (PlateTier tier : PlateTier.values()) output.accept(PCBlocks.PLATE_ITEMS.get(tier).get());
                output.accept(PCBlocks.UNFIRED_CLAY_PLATE.get());
                output.accept(PCBlocks.UNFIRED_PORCELAIN_PLATE.get());
                output.accept(PCBlocks.SERVING_DISH_ITEM.get());
                output.accept(PCBlocks.SILVERWARE.get());
            })
            .build());

    /** Brewing: the fermenting jar, yeasts, hydrometer, filter cloth. */
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> BREWING = TABS.register("brewing", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup." + PCReferences.MODID + ".brewing"))
            .icon(() -> new ItemStack(PCBrewing.FERMENTING_JAR_ITEM.get()))
            .withTabsBefore(DINING.key())
            .displayItems((parameters, output) -> {
                // Nothing (so the tab is hidden) until the player has found the mod (Hud/Discovery)
                if (!com.mowmaster.projectcookbook.Hud.Discovery.clientDiscovered) return;
                output.accept(PCBrewing.FERMENTING_JAR_ITEM.get());
                output.accept(PCBrewing.CRUSHING_TUB_ITEM.get());
                output.accept(PCBrewing.FRUIT_PRESS_ITEM.get());
                output.accept(PCBrewing.CRUSHED_APPLES.get());
                output.accept(PCBrewing.POMACE.get());
                output.accept(PCBrewing.HYDROMETER.get());
                output.accept(PCBrewing.YEAST_LOG.get());
                output.accept(net.minecraft.world.item.Items.FERMENTED_SPIDER_EYE);
                output.accept(PCBrewing.FILTER_CLOTH.get());
                output.accept(net.minecraft.world.item.Items.HONEY_BOTTLE);
                output.accept(PCBrewing.HOPS_RHIZOME.get());
                output.accept(PCBrewing.HOP_CONES.get());
                output.accept(PCBrewing.MALT.get());
                output.accept(PCBrewing.CRUSHED_GRAIN.get());
                output.accept(PCBrewing.CRUSHED_MALT.get());
                output.accept(PCBrewing.WORT_BUCKET.get());
                output.accept(PCBrewing.CLAY_JAR_ITEM.get());
                output.accept(PCBrewing.ALCOHOL_STILL_ITEM.get());
                output.accept(PCBrewing.TALL_BOTTLE.get());
                output.accept(PCBrewing.FLASK.get());
                output.accept(PCBrewing.JUG.get());
                output.accept(PCBrewing.BOTTLE_LABEL.get());
                for (var glass : PCBrewing.glasses()) output.accept(glass.get());
                output.accept(PCBrewing.RED_GRAPE_CUTTING.get());
                output.accept(PCBrewing.WHITE_GRAPE_CUTTING.get());
                output.accept(PCBrewing.RED_GRAPES.get());
                output.accept(PCBrewing.WHITE_GRAPES.get());
                output.accept(PCBrewing.CRUSHED_RED_GRAPES.get());
                output.accept(PCBrewing.CRUSHED_WHITE_GRAPES.get());
                output.accept(PCBrewing.CRUSHED_SWEET_BERRIES.get());
                output.accept(PCBrewing.CRUSHED_GLOW_BERRIES.get());
            })
            .build());

    /** The Apiarist: smokers. */
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> APIARIST = TABS.register("apiarist", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup." + PCReferences.MODID + ".apiarist"))
            .icon(() -> new ItemStack(PCApiarist.SMOKER_IRON.get()))
            .withTabsBefore(BREWING.key())
            .displayItems((parameters, output) -> {
                // Nothing (so the tab is hidden) until the player has found the mod (Hud/Discovery)
                if (!com.mowmaster.projectcookbook.Hud.Discovery.clientDiscovered) return;
                for (var smoker : PCApiarist.smokers()) output.accept(smoker.get());
                output.accept(net.minecraft.world.item.Items.BEEHIVE);
                output.accept(PCApiarist.APIARY_ITEM.get());
            })
            .build());

    /** Dairy: cultured milks and creams, butter, cheese, the churn and the press. */
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> DAIRY = TABS.register("dairy", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup." + PCReferences.MODID + ".dairy"))
            .icon(() -> new ItemStack(PCDairy.CHEESE_WEDGE.get()))
            .withTabsBefore(APIARIST.key())
            .displayItems((parameters, output) -> {
                // Nothing (so the tab is hidden) until the player has found the mod (Hud/Discovery)
                if (!com.mowmaster.projectcookbook.Hud.Discovery.clientDiscovered) return;
                for (var item : PCDairy.all()) output.accept(item.get());
            })
            .build());

    /** Fermenting: vinegars (and fermented fish, grains and vegetables to come). */
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> FERMENTING = TABS.register("fermenting", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup." + PCReferences.MODID + ".fermenting"))
            .icon(() -> com.mowmaster.projectcookbook.Fermenting.VinegarItem.of(com.mowmaster.projectcookbook.Fermenting.VinegarKind.CIDER, 0))
            .withTabsBefore(DAIRY.key())
            .displayItems((parameters, output) -> {
                // Nothing (so the tab is hidden) until the player has found the mod (Hud/Discovery)
                if (!com.mowmaster.projectcookbook.Hud.Discovery.clientDiscovered) return;
                output.accept(PCFermenting.MOTHER_OF_VINEGAR.get());
                for (var kind : com.mowmaster.projectcookbook.Fermenting.VinegarKind.values()) output.accept(com.mowmaster.projectcookbook.Fermenting.VinegarItem.of(kind, 0));
                output.accept(PCFermenting.FISH_SAUCE.get());
                output.accept(PCFermenting.RAKFISK.get());
                output.accept(PCFermenting.SURSTROMMING.get());
                output.accept(PCFermenting.KVASS.get());
                output.accept(PCFermenting.BOZA.get());
                output.accept(PCFermenting.TARHANA_DOUGH.get());
                output.accept(PCFermenting.TARHANA.get());
                output.accept(PCFermenting.TARHANA_SOUP.get());
                for (var pickle : PCFermenting.pickles()) output.accept(pickle.get());
            })
            .build());

    /** Aquaculture: nets, the landing net, fish feed. */
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> AQUACULTURE = TABS.register("aquaculture", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup." + PCReferences.MODID + ".aquaculture"))
            .icon(() -> new ItemStack(PCAquaculture.LANDING_NET.get()))
            .withTabsBefore(FERMENTING.key())
            .displayItems((parameters, output) -> {
                // Nothing (so the tab is hidden) until the player has found the mod (Hud/Discovery)
                if (!com.mowmaster.projectcookbook.Hud.Discovery.clientDiscovered) return;
                for (var item : PCAquaculture.all()) output.accept(item.get());
            })
            .build());

    /** Foraging: the knives and wild food. */
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> FORAGING = TABS.register("foraging", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup." + PCReferences.MODID + ".foraging"))
            .icon(() -> new ItemStack(PCForaging.KNIFE_IRON.get()))
            .withTabsBefore(AQUACULTURE.key())
            .displayItems((parameters, output) -> {
                // Nothing (so the tab is hidden) until the player has found the mod (Hud/Discovery)
                if (!com.mowmaster.projectcookbook.Hud.Discovery.clientDiscovered) return;
                for (var knife : PCForaging.knives()) output.accept(knife.get());
                for (var food : PCForaging.wildFoods()) output.accept(food.get());
            })
            .build());

    /** Preserving: the notebook, jams, fruit butters, dried and candied fruit. */
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> PRESERVING = TABS.register("preserving", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup." + PCReferences.MODID + ".preserving"))
            .icon(() -> new ItemStack(PCPreserving.SWEET_BERRY_JAM.get()))
            .withTabsBefore(FORAGING.key())
            .displayItems((parameters, output) -> {
                // Nothing (so the tab is hidden) until the player has found the mod (Hud/Discovery)
                if (!com.mowmaster.projectcookbook.Hud.Discovery.clientDiscovered) return;
                for (var item : PCPreserving.all()) output.accept(item.get());
            })
            .build());

    public static void register(IEventBus eventBus) {
        TABS.register(eventBus);
    }
}
