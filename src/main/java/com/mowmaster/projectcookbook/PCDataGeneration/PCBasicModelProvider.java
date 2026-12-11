package com.mowmaster.projectcookbook.PCDataGeneration;

import com.mowmaster.projectcookbook.Farming.WateringCanBlock;

import com.mowmaster.projectcookbook.Cooking.DialStoveBlock;
import com.mowmaster.projectcookbook.Cooking.DualOvenWarmerBlock;
import com.mowmaster.projectcookbook.Cooking.StoveBlock;
import com.mowmaster.projectcookbook.Cooking.StoveDial;
import com.mowmaster.projectcookbook.Items.FirstDraftItemRegistry;
import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Plating.PlateItem;
import com.mowmaster.projectcookbook.Registry.PCDataComponents;
import com.mowmaster.projectcookbook.Plating.PlateTier;
import com.mowmaster.projectcookbook.Registry.PCBlocks;
import com.mowmaster.projectcookbook.Butchery.BloodBasinBlock;
import com.mowmaster.projectcookbook.Registry.PCButchery;
import net.minecraft.client.data.models.blockstates.PropertyDispatch;
import com.mowmaster.projectcookbook.Registry.PCCooking;
import com.mowmaster.projectcookbook.Registry.PCHusbandry;
import com.mowmaster.projectcookbook.Registry.PCFarming;
import net.minecraft.client.data.models.blockstates.MultiVariantGenerator;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.ModelProvider;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.client.data.models.model.ItemModelUtils;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;

import java.util.Map;

public class PCBasicModelProvider extends ModelProvider {
    public PCBasicModelProvider(PackOutput output) {
        super(output, PCReferences.MODID);
    }

    @Override
    protected void registerModels(BlockModelGenerators blockModels, ItemModelGenerators itemModels) {
        itemModels.generateFlatItem(FirstDraftItemRegistry.FIRSTDRAFT_MORTAR_AND_PESTLE.get(), ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(FirstDraftItemRegistry.STONE_MORTAR_AND_PESTLE.get(), ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(FirstDraftItemRegistry.FIRSTDRAFT_TOOL_YEAST_PRIMITIVE.get(), ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(FirstDraftItemRegistry.FIRSTDRAFT_FLOUR_WHEAT_WHOLE.get(), ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(FirstDraftItemRegistry.FIRSTDRAFT_YEAST_PRIMITIVE.get(), ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(FirstDraftItemRegistry.FIRSTDRAFT_DOUGH_SOURDOUGH_PRIMITIVE.get(), ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(FirstDraftItemRegistry.FIRSTDRAFT_WATER.get(), ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(FirstDraftItemRegistry.FIRSTDRAFT_SALT.get(), ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(FirstDraftItemRegistry.FIRSTDRAFT_BREAD_SOURDOUGH.get(), ModelTemplates.FLAT_ITEM);

        // Plates and the serving dish use hand-made models in src/main/resources/assets/projectcookbook/models/block
        for (Map.Entry<PlateTier, DeferredItem<PlateItem>> plate : PCBlocks.PLATE_ITEMS.entrySet()) {
            plateItem(itemModels, plate.getValue().get(), plate.getKey());
        }
        itemModels.generateFlatItem(PCBlocks.SILVERWARE.get(), ModelTemplates.FLAT_ITEM);

        // Kitchen: stoves, ovens and warmers use hand-made models in src/main/resources (the open doors and dial
        // positions are made from them); so do the cutting board and cookware
        stations(blockModels);
        customModelBlock(blockModels, PCCooking.CUTTING_BOARD.get(), "cutting_board");
        customModelBlock(blockModels, PCCooking.MIXING_BOWL.get(), "mixing_bowl");
        for (var prepared : PCCooking.preparedItems()) itemModels.generateFlatItem(prepared.get(), ModelTemplates.FLAT_ITEM);
        for (var italian : com.mowmaster.projectcookbook.Registry.PCItalian.all()) itemModels.generateFlatItem(italian.get(), ModelTemplates.FLAT_ITEM);
        for (var cookware : PCCooking.allCookware()) {
            itemModels.itemModelOutput.accept(cookware.get(), ItemModelUtils.plainModel(Identifier.fromNamespaceAndPath(PCReferences.MODID, "item/" + cookware.getId().getPath())));
        }
        itemModels.generateFlatItem(PCCooking.SYN_GAS.get(), ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(PCCooking.COOKING_OIL.get(), ModelTemplates.FLAT_ITEM);
        // The cookbook: the vanilla book's model for now
        itemModels.itemModelOutput.accept(PCCooking.COOKBOOK.get(), ItemModelUtils.plainModel(Identifier.withDefaultNamespace("item/book")));
        itemModels.itemModelOutput.accept(PCCooking.ITALIAN_COOKBOOK.get(), ItemModelUtils.plainModel(Identifier.withDefaultNamespace("item/enchanted_book")));
        itemModels.generateFlatItem(PCCooking.RED_WATER.get(), ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(PCCooking.BOTTLED_LIGHTNING.get(), ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(PCCooking.KITCHEN_KNIFE.get(), ModelTemplates.FLAT_HANDHELD_ITEM);
        itemModels.generateFlatItem(PCCooking.FRIED_EGG.get(), ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(PCCooking.APPLE_SLICE.get(), ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(PCCooking.FOOD_GOO.get(), ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(PCCooking.BURNT_FOOD.get(), ModelTemplates.FLAT_ITEM);

        // Butchery
        facingModelBlock(blockModels, PCButchery.MEAT_HOOK.get(), "meat_hook");
        facingModelBlock(blockModels, PCButchery.CURING_RACK.get(), "curing_rack");
        // Butcher's knives: hand-made 3D models (item/butcher_knife_<tier>.json)
        for (var knife : PCButchery.butcherKnives()) {
            itemModels.itemModelOutput.accept(knife.get(), ItemModelUtils.plainModel(Identifier.fromNamespaceAndPath(PCReferences.MODID, "item/" + knife.getId().getPath())));
        }
        // Knives and chef's knives: hand-made 3D models (item/knife_<tier>.json, item/knife_chefs_<tier>.json)
        for (var knife : com.mowmaster.projectcookbook.Registry.PCForaging.knives()) {
            itemModels.itemModelOutput.accept(knife.get(), ItemModelUtils.plainModel(Identifier.fromNamespaceAndPath(PCReferences.MODID, "item/" + knife.getId().getPath())));
        }
        for (var knife : PCCooking.chefKnives()) {
            itemModels.itemModelOutput.accept(knife.get(), ItemModelUtils.plainModel(Identifier.fromNamespaceAndPath(PCReferences.MODID, "item/" + knife.getId().getPath())));
        }
        itemModels.generateFlatItem(PCButchery.GUIDE_TO_BUTCHERING.get(), ModelTemplates.FLAT_ITEM);
        for (var meat : PCButchery.italianMeats()) itemModels.generateFlatItem(meat.get(), ModelTemplates.FLAT_ITEM);
        for (Item item : new Item[] {PCButchery.CARCASS.get(), PCButchery.RAW_BACON.get(), PCButchery.COOKED_BACON.get(),
                PCButchery.JERKY.get(), PCButchery.SALT_PORK.get(), PCButchery.DRIED_FISH.get(), PCButchery.BLOOD_BUCKET.get(), PCButchery.BLOOD_BOTTLE.get(),
                PCButchery.BRISKET.get(), PCButchery.COOKED_BRISKET.get(), PCButchery.RIBEYE.get(), PCButchery.COOKED_RIBEYE.get(),
                PCButchery.SIRLOIN.get(), PCButchery.COOKED_SIRLOIN.get(), PCButchery.PORK_LOIN.get(), PCButchery.COOKED_PORK_LOIN.get(),
                PCButchery.RAW_HAM.get(), PCButchery.COOKED_HAM.get(), PCButchery.LAMB_RACK.get(), PCButchery.COOKED_LAMB_RACK.get(),
                PCButchery.LEG_OF_LAMB.get(), PCButchery.ROAST_LEG_OF_LAMB.get(), PCButchery.CHICKEN_BREAST.get(), PCButchery.COOKED_CHICKEN_BREAST.get(),
                PCButchery.DRUMSTICK.get(), PCButchery.COOKED_DRUMSTICK.get(),
                PCButchery.LAMB_SHOULDER.get(), PCButchery.ROAST_LAMB_SHOULDER.get(), PCButchery.MUTTON_CHOP.get(), PCButchery.COOKED_MUTTON_CHOP.get(), PCButchery.LEG_OF_MUTTON.get(), PCButchery.ROAST_LEG_OF_MUTTON.get(), PCButchery.VEAL_CHOP.get(), PCButchery.COOKED_VEAL_CHOP.get(), PCButchery.VEAL_CUTLET.get(), PCButchery.COOKED_VEAL_CUTLET.get(), PCButchery.VEAL_SHANK.get(), PCButchery.BRAISED_VEAL_SHANK.get()}) {
            itemModels.generateFlatItem(item, ModelTemplates.FLAT_ITEM);
        }

        // Farming
        itemModels.generateFlatItem(PCFarming.GUIDE_TO_FARMING.get(), ModelTemplates.FLAT_ITEM);
        for (var seed : PCFarming.seeds()) itemModels.generateFlatItem(seed.get(), ModelTemplates.FLAT_ITEM);
        for (var axe : com.mowmaster.projectcookbook.Registry.PCArborist.axes()) {
            itemModels.itemModelOutput.accept(axe.get(), ItemModelUtils.plainModel(Identifier.fromNamespaceAndPath(PCReferences.MODID, "item/" + axe.getId().getPath())));
        }
        itemModels.generateFlatItem(com.mowmaster.projectcookbook.Registry.PCArborist.WOOD_CHIPS.get(), ModelTemplates.FLAT_ITEM);
        // Woodworking: staves, lids and casks tinted their wood's colour (minecraft:dyed_color; mixed-wood brown otherwise)
        net.minecraft.client.color.item.Dye woodTint = new net.minecraft.client.color.item.Dye(0xFF9C7A4D);
        itemModels.itemModelOutput.accept(com.mowmaster.projectcookbook.Registry.PCArborist.STAVE.get(),
                ItemModelUtils.tintedModel(Identifier.fromNamespaceAndPath(PCReferences.MODID, "item/stave"), woodTint));
        itemModels.itemModelOutput.accept(com.mowmaster.projectcookbook.Registry.PCArborist.BARREL_LID.get(),
                ItemModelUtils.tintedModel(Identifier.fromNamespaceAndPath(PCReferences.MODID, "item/barrel_lid"), woodTint));
        blockModels.blockStateOutput.accept(BlockModelGenerators.createSimpleBlock(com.mowmaster.projectcookbook.Registry.PCArborist.CASK.get(),
                BlockModelGenerators.plainVariant(Identifier.fromNamespaceAndPath(PCReferences.MODID, "block/cask"))));
        itemModels.itemModelOutput.accept(com.mowmaster.projectcookbook.Registry.PCArborist.CASK_ITEM.get(),
                ItemModelUtils.tintedModel(Identifier.fromNamespaceAndPath(PCReferences.MODID, "block/cask"), woodTint));
        customModelBlock(blockModels, com.mowmaster.projectcookbook.Registry.PCArborist.CHOPPING_BLOCK.get(), "chopping_block");
        // Brewing: the fermenting jar by fill level (block/brewing/fermenting_jar_<level>, the liquid tinted), tools, drinks
        blockModels.blockStateOutput.accept(MultiVariantGenerator.dispatch(com.mowmaster.projectcookbook.Registry.PCBrewing.FERMENTING_JAR.get())
                .with(PropertyDispatch.initial(com.mowmaster.projectcookbook.Brewing.FermentingJarBlock.LEVEL).generate(level -> BlockModelGenerators.plainVariant(block("brewing/fermenting_jar_" + level)))));
        blockModels.registerSimpleItemModel(com.mowmaster.projectcookbook.Registry.PCBrewing.FERMENTING_JAR.get(), Identifier.fromNamespaceAndPath(PCReferences.MODID, "block/fermenting_jar"));
        itemModels.generateFlatItem(com.mowmaster.projectcookbook.Registry.PCBrewing.YEAST_LOG.get(), ModelTemplates.FLAT_ITEM);
        customModelBlock(blockModels, com.mowmaster.projectcookbook.Registry.PCBrewing.CRUSHING_TUB.get(), "brewing/crushing_tub");
        customModelBlock(blockModels, com.mowmaster.projectcookbook.Registry.PCBrewing.FRUIT_PRESS.get(), "brewing/fruit_press");
        itemModels.generateFlatItem(com.mowmaster.projectcookbook.Registry.PCBrewing.CRUSHED_APPLES.get(), ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(com.mowmaster.projectcookbook.Registry.PCBrewing.POMACE.get(), ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(com.mowmaster.projectcookbook.Registry.PCBrewing.HYDROMETER.get(), ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(com.mowmaster.projectcookbook.Registry.PCBrewing.FILTER_CLOTH.get(), ModelTemplates.FLAT_ITEM);
        itemModels.itemModelOutput.accept(com.mowmaster.projectcookbook.Registry.PCBrewing.DRINK_BUCKET.get(),
                ItemModelUtils.tintedModel(Identifier.fromNamespaceAndPath(PCReferences.MODID, "item/brewing/drink_bucket"), ItemModelUtils.constantTint(-1), new net.minecraft.client.color.item.Dye(0xFFE3A93B)));
        // Drink bottles, each shape (item/brewing/drink_<shape>): the liquid in the drink's colour (tintindex 0); labelled
        // (item/brewing/drink_<shape>_labeled), the label in its colour too (tintindex 1, from custom_model_data)
        drinkBottle(itemModels, com.mowmaster.projectcookbook.Registry.PCBrewing.DRINK_BOTTLE.get(), "drink_bottle");
        drinkBottle(itemModels, com.mowmaster.projectcookbook.Registry.PCBrewing.DRINK_TALL_BOTTLE.get(), "drink_tall_bottle");
        drinkBottle(itemModels, com.mowmaster.projectcookbook.Registry.PCBrewing.DRINK_FLASK.get(), "drink_flask");
        drinkBottle(itemModels, com.mowmaster.projectcookbook.Registry.PCBrewing.DRINK_JUG.get(), "drink_jug");
        for (var empty : java.util.List.of(com.mowmaster.projectcookbook.Registry.PCBrewing.TALL_BOTTLE, com.mowmaster.projectcookbook.Registry.PCBrewing.FLASK, com.mowmaster.projectcookbook.Registry.PCBrewing.JUG)) {
            itemModels.itemModelOutput.accept(empty.get(), ItemModelUtils.plainModel(Identifier.fromNamespaceAndPath(PCReferences.MODID, "item/brewing/" + empty.getId().getPath())));
        }
        // Glasses (item/brewing/glass_<type>, iced: _on; holding a drink: _filled, its drink tinted at tintindex 0)
        for (var glass : com.mowmaster.projectcookbook.Registry.PCBrewing.glasses()) {
            String name = glass.getId().getPath();
            var hasDrink = ItemModelUtils.hasComponent(PCDataComponents.DRINK.get());
            var plain = glassModel(name, hasDrink);
            if (glass.get().type().iceable()) {
                itemModels.itemModelOutput.accept(glass.get(), ItemModelUtils.conditional(ItemModelUtils.hasComponent(PCDataComponents.ICED.get()), glassModel(name + "_on", hasDrink), plain));
            } else {
                itemModels.itemModelOutput.accept(glass.get(), plain);
            }
        }
        itemModels.itemModelOutput.accept(com.mowmaster.projectcookbook.Registry.PCBrewing.BOTTLE_LABEL.get(),
                ItemModelUtils.tintedModel(Identifier.fromNamespaceAndPath(PCReferences.MODID, "item/bottle_label"), new net.minecraft.client.color.item.Dye(0xFF000000 | com.mowmaster.projectcookbook.Brewing.BottleLabel.PAPER)));
        // Climbing vines: hand-made cross models in block/ for the top and the vine under it, with and without fruit
        vine(blockModels, com.mowmaster.projectcookbook.Registry.PCBrewing.HOPS.get(), com.mowmaster.projectcookbook.Registry.PCBrewing.HOPS_PLANT.get(), "hops", "_cones");
        vine(blockModels, com.mowmaster.projectcookbook.Registry.PCBrewing.RED_GRAPE_VINE.get(), com.mowmaster.projectcookbook.Registry.PCBrewing.RED_GRAPE_VINE_PLANT.get(), "red_grape_vine", "_ripe");
        vine(blockModels, com.mowmaster.projectcookbook.Registry.PCBrewing.WHITE_GRAPE_VINE.get(), com.mowmaster.projectcookbook.Registry.PCBrewing.WHITE_GRAPE_VINE_PLANT.get(), "white_grape_vine", "_ripe");
        // Wine: grapes, cuttings, must, the clay jar (one model, block/clay_jar, whatever it holds)
        for (var item : java.util.List.of(com.mowmaster.projectcookbook.Registry.PCBrewing.RED_GRAPES, com.mowmaster.projectcookbook.Registry.PCBrewing.WHITE_GRAPES,
                com.mowmaster.projectcookbook.Registry.PCBrewing.CRUSHED_RED_GRAPES, com.mowmaster.projectcookbook.Registry.PCBrewing.CRUSHED_WHITE_GRAPES,
                com.mowmaster.projectcookbook.Registry.PCBrewing.CRUSHED_SWEET_BERRIES, com.mowmaster.projectcookbook.Registry.PCBrewing.CRUSHED_GLOW_BERRIES)) {
            itemModels.generateFlatItem(item.get(), ModelTemplates.FLAT_ITEM);
        }
        itemModels.generateFlatItem(com.mowmaster.projectcookbook.Registry.PCBrewing.RED_GRAPE_CUTTING.get(), ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(com.mowmaster.projectcookbook.Registry.PCBrewing.WHITE_GRAPE_CUTTING.get(), ModelTemplates.FLAT_ITEM);
        blockModels.blockStateOutput.accept(MultiVariantGenerator.dispatch(com.mowmaster.projectcookbook.Registry.PCBrewing.CLAY_JAR.get())
                .with(PropertyDispatch.initial(com.mowmaster.projectcookbook.Brewing.FermentingJarBlock.LEVEL).generate(level -> BlockModelGenerators.plainVariant(block("clay_jar")))));
        blockModels.registerSimpleItemModel(com.mowmaster.projectcookbook.Registry.PCBrewing.CLAY_JAR.get(), block("clay_jar"));
        // The alcohol still (block/alcohol_still: its spout to the left of its front), turned to face where it was placed
        blockModels.blockStateOutput.accept(MultiVariantGenerator.dispatch(com.mowmaster.projectcookbook.Registry.PCBrewing.ALCOHOL_STILL.get(), BlockModelGenerators.plainVariant(block("alcohol_still")))
                .with(BlockModelGenerators.ROTATION_HORIZONTAL_FACING));
        blockModels.registerSimpleItemModel(com.mowmaster.projectcookbook.Registry.PCBrewing.ALCOHOL_STILL.get(), block("alcohol_still"));
        // Apiarist: smokers, each drawn with its hand-made model (block/apiarist/smoker_<tier>)
        for (var smoker : com.mowmaster.projectcookbook.Registry.PCApiarist.smokers()) {
            itemModels.itemModelOutput.accept(smoker.get(), ItemModelUtils.plainModel(block("apiarist/" + smoker.getId().getPath())));
        }
        // Apiaries by honey (block/apiary, block/apiary_honey_<1-5>), front to the north
        // Expanded hives: a beehive with a metal top for its tier (block/expanded_hive_<tier>_<empty|honey>)
        blockModels.blockStateOutput.accept(MultiVariantGenerator.dispatch(com.mowmaster.projectcookbook.Registry.PCApiarist.EXPANDED_HIVE.get())
                .with(PropertyDispatch.initial(net.minecraft.world.level.block.BeehiveBlock.HONEY_LEVEL, com.mowmaster.projectcookbook.Apiarist.ExpandedHiveBlock.TIER).generate((level, tier) ->
                        BlockModelGenerators.plainVariant(block("expanded_hive_" + tier + (level >= 5 ? "_honey" : "_empty")))))
                .with(BlockModelGenerators.ROTATION_HORIZONTAL_FACING));
        itemModels.itemModelOutput.accept(com.mowmaster.projectcookbook.Registry.PCApiarist.EXPANDED_HIVE_ITEM.get(), ItemModelUtils.plainModel(block("expanded_hive_1_empty")));
        blockModels.blockStateOutput.accept(MultiVariantGenerator.dispatch(com.mowmaster.projectcookbook.Registry.PCApiarist.APIARY.get())
                .with(PropertyDispatch.initial(com.mowmaster.projectcookbook.Apiarist.ApiaryBlock.HONEY).generate(honey ->
                        BlockModelGenerators.plainVariant(block(honey == 0 ? "apiary" : "apiary_honey_" + honey))))
                .with(BlockModelGenerators.ROTATION_HORIZONTAL_FACING));
        blockModels.registerSimpleItemModel(com.mowmaster.projectcookbook.Registry.PCApiarist.APIARY.get(), block("apiary"));
        // Dairy: bowls (item/dairy/bowl_filled, the filling tinted) and bottles (item/dairy/bottle_filled, the liquid tinted)
        // in each one's colour; flat items; the churn and press (block/butter_churn, block/cheese_press) facing the placer
        Identifier bowlFilled = Identifier.fromNamespaceAndPath(PCReferences.MODID, "item/dairy/bowl_filled");
        Identifier bottleFilled = Identifier.fromNamespaceAndPath(PCReferences.MODID, "item/dairy/bottle_filled");
        Map<DeferredItem<Item>, Integer> bowls = new java.util.LinkedHashMap<>();
        bowls.put(com.mowmaster.projectcookbook.Registry.PCDairy.YOGURT, 0xF4F1E8);
        bowls.put(com.mowmaster.projectcookbook.Registry.PCDairy.SOUR_CREAM, 0xF7F2DC);
        bowls.put(com.mowmaster.projectcookbook.Registry.PCDairy.CREME_FRAICHE, 0xF3E3B4);
        bowls.put(com.mowmaster.projectcookbook.Registry.PCDairy.SKYR, 0xF2F4F6);
        bowls.put(com.mowmaster.projectcookbook.Registry.PCDairy.LABNEH, 0xEDE2C6);
        bowls.put(com.mowmaster.projectcookbook.Registry.PCDairy.QUARK, 0xF1EAD2);
        bowls.put(com.mowmaster.projectcookbook.Registry.PCDairy.COTTAGE_CHEESE, 0xEFE6CB);
        for (var bowl : bowls.entrySet()) {
            itemModels.itemModelOutput.accept(bowl.getKey().get(), ItemModelUtils.tintedModel(bowlFilled, ItemModelUtils.constantTint(-1), new net.minecraft.client.color.item.Dye(0xFF000000 | bowl.getValue())));
        }
        Map<DeferredItem<Item>, Integer> bottles = new java.util.LinkedHashMap<>();
        bottles.put(com.mowmaster.projectcookbook.Registry.PCDairy.CREAM, 0xFBF3D5);
        bottles.put(com.mowmaster.projectcookbook.Registry.PCDairy.KEFIR, 0xEEF1F2);
        bottles.put(com.mowmaster.projectcookbook.Registry.PCDairy.FILMJOLK, 0xF1ECDD);
        bottles.put(com.mowmaster.projectcookbook.Registry.PCDairy.AMASI, 0xE8E0C8);
        bottles.put(com.mowmaster.projectcookbook.Registry.PCDairy.KUMIS, 0xE9EBE0);
        bottles.put(com.mowmaster.projectcookbook.Registry.PCDairy.BUTTERMILK, 0xF0EEDC);
        bottles.put(com.mowmaster.projectcookbook.Registry.PCDairy.LASSI, 0xF5E7B0);
        bottles.put(com.mowmaster.projectcookbook.Registry.PCDairy.AYRAN, 0xF6F7F2);
        for (var bottle : bottles.entrySet()) {
            itemModels.itemModelOutput.accept(bottle.getKey().get(), ItemModelUtils.tintedModel(bottleFilled, new net.minecraft.client.color.item.Dye(0xFF000000 | bottle.getValue()), ItemModelUtils.constantTint(-1)));
        }
        for (var item : java.util.List.of(com.mowmaster.projectcookbook.Registry.PCDairy.CURDS, com.mowmaster.projectcookbook.Registry.PCDairy.KEFIR_GRAINS,
                com.mowmaster.projectcookbook.Registry.PCDairy.RENNET, com.mowmaster.projectcookbook.Registry.PCDairy.BUTTER, com.mowmaster.projectcookbook.Registry.PCDairy.CULTURED_BUTTER,
                com.mowmaster.projectcookbook.Registry.PCDairy.CHEESE_WEDGE, com.mowmaster.projectcookbook.Registry.PCDairy.BLUE_CHEESE_WEDGE,
                com.mowmaster.projectcookbook.Registry.PCDairy.BLUE_MOULD, com.mowmaster.projectcookbook.Registry.PCDairy.ROMANO_WEDGE, com.mowmaster.projectcookbook.Registry.PCDairy.MOZZARELLA, com.mowmaster.projectcookbook.Registry.PCDairy.RICOTTA)) {
            itemModels.generateFlatItem(item.get(), ModelTemplates.FLAT_ITEM);
        }
        itemModels.generateFlatItem(com.mowmaster.projectcookbook.Registry.PCDairy.DAIRY_THERMOMETER.get(), ModelTemplates.FLAT_ITEM);
        // Cheese wheels: cake-sized 3D models (item/cheese/cheese_wheel_<cut>, blue cheese: _blue), one per wedges cut
        // (custom_model_data's first float); the rind tinted natural, or the wax's colour (beeswax, or dyed). A label is drawn
        // over it (item/cheese/label_<side>_<cut>: its side is the second float) in its colour (the first colour).
        // Set-down wheels draw this same model (CheeseWheelEntityRenderer).
        itemModels.itemModelOutput.accept(com.mowmaster.projectcookbook.Registry.PCDairy.CHEESE_WHEEL.get(), ItemModelUtils.composite(
                byCheeseCut(cut -> cheeseWheel(cut)),
                ItemModelUtils.conditional(ItemModelUtils.hasComponent(PCDataComponents.BOTTLE_LABEL.get()), cheeseLabel(), new net.minecraft.client.renderer.item.EmptyModel.Unbaked())));
        // Smoking: the smoker firebox (block/smoker_firebox, its opening facing the placer; logs inside by fuel:
        // smoker_firebox_fuel_<one..four>) and smoke (block/smoke, a faint
        // translucent haze; every heat looks the same)
        blockModels.blockStateOutput.accept(MultiVariantGenerator.dispatch(com.mowmaster.projectcookbook.Registry.PCSmoking.SMOKER_FIREBOX.get())
                .with(PropertyDispatch.initial(StoveBlock.FUEL).generate(fuel -> BlockModelGenerators.plainVariant(block(fuel == 0 ? "smoker_firebox"
                        : "smoker_firebox_fuel_" + new String[]{"", "one", "two", "three", "four"}[fuel]))))
                .with(BlockModelGenerators.ROTATION_HORIZONTAL_FACING));
        blockModels.registerSimpleItemModel(com.mowmaster.projectcookbook.Registry.PCSmoking.SMOKER_FIREBOX.get(), block("smoker_firebox"));
        blockModels.blockStateOutput.accept(BlockModelGenerators.createSimpleBlock(com.mowmaster.projectcookbook.Registry.PCSmoking.SMOKE.get(), BlockModelGenerators.plainVariant(block("smoke"))));
        // The smoker box (block/smoker_box placed, item/smoker_box held: the same model, each with its texture from its own
        // atlas, as a block model can't use item textures), the smoking chain (the vanilla iron chain's models) and
        // the smoking hook (block/smoking_hook, facing the placer)
        blockModels.blockStateOutput.accept(BlockModelGenerators.createSimpleBlock(com.mowmaster.projectcookbook.Registry.PCSmoking.SMOKER_BOX.get(),
                BlockModelGenerators.plainVariant(block("smoker_box"))));
        itemModels.itemModelOutput.accept(com.mowmaster.projectcookbook.Registry.PCSmoking.SMOKER_BOX_ITEM.get(), ItemModelUtils.plainModel(Identifier.fromNamespaceAndPath(PCReferences.MODID, "item/smoker_box")));
        blockModels.blockStateOutput.accept(BlockModelGenerators.createSimpleBlock(com.mowmaster.projectcookbook.Registry.PCSmoking.SMOKING_CHAIN.get(),
                BlockModelGenerators.plainVariant(Identifier.withDefaultNamespace("block/iron_chain"))));
        itemModels.itemModelOutput.accept(com.mowmaster.projectcookbook.Registry.PCSmoking.SMOKING_CHAIN_ITEM.get(), ItemModelUtils.plainModel(Identifier.withDefaultNamespace("item/iron_chain")));
        facingModelBlock(blockModels, com.mowmaster.projectcookbook.Registry.PCSmoking.SMOKING_HOOK.get(), "smoking_hook");
        // The churn: its barrel (block/butter_churn) and, as dasher=true (never set in the world), the dasher
        // (block/butter_churn_dasher) that Client/ButterChurnRenderer draws moving; the item shows both, the barrel in its
        // cask wood's colour (dyed_color, as the cask)
        blockModels.blockStateOutput.accept(MultiVariantGenerator.dispatch(com.mowmaster.projectcookbook.Registry.PCDairy.BUTTER_CHURN.get())
                .with(PropertyDispatch.initial(com.mowmaster.projectcookbook.Dairy.ButterChurnBlock.DASHER)
                        .select(false, BlockModelGenerators.plainVariant(block("butter_churn")))
                        .select(true, BlockModelGenerators.plainVariant(block("butter_churn_dasher"))))
                .with(BlockModelGenerators.ROTATION_HORIZONTAL_FACING));
        itemModels.itemModelOutput.accept(com.mowmaster.projectcookbook.Registry.PCDairy.BUTTER_CHURN_ITEM.get(), ItemModelUtils.composite(
                ItemModelUtils.tintedModel(block("butter_churn"), woodTint), ItemModelUtils.plainModel(block("butter_churn_dasher"))));
        blockModels.blockStateOutput.accept(MultiVariantGenerator.dispatch(com.mowmaster.projectcookbook.Registry.PCDairy.CHEESE_PRESS.get(), BlockModelGenerators.plainVariant(block("cheese_press")))
                .with(BlockModelGenerators.ROTATION_HORIZONTAL_FACING));
        blockModels.registerSimpleItemModel(com.mowmaster.projectcookbook.Registry.PCDairy.CHEESE_PRESS.get(), block("cheese_press"));
        // Fermenting: vinegar (the dairy bottle model, its liquid in the vinegar's colour: minecraft:dyed_color), mother of vinegar
        itemModels.itemModelOutput.accept(com.mowmaster.projectcookbook.Registry.PCFermenting.VINEGAR.get(), ItemModelUtils.tintedModel(
                Identifier.fromNamespaceAndPath(PCReferences.MODID, "item/dairy/bottle_filled"), new net.minecraft.client.color.item.Dye(0xFFD9B45A), ItemModelUtils.constantTint(-1)));
        itemModels.generateFlatItem(com.mowmaster.projectcookbook.Registry.PCFermenting.MOTHER_OF_VINEGAR.get(), ModelTemplates.FLAT_ITEM);
        // Fish sauce (the dairy bottle model, amber), rakfisk and surströmming
        itemModels.itemModelOutput.accept(com.mowmaster.projectcookbook.Registry.PCFermenting.FISH_SAUCE.get(), ItemModelUtils.tintedModel(
                Identifier.fromNamespaceAndPath(PCReferences.MODID, "item/dairy/bottle_filled"), ItemModelUtils.constantTint(0xFF9A5A1E), ItemModelUtils.constantTint(-1)));
        itemModels.generateFlatItem(com.mowmaster.projectcookbook.Registry.PCFermenting.RAKFISK.get(), ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(com.mowmaster.projectcookbook.Registry.PCFermenting.SURSTROMMING.get(), ModelTemplates.FLAT_ITEM);
        // Kvass (the dairy bottle, brown), boza and tarhana soup (the dairy bowl, tinted), tarhana dough and tarhana
        itemModels.itemModelOutput.accept(com.mowmaster.projectcookbook.Registry.PCFermenting.KVASS.get(), ItemModelUtils.tintedModel(
                Identifier.fromNamespaceAndPath(PCReferences.MODID, "item/dairy/bottle_filled"), ItemModelUtils.constantTint(0xFF8A5A2A), ItemModelUtils.constantTint(-1)));
        itemModels.itemModelOutput.accept(com.mowmaster.projectcookbook.Registry.PCFermenting.BOZA.get(), ItemModelUtils.tintedModel(
                Identifier.fromNamespaceAndPath(PCReferences.MODID, "item/dairy/bowl_filled"), ItemModelUtils.constantTint(-1), ItemModelUtils.constantTint(0xFFD9C08A)));
        itemModels.itemModelOutput.accept(com.mowmaster.projectcookbook.Registry.PCFermenting.TARHANA_SOUP.get(), ItemModelUtils.tintedModel(
                Identifier.fromNamespaceAndPath(PCReferences.MODID, "item/dairy/bowl_filled"), ItemModelUtils.constantTint(-1), ItemModelUtils.constantTint(0xFFD9733A)));
        itemModels.generateFlatItem(com.mowmaster.projectcookbook.Registry.PCFermenting.TARHANA_DOUGH.get(), ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(com.mowmaster.projectcookbook.Registry.PCFermenting.TARHANA.get(), ModelTemplates.FLAT_ITEM);
        for (var pickle : com.mowmaster.projectcookbook.Registry.PCFermenting.pickles()) itemModels.generateFlatItem(pickle.get(), ModelTemplates.FLAT_ITEM);
        // Pantry: measuring tools (item/cooking/<name>_empty, then levelled and heaped by custom_model_data's first float,
        // the fill in the ingredient's colour: its first colour) and spice jars (item/cooking/spicejar_<sm|lg>_<units>)
        net.minecraft.client.color.item.CustomModelDataSource fill = new net.minecraft.client.color.item.CustomModelDataSource(0, 0xFFFFFFFF);
        for (var tool : com.mowmaster.projectcookbook.Registry.PCPantry.measuringTools()) {
            String name = tool.getId().getPath();
            itemModels.itemModelOutput.accept(tool.get(), ItemModelUtils.rangeSelect(new net.minecraft.client.renderer.item.properties.numeric.CustomModelDataProperty(0),
                    ItemModelUtils.plainModel(Identifier.fromNamespaceAndPath(PCReferences.MODID, "item/cooking/" + name + "_empty")),
                    ItemModelUtils.override(ItemModelUtils.tintedModel(Identifier.fromNamespaceAndPath(PCReferences.MODID, "item/cooking/" + name + "_leveled"), fill), 1.0F),
                    ItemModelUtils.override(ItemModelUtils.tintedModel(Identifier.fromNamespaceAndPath(PCReferences.MODID, "item/cooking/" + name), fill), 2.0F)));
        }
        spiceJarModel(itemModels, com.mowmaster.projectcookbook.Registry.PCPantry.SPICE_JAR_SM.get(), "sm", 8, fill);
        spiceJarModel(itemModels, com.mowmaster.projectcookbook.Registry.PCPantry.SPICE_JAR_LG.get(), "lg", 32, fill);
        // Storage canister and bags: by fill (eighths: item/cooking/storage_<canister|bag>_<sm|lg>_<fill>), turned to
        // face the placer; the contents (tintindex 0) and the shell (tintindex 1) tinted from the block entity, and on
        // the item from custom_model_data's colours
        pantryStorage(blockModels, itemModels, com.mowmaster.projectcookbook.Registry.PCPantry.STORAGE_CANISTER_SM.get(), "storage_canister_sm");
        pantryStorage(blockModels, itemModels, com.mowmaster.projectcookbook.Registry.PCPantry.STORAGE_BAG_SM.get(), "storage_bag_sm");
        pantryStorage(blockModels, itemModels, com.mowmaster.projectcookbook.Registry.PCPantry.STORAGE_BAG_LG.get(), "storage_bag_lg");
        // Kitchen furniture: multipart, by surface (block/storage/parts/<name>_...): the body, a counter's stone top, and the
        // door (shut or swung out; _left for the left of a pair, hinged on the other side), each _dyed (greyscale, tinted)
        // once dyed; turned to face the placer. The item is the whole model (block/storage/<name>).
        for (var furniture : java.util.List.of(com.mowmaster.projectcookbook.Registry.PCPantry.CABINET, com.mowmaster.projectcookbook.Registry.PCPantry.COUNTER)) {
            kitchenFurniture(blockModels, furniture.get(), furniture.getId().getPath());
            blockModels.registerSimpleItemModel(furniture.get(), block("storage/" + furniture.getId().getPath()));
        }
        // Field crops: ages 0-7 shown in four stages (block/crops/<crop>_stage<0-3>, crop models), and flat items
        int[] cropStage = {0, 0, 1, 1, 2, 2, 2, 3};
        for (var crop : com.mowmaster.projectcookbook.Registry.PCCrops.Crop.values()) {
            blockModels.blockStateOutput.accept(MultiVariantGenerator.dispatch(com.mowmaster.projectcookbook.Registry.PCCrops.PLANTS.get(crop).get())
                    .with(PropertyDispatch.initial(net.minecraft.world.level.block.CropBlock.AGE).generate(age -> BlockModelGenerators.plainVariant(block("crops/" + crop.id() + "_stage" + cropStage[age])))));
            itemModels.generateFlatItem(com.mowmaster.projectcookbook.Registry.PCCrops.SEEDS.get(crop).get(), ModelTemplates.FLAT_ITEM);
            itemModels.generateFlatItem(com.mowmaster.projectcookbook.Registry.PCCrops.PRODUCE.get(crop).get(), ModelTemplates.FLAT_ITEM);
        }
        for (var cut : com.mowmaster.projectcookbook.Registry.PCCrops.cutProduce()) itemModels.generateFlatItem(cut.get(), ModelTemplates.FLAT_ITEM);
        for (var spice : java.util.List.of(com.mowmaster.projectcookbook.Registry.PCCrops.DRIED_CHILI_PEPPER, com.mowmaster.projectcookbook.Registry.PCCrops.CRUSHED_RED_PEPPER, com.mowmaster.projectcookbook.Registry.PCCrops.DRIED_CAYENNE_PEPPER, com.mowmaster.projectcookbook.Registry.PCCrops.CAYENNE_POWDER, com.mowmaster.projectcookbook.Registry.PCCrops.GROUND_BLACK_PEPPER)) {
            itemModels.generateFlatItem(spice.get(), ModelTemplates.FLAT_ITEM);
        }
        // Herbs: their plants by age (block/herbs/<herb>_stage<age>, cross models), and flat items
        for (var herb : com.mowmaster.projectcookbook.Registry.PCHerbs.Herb.values()) {
            blockModels.blockStateOutput.accept(MultiVariantGenerator.dispatch(com.mowmaster.projectcookbook.Registry.PCHerbs.PLANTS.get(herb).get())
                    .with(PropertyDispatch.initial(com.mowmaster.projectcookbook.Farming.HerbBlock.AGE).generate(age -> BlockModelGenerators.plainVariant(block("herbs/" + herb.id() + "_stage" + age)))));
            itemModels.generateFlatItem(com.mowmaster.projectcookbook.Registry.PCHerbs.SEEDS.get(herb).get(), ModelTemplates.FLAT_ITEM);
            itemModels.generateFlatItem(com.mowmaster.projectcookbook.Registry.PCHerbs.FRESH.get(herb).get(), ModelTemplates.FLAT_ITEM);
            itemModels.generateFlatItem(com.mowmaster.projectcookbook.Registry.PCHerbs.DRIED.get(herb).get(), ModelTemplates.FLAT_ITEM);
            itemModels.generateFlatItem(com.mowmaster.projectcookbook.Registry.PCHerbs.CRUSHED.get(herb).get(), ModelTemplates.FLAT_ITEM);
        }
        // The quern: its base (block/quern_base) and, as top=true (never set in the world), the top and handle
        // (block/quern_top) that Client/QuernRenderer turns; the item shows both. Ground things are flat items.
        blockModels.blockStateOutput.accept(MultiVariantGenerator.dispatch(com.mowmaster.projectcookbook.Registry.PCPantry.QUERN.get())
                .with(PropertyDispatch.initial(com.mowmaster.projectcookbook.Milling.QuernBlock.TOP)
                        .select(false, BlockModelGenerators.plainVariant(block("quern_base")))
                        .select(true, BlockModelGenerators.plainVariant(block("quern_top")))));
        itemModels.itemModelOutput.accept(com.mowmaster.projectcookbook.Registry.PCPantry.QUERN_ITEM.get(), ItemModelUtils.composite(
                ItemModelUtils.plainModel(block("quern_base")), ItemModelUtils.plainModel(block("quern_top"))));
        for (var milled : com.mowmaster.projectcookbook.Registry.PCPantry.millingItems()) itemModels.generateFlatItem(milled.get(), ModelTemplates.FLAT_ITEM);
        // Spice racks (block/storage/spice_rack_<sm|lg>), tinted the colour a block gave them (dyed_color on the item)
        for (var rack : java.util.List.of(com.mowmaster.projectcookbook.Registry.PCPantry.SPICE_RACK_SM, com.mowmaster.projectcookbook.Registry.PCPantry.SPICE_RACK_LG)) {
            Identifier model = block("storage/" + rack.getId().getPath());
            blockModels.blockStateOutput.accept(MultiVariantGenerator.dispatch(rack.get(), BlockModelGenerators.plainVariant(model)).with(BlockModelGenerators.ROTATION_HORIZONTAL_FACING));
            itemModels.itemModelOutput.accept(rack.get().asItem(), ItemModelUtils.tintedModel(model, new net.minecraft.client.color.item.Dye(0xFFFFFFFF)));
        }
        // Foraging: wild food, flat items
        for (var item : com.mowmaster.projectcookbook.Registry.PCForaging.wildFoods()) itemModels.generateFlatItem(item.get(), ModelTemplates.FLAT_ITEM);
        // Preserving: flat items (the notebook, jars, dried, syrup and candied fruit)
        for (var item : com.mowmaster.projectcookbook.Registry.PCPreserving.all()) itemModels.generateFlatItem(item.get(), ModelTemplates.FLAT_ITEM);
        // Aquaculture: the fish net (multipart like iron bars: hand-made models block/aquaculture/fish_net_*), landing net, feed
        fishNet(blockModels, com.mowmaster.projectcookbook.Registry.PCAquaculture.FISH_NET.get());
        itemModels.itemModelOutput.accept(com.mowmaster.projectcookbook.Registry.PCAquaculture.FISH_NET_ITEM.get(),
                ItemModelUtils.plainModel(Identifier.fromNamespaceAndPath(PCReferences.MODID, "item/fish_net")));
        itemModels.generateFlatItem(com.mowmaster.projectcookbook.Registry.PCAquaculture.LANDING_NET.get(), ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(com.mowmaster.projectcookbook.Registry.PCAquaculture.TACKLE_BOX.get(), ModelTemplates.FLAT_ITEM);
        // Fishing rods: hand-made item/<tier>_fishing_rod and _cast (as vanilla's), the cast one while its line is out
        for (var tier : com.mowmaster.projectcookbook.Aquaculture.Fishing.RodTier.values()) {
            String name = tier.getName() + "_fishing_rod";
            itemModels.itemModelOutput.accept(com.mowmaster.projectcookbook.Registry.PCAquaculture.rod(tier).get(), ItemModelUtils.conditional(new net.minecraft.client.renderer.item.properties.conditional.FishingRodCast(),
                    ItemModelUtils.plainModel(Identifier.fromNamespaceAndPath(PCReferences.MODID, "item/" + name + "_cast")),
                    ItemModelUtils.plainModel(Identifier.fromNamespaceAndPath(PCReferences.MODID, "item/" + name))));
        }
        itemModels.generateFlatItem(com.mowmaster.projectcookbook.Registry.PCAquaculture.FISH_FOOD.get(), ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(com.mowmaster.projectcookbook.Registry.PCAquaculture.FISH_PELLETS.get(), ModelTemplates.FLAT_ITEM);
        for (var cut : com.mowmaster.projectcookbook.Registry.PCAquaculture.cuts()) itemModels.generateFlatItem(cut.get(), ModelTemplates.FLAT_ITEM);
        for (var meat : com.mowmaster.projectcookbook.Registry.PCAquaculture.creatureMeats().entrySet()) {
            itemModels.generateFlatItem(meat.getKey().get(), ModelTemplates.FLAT_ITEM);
            itemModels.generateFlatItem(meat.getValue().get(), ModelTemplates.FLAT_ITEM);
        }
        for (var item : java.util.List.of(com.mowmaster.projectcookbook.Registry.PCAquaculture.FISH_HEAD_SOUP, com.mowmaster.projectcookbook.Registry.PCAquaculture.TURTLE_MEAT, com.mowmaster.projectcookbook.Registry.PCAquaculture.COOKED_TURTLE_MEAT, com.mowmaster.projectcookbook.Registry.PCAquaculture.TURTLE_SOUP,
                com.mowmaster.projectcookbook.Registry.PCAquaculture.KELP_SALAD, com.mowmaster.projectcookbook.Registry.PCAquaculture.SEAWEED_SNACKS, com.mowmaster.projectcookbook.Registry.PCAquaculture.PICKLED_SEA_PICKLES, com.mowmaster.projectcookbook.Registry.PCAquaculture.SHARK_FIN, com.mowmaster.projectcookbook.Registry.PCAquaculture.SHARK_FIN_SOUP, com.mowmaster.projectcookbook.Registry.PCAquaculture.SHARK_SPAWN_EGG)) {
            itemModels.generateFlatItem(item.get(), ModelTemplates.FLAT_ITEM);
        }
        // Beer: malt, wort
        itemModels.generateFlatItem(com.mowmaster.projectcookbook.Registry.PCBrewing.HOPS_RHIZOME.get(), ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(com.mowmaster.projectcookbook.Registry.PCBrewing.HOP_CONES.get(), ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(com.mowmaster.projectcookbook.Registry.PCBrewing.MALT.get(), ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(com.mowmaster.projectcookbook.Registry.PCBrewing.CRUSHED_GRAIN.get(), ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(com.mowmaster.projectcookbook.Registry.PCBrewing.CRUSHED_MALT.get(), ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(com.mowmaster.projectcookbook.Registry.PCBrewing.WORT_BUCKET.get(), ModelTemplates.FLAT_ITEM);
        // Our trees (hand-made models in block/trees: column logs, cube planks and leaves, cross saplings)
        for (com.mowmaster.projectcookbook.Registry.PCTrees.Tree tree : com.mowmaster.projectcookbook.Registry.PCTrees.TREES) {
            String name = tree.name();
            pillar(blockModels, tree.log().get(), "trees/" + name + "_log", "trees/" + name + "_log_horizontal");
            pillar(blockModels, tree.strippedLog().get(), "trees/stripped_" + name + "_log", "trees/stripped_" + name + "_log_horizontal");
            pillar(blockModels, tree.logWood().get(), "trees/" + name + "_wood", "trees/" + name + "_wood");
            pillar(blockModels, tree.strippedWood().get(), "trees/stripped_" + name + "_wood", "trees/stripped_" + name + "_wood");
            customModelBlock(blockModels, tree.planks().get(), "trees/" + name + "_planks");
            customModelBlock(blockModels, tree.leaves().get(), "trees/" + name + "_leaves");
            blockModels.blockStateOutput.accept(BlockModelGenerators.createSimpleBlock(tree.sapling().get(), BlockModelGenerators.plainVariant(block("trees/" + name + "_sapling"))));
            itemModels.itemModelOutput.accept(tree.sapling().get().asItem(), ItemModelUtils.plainModel(Identifier.fromNamespaceAndPath(PCReferences.MODID, "item/" + name + "_sapling")));
        }
        for (var hoe : PCFarming.hoes()) {
            itemModels.itemModelOutput.accept(hoe.get(), ItemModelUtils.plainModel(Identifier.fromNamespaceAndPath(PCReferences.MODID, "item/" + hoe.getId().getPath())));
        }
        // The compost bin: the bin only (block/composter_bin); its layers are drawn by Client/CompostBinRenderer
        customModelBlock(blockModels, PCFarming.COMPOST_BIN.get(), "composter_bin");
        itemModels.generateFlatItem(PCFarming.COMPOST.get(), ModelTemplates.FLAT_ITEM);
        // Compost bag: the hand-made two-layer model (item/compost_bag): the bag dyed (brown undyed), the compost at its top as is
        itemModels.itemModelOutput.accept(PCFarming.COMPOST_BAG.get(), ItemModelUtils.tintedModel(Identifier.fromNamespaceAndPath(PCReferences.MODID, "item/compost_bag"),
                new net.minecraft.client.color.item.Dye(0xFF8B5A2B), ItemModelUtils.constantTint(-1)));
        customModelBlock(blockModels, PCFarming.FERTILIZER_BLOCK.get(), "fertilizer_block");
        // Crop sticks: the sticks only; the crop in them is drawn by Client/CropSticksRenderer
        customModelBlock(blockModels, PCFarming.CROP_STICKS.get(), "crop_sticks");
        customModelBlock(blockModels, PCFarming.CROP_BREEDER_STICKS.get(), "crop_breeder_sticks");
        // Watering cans: a model per fill level (block/wateringcan_<tier>_<level>.json), placed or held
        for (var can : PCFarming.wateringCans()) wateringCan(blockModels, itemModels, can.get().getBlock(), can.getId().getPath().substring("watering_can_".length()));

        // Husbandry
        // The guide-scene animal block is invisible; its blockstate points at an empty model
        blockModels.blockStateOutput.accept(BlockModelGenerators.createSimpleBlock(PCHusbandry.GUIDE_ANIMAL.get(),
                BlockModelGenerators.plainVariant(Identifier.fromNamespaceAndPath(PCReferences.MODID, "block/guide_animal"))));
        itemModels.generateFlatItem(PCHusbandry.ANIMAL_TAG.get(), ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(PCHusbandry.GUIDE_TO_ANIMAL_HUSBANDRY.get(), ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(PCHusbandry.FATTENING_GRAIN_MIX.get(), ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(PCHusbandry.HOG_SLOP.get(), ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(PCHusbandry.POULTRY_MASH.get(), ModelTemplates.FLAT_ITEM);

        // Blood basin: a model per blood level (block/blood_basin_<level>.json)
        blockModels.blockStateOutput.accept(MultiVariantGenerator.dispatch(PCButchery.BLOOD_BASIN.get())
                .with(PropertyDispatch.initial(BloodBasinBlock.LEVEL).generate(level ->
                        BlockModelGenerators.plainVariant(Identifier.fromNamespaceAndPath(PCReferences.MODID, "block/blood_basin_" + level)))));
        blockModels.registerSimpleItemModel(PCButchery.BLOOD_BASIN.get(), Identifier.fromNamespaceAndPath(PCReferences.MODID, "block/blood_basin_0"));
        customModelBlock(blockModels, PCBlocks.SERVING_DISH.get(), "serving_dish");
        itemModels.generateFlatItem(PCBlocks.UNFIRED_CLAY_PLATE.get(), ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(PCBlocks.UNFIRED_PORCELAIN_PLATE.get(), ModelTemplates.FLAT_ITEM);

    }

    /**
     * A plate item: the hand-made 3D model (models/block/plate_<tier>.json), switching to the messy one
     * (plate_<tier>_dirty) when it has the projectcookbook:dirty component. Set-down plates draw this same item model.
     */
    private static void plateItem(ItemModelGenerators itemModels, Item item, PlateTier tier) {
        Identifier clean = Identifier.fromNamespaceAndPath(PCReferences.MODID, "block/plate_" + tier.getName());
        // A trencher is eaten rather than left messy
        Identifier dirty = tier.isEdible() ? clean : Identifier.fromNamespaceAndPath(PCReferences.MODID, "block/plate_" + tier.getName() + "_dirty");
        itemModels.itemModelOutput.accept(item, ItemModelUtils.conditional(ItemModelUtils.hasComponent(PCDataComponents.DIRTY.get()),
                ItemModelUtils.plainModel(dirty), ItemModelUtils.plainModel(clean)));
    }

    /** A drink bottle: plain or labelled, each with a wax-tipped cork if sealed (item/brewing/<model>[_labeled][_waxed]). */
    /** A glass: empty (item/brewing/<model>), or holding a drink (<model>_filled, the drink in its colour). */
    private static net.minecraft.client.renderer.item.ItemModel.Unbaked glassModel(String model, net.minecraft.client.renderer.item.properties.conditional.ConditionalItemModelProperty hasDrink) {
        return ItemModelUtils.conditional(hasDrink,
                ItemModelUtils.tintedModel(Identifier.fromNamespaceAndPath(PCReferences.MODID, "item/brewing/" + model + "_filled"), new net.minecraft.client.color.item.Dye(0xFFE3A93B)),
                ItemModelUtils.plainModel(Identifier.fromNamespaceAndPath(PCReferences.MODID, "item/brewing/" + model)));
    }

    private static void drinkBottle(ItemModelGenerators itemModels, Item item, String model) {
        net.minecraft.client.color.item.Dye liquid = new net.minecraft.client.color.item.Dye(0xFFE3A93B);
        net.minecraft.client.color.item.CustomModelDataSource label = new net.minecraft.client.color.item.CustomModelDataSource(0, 0xFF000000 | com.mowmaster.projectcookbook.Brewing.BottleLabel.PAPER);
        var plain = ItemModelUtils.tintedModel(bottleModel(model, ""), liquid);
        var waxed = ItemModelUtils.tintedModel(bottleModel(model, "_waxed"), liquid);
        var labelled = ItemModelUtils.tintedModel(bottleModel(model, "_labeled"), liquid, label);
        var labelledWaxed = ItemModelUtils.tintedModel(bottleModel(model, "_labeled_waxed"), liquid, label);
        var isWaxed = ItemModelUtils.hasComponent(PCDataComponents.WAXED.get());
        itemModels.itemModelOutput.accept(item, ItemModelUtils.conditional(ItemModelUtils.hasComponent(PCDataComponents.BOTTLE_LABEL.get()),
                ItemModelUtils.conditional(isWaxed, labelledWaxed, labelled),
                ItemModelUtils.conditional(isWaxed, waxed, plain)));
    }

    /** A storage canister or bag: blockstates by fill and facing, and its item by fill (custom_model_data), both colours tinted. */
    private static void pantryStorage(BlockModelGenerators blockModels, ItemModelGenerators itemModels, Block block, String name) {
        java.util.function.IntFunction<Identifier> model = fill -> Identifier.fromNamespaceAndPath(PCReferences.MODID, "item/cooking/" + name + "_" + fill);
        blockModels.blockStateOutput.accept(MultiVariantGenerator.dispatch(block)
                .with(PropertyDispatch.initial(com.mowmaster.projectcookbook.Pantry.PantryStorageBlock.FILL).generate(fill -> BlockModelGenerators.plainVariant(model.apply(fill))))
                .with(BlockModelGenerators.ROTATION_HORIZONTAL_FACING));
        var contents = new net.minecraft.client.color.item.CustomModelDataSource(0, 0xFFFFFFFF);
        var shell = new net.minecraft.client.color.item.CustomModelDataSource(1, 0xFFFFFFFF);
        java.util.List<net.minecraft.client.renderer.item.RangeSelectItemModel.Entry> levels = new java.util.ArrayList<>();
        for (int fill = 1; fill <= 8; fill++) levels.add(ItemModelUtils.override(ItemModelUtils.tintedModel(model.apply(fill), contents, shell), fill));
        itemModels.itemModelOutput.accept(block.asItem(), ItemModelUtils.rangeSelect(new net.minecraft.client.renderer.item.properties.numeric.CustomModelDataProperty(0),
                ItemModelUtils.tintedModel(model.apply(0), contents, shell), levels));
    }

    /** A spice jar by how full it is (custom_model_data's first float: units), the spice in its colour. */
    private static void spiceJarModel(ItemModelGenerators itemModels, Item jar, String size, int capacity, net.minecraft.client.color.item.ItemTintSource fill) {
        java.util.List<net.minecraft.client.renderer.item.RangeSelectItemModel.Entry> levels = new java.util.ArrayList<>();
        for (int units = 1; units <= capacity; units++) {
            levels.add(ItemModelUtils.override(ItemModelUtils.tintedModel(Identifier.fromNamespaceAndPath(PCReferences.MODID, "item/cooking/spicejar_" + size + "_" + units), fill), units));
        }
        itemModels.itemModelOutput.accept(jar, ItemModelUtils.rangeSelect(new net.minecraft.client.renderer.item.properties.numeric.CustomModelDataProperty(0),
                ItemModelUtils.plainModel(Identifier.fromNamespaceAndPath(PCReferences.MODID, "item/cooking/spicejar_" + size + "_0")), levels));
    }

    /** A cheese wheel's item model by wedges cut, waxed or not (Dairy/CheeseWheelItem.refreshLook). */
    /** A cheese wheel's model part by wedges cut (Dairy/CheeseWheelItem.refreshLook: custom_model_data's first float). */
    private static net.minecraft.client.renderer.item.ItemModel.Unbaked byCheeseCut(java.util.function.IntFunction<net.minecraft.client.renderer.item.ItemModel.Unbaked> part) {
        java.util.List<net.minecraft.client.renderer.item.RangeSelectItemModel.Entry> cuts = new java.util.ArrayList<>();
        for (int cut = 1; cut < com.mowmaster.projectcookbook.Dairy.CheeseWheelItem.WEDGES; cut++) cuts.add(ItemModelUtils.override(part.apply(cut), cut));
        return ItemModelUtils.rangeSelect(new net.minecraft.client.renderer.item.properties.numeric.CustomModelDataProperty(0), part.apply(0), cuts);
    }

    /** The wheel itself: blue cheese, waxed (in its wax's colour) or a natural rind. */
    private static net.minecraft.client.renderer.item.ItemModel.Unbaked cheeseWheel(int cut) {
        Identifier model = Identifier.fromNamespaceAndPath(PCReferences.MODID, "item/cheese/cheese_wheel_" + cut);
        Identifier blue = Identifier.fromNamespaceAndPath(PCReferences.MODID, "item/cheese/cheese_wheel_" + cut + "_blue");
        return ItemModelUtils.conditional(ItemModelUtils.hasComponent(PCDataComponents.BLUE_VEINED.get()),
                ItemModelUtils.tintedModel(blue, ItemModelUtils.constantTint(0xFF000000 | com.mowmaster.projectcookbook.Dairy.CheeseWheelItem.BLUE_RIND)),
                ItemModelUtils.conditional(ItemModelUtils.hasComponent(PCDataComponents.WAXED.get()),
                        ItemModelUtils.tintedModel(model, new net.minecraft.client.color.item.Dye(0xFF000000 | com.mowmaster.projectcookbook.Dairy.CheeseWheelItem.BEESWAX)),
                        ItemModelUtils.tintedModel(model, ItemModelUtils.constantTint(0xFF000000 | com.mowmaster.projectcookbook.Dairy.CheeseWheelItem.NATURAL_RIND))));
    }

    /** Its label, on its side (custom_model_data's second float: top, north, east, south, west), fitted to what's left uncut. */
    private static net.minecraft.client.renderer.item.ItemModel.Unbaked cheeseLabel() {
        String[] sides = {"top", "north", "east", "south", "west"};
        net.minecraft.client.color.item.CustomModelDataSource color = new net.minecraft.client.color.item.CustomModelDataSource(0, 0xFF000000 | com.mowmaster.projectcookbook.Brewing.BottleLabel.PAPER);
        java.util.function.Function<String, net.minecraft.client.renderer.item.ItemModel.Unbaked> onSide = side -> byCheeseCut(cut ->
                ItemModelUtils.tintedModel(Identifier.fromNamespaceAndPath(PCReferences.MODID, "item/cheese/label_" + side + "_" + cut), color));
        java.util.List<net.minecraft.client.renderer.item.RangeSelectItemModel.Entry> others = new java.util.ArrayList<>();
        for (int side = 1; side < sides.length; side++) others.add(ItemModelUtils.override(onSide.apply(sides[side]), side));
        return ItemModelUtils.rangeSelect(new net.minecraft.client.renderer.item.properties.numeric.CustomModelDataProperty(1), onSide.apply(sides[0]), others);
    }

    /** A cabinet or counter's multipart blockstate (see the call). */
    private static void kitchenFurniture(BlockModelGenerators blockModels, com.mowmaster.projectcookbook.Pantry.KitchenFurnitureBlock block, String name) {
        var generator = net.minecraft.client.data.models.blockstates.MultiPartGenerator.multiPart(block);
        var facingProperty = BlockStateProperties.HORIZONTAL_FACING;
        var type = com.mowmaster.projectcookbook.Pantry.KitchenFurnitureBlock.TYPE;
        Map<net.minecraft.core.Direction, net.minecraft.client.renderer.block.dispatch.VariantMutator> turns = Map.of(
                net.minecraft.core.Direction.NORTH, BlockModelGenerators.NOP, net.minecraft.core.Direction.EAST, BlockModelGenerators.Y_ROT_90,
                net.minecraft.core.Direction.SOUTH, BlockModelGenerators.Y_ROT_180, net.minecraft.core.Direction.WEST, BlockModelGenerators.Y_ROT_270);
        boolean counter = block.style() == com.mowmaster.projectcookbook.Pantry.KitchenFurnitureBlock.Style.COUNTER;
        for (var facing : net.minecraft.core.Direction.Plane.HORIZONTAL) {
            var turn = turns.get(facing);
            for (boolean dyed : new boolean[]{false, true}) {
                String tinted = dyed ? "_dyed" : "";
                generator.with(new net.minecraft.client.data.models.blockstates.ConditionBuilder().term(facingProperty, facing)
                                .term(com.mowmaster.projectcookbook.Pantry.KitchenFurnitureBlock.DYED_BODY, dyed),
                        BlockModelGenerators.plainVariant(block("storage/parts/" + name + "_body" + tinted)).with(turn));
                if (counter) {
                    generator.with(new net.minecraft.client.data.models.blockstates.ConditionBuilder().term(facingProperty, facing)
                                    .term(com.mowmaster.projectcookbook.Pantry.KitchenFurnitureBlock.DYED_TOP, dyed),
                            BlockModelGenerators.plainVariant(block("storage/parts/" + name + "_top" + tinted)).with(turn));
                }
                for (boolean open : new boolean[]{false, true}) {
                    for (boolean left : new boolean[]{false, true}) {
                        var condition = new net.minecraft.client.data.models.blockstates.ConditionBuilder().term(facingProperty, facing)
                                .term(com.mowmaster.projectcookbook.Pantry.KitchenFurnitureBlock.DYED_DOOR, dyed).term(BlockStateProperties.OPEN, open);
                        if (left) condition.term(type, net.minecraft.world.level.block.state.properties.ChestType.LEFT);
                        else condition.term(type, net.minecraft.world.level.block.state.properties.ChestType.SINGLE, net.minecraft.world.level.block.state.properties.ChestType.RIGHT);
                        generator.with(condition, BlockModelGenerators.plainVariant(block("storage/parts/" + name + "_door" + (open ? "_open" : "") + (left ? "_left" : "") + tinted)).with(turn));
                    }
                }
            }
        }
        blockModels.blockStateOutput.accept(generator);
    }

    /** A pane-like block (as iron bars): post, caps and sides by which sides it joins (block/aquaculture/fish_net_*). */
    private static void fishNet(BlockModelGenerators blockModels, Block block) {
        java.util.function.Function<String, net.minecraft.client.data.models.MultiVariant> part = name -> BlockModelGenerators.plainVariant(block("aquaculture/fish_net_" + name));
        var north = net.minecraft.world.level.block.CrossCollisionBlock.NORTH;
        var east = net.minecraft.world.level.block.CrossCollisionBlock.EAST;
        var south = net.minecraft.world.level.block.CrossCollisionBlock.SOUTH;
        var west = net.minecraft.world.level.block.CrossCollisionBlock.WEST;
        java.util.function.Supplier<net.minecraft.client.data.models.blockstates.ConditionBuilder> when = net.minecraft.client.data.models.blockstates.ConditionBuilder::new;
        blockModels.blockStateOutput.accept(net.minecraft.client.data.models.blockstates.MultiPartGenerator.multiPart(block)
                .with(part.apply("post_ends"))
                .with(when.get().term(north, false).term(east, false).term(south, false).term(west, false), part.apply("post"))
                .with(when.get().term(north, true).term(east, false).term(south, false).term(west, false), part.apply("cap"))
                .with(when.get().term(north, false).term(east, true).term(south, false).term(west, false), part.apply("cap").with(BlockModelGenerators.Y_ROT_90))
                .with(when.get().term(north, false).term(east, false).term(south, true).term(west, false), part.apply("cap_alt"))
                .with(when.get().term(north, false).term(east, false).term(south, false).term(west, true), part.apply("cap_alt").with(BlockModelGenerators.Y_ROT_90))
                .with(when.get().term(north, true), part.apply("side"))
                .with(when.get().term(east, true), part.apply("side").with(BlockModelGenerators.Y_ROT_90))
                .with(when.get().term(south, true), part.apply("side_alt"))
                .with(when.get().term(west, true), part.apply("side_alt").with(BlockModelGenerators.Y_ROT_90)));
    }

    private static Identifier bottleModel(String model, String variant) {
        return Identifier.fromNamespaceAndPath(PCReferences.MODID, "item/brewing/" + model + variant);
    }

    /** A climbing vine's top and lower blocks: block/<name>_top(<ripe>) and block/<name>(<ripe>). */
    private static void vine(BlockModelGenerators blockModels, Block head, Block body, String name, String ripe) {
        blockModels.blockStateOutput.accept(MultiVariantGenerator.dispatch(head)
                .with(PropertyDispatch.initial(com.mowmaster.projectcookbook.Brewing.ClimbingVineBlock.RIPE).generate(on -> BlockModelGenerators.plainVariant(block(name + "_top" + (on ? ripe : ""))))));
        blockModels.blockStateOutput.accept(MultiVariantGenerator.dispatch(body)
                .with(PropertyDispatch.initial(com.mowmaster.projectcookbook.Brewing.ClimbingVineBlock.RIPE).generate(on -> BlockModelGenerators.plainVariant(block(name + (on ? ripe : ""))))));
    }

    private static Identifier block(String name) {
        return Identifier.fromNamespaceAndPath(PCReferences.MODID, "block/" + name);
    }

    private static final String[] FUEL_MODELS = {"", "_fuel_one", "_fuel_two", "_fuel_three", "_fuel_four"};

    /** Model name for a stove showing this much fuel: stove_poor, stove_fuel_two_common... */
    private static String fuelModel(String tier, int fuel) {
        return fuel == 0 ? "stove_" + tier : "stove" + FUEL_MODELS[fuel] + "_" + tier;
    }

    private static void stations(BlockModelGenerators blockModels) {
        // Brick stove: by fuel
        blockModels.blockStateOutput.accept(MultiVariantGenerator.dispatch(PCCooking.STOVE_POOR.get())
                .with(PropertyDispatch.initial(StoveBlock.FUEL).generate(fuel -> BlockModelGenerators.plainVariant(block(fuelModel("poor", fuel)))))
                .with(BlockModelGenerators.ROTATION_HORIZONTAL_FACING));
        blockModels.registerSimpleItemModel(PCCooking.STOVE_POOR.get(), block("stove_poor"));
        // Cast-iron stove: by fuel and firebox door
        blockModels.blockStateOutput.accept(MultiVariantGenerator.dispatch(PCCooking.STOVE_COMMON.get())
                .with(PropertyDispatch.initial(StoveBlock.FUEL, BlockStateProperties.OPEN).generate((fuel, open) ->
                        BlockModelGenerators.plainVariant(block(fuelModel("common", fuel) + (open ? "_open" : "")))))
                .with(BlockModelGenerators.ROTATION_HORIZONTAL_FACING));
        blockModels.registerSimpleItemModel(PCCooking.STOVE_COMMON.get(), block("stove_common"));
        // Fine and exquisite stoves: by dial
        dialStove(blockModels, PCCooking.STOVE_FINE.get(), "fine");
        dialStove(blockModels, PCCooking.STOVE_EXQUISITE.get(), "exquisite");
        // Brick oven and cast-iron oven/warmer: one door
        oneDoor(blockModels, PCCooking.OVEN_POOR.get(), "oven_poor");
        oneDoor(blockModels, PCCooking.OVEN_WARMER_COMMON.get(), "oven_warmer_common");
        // Fine and exquisite oven/warmers: oven door and warmer door
        twoDoors(blockModels, PCCooking.OVEN_WARMER_FINE.get(), "oven_warmer_fine");
        twoDoors(blockModels, PCCooking.OVEN_WARMER_EXQUISITE.get(), "oven_warmer_exquisite");
    }

    private static void dialStove(BlockModelGenerators blockModels, Block stove, String tier) {
        blockModels.blockStateOutput.accept(MultiVariantGenerator.dispatch(stove)
                .with(PropertyDispatch.initial(DialStoveBlock.DIAL).generate(dial ->
                        BlockModelGenerators.plainVariant(block("stove_" + tier + (dial == StoveDial.OFF ? "" : "_" + dial.getSerializedName())))))
                .with(BlockModelGenerators.ROTATION_HORIZONTAL_FACING));
        blockModels.registerSimpleItemModel(stove, block("stove_" + tier));
    }

    private static void oneDoor(BlockModelGenerators blockModels, Block unit, String name) {
        blockModels.blockStateOutput.accept(MultiVariantGenerator.dispatch(unit)
                .with(BlockModelGenerators.createBooleanModelDispatch(BlockStateProperties.OPEN, BlockModelGenerators.plainVariant(block(name + "_open")), BlockModelGenerators.plainVariant(block(name))))
                .with(BlockModelGenerators.ROTATION_HORIZONTAL_FACING));
        blockModels.registerSimpleItemModel(unit, block(name));
    }

    private static void twoDoors(BlockModelGenerators blockModels, Block unit, String name) {
        blockModels.blockStateOutput.accept(MultiVariantGenerator.dispatch(unit)
                .with(PropertyDispatch.initial(DualOvenWarmerBlock.OVEN_OPEN, DualOvenWarmerBlock.WARMER_OPEN).generate((oven, warmer) ->
                        BlockModelGenerators.plainVariant(block(name + (oven && warmer ? "_both_open" : oven ? "_oven_open" : warmer ? "_warmer_open" : "")))))
                .with(BlockModelGenerators.ROTATION_HORIZONTAL_FACING));
        blockModels.registerSimpleItemModel(unit, block(name));
    }

    /** A hand-made block model (block/<name>.json) turned by the block's horizontal facing; the item uses the same model. */
    private static void facingModelBlock(BlockModelGenerators blockModels, Block block, String modelName) {
        Identifier model = Identifier.fromNamespaceAndPath(PCReferences.MODID, "block/" + modelName);
        blockModels.blockStateOutput.accept(MultiVariantGenerator.dispatch(block, BlockModelGenerators.plainVariant(model))
                .with(BlockModelGenerators.ROTATION_HORIZONTAL_FACING));
        blockModels.registerSimpleItemModel(block, model);
    }

    private static void wateringCan(BlockModelGenerators blockModels, ItemModelGenerators itemModels, Block can, String tier) {
        blockModels.blockStateOutput.accept(MultiVariantGenerator.dispatch(can)
                .with(PropertyDispatch.initial(WateringCanBlock.LEVEL).generate(level -> BlockModelGenerators.plainVariant(block("wateringcan_" + tier + "_" + level))))
                .with(BlockModelGenerators.ROTATION_HORIZONTAL_FACING));
        Map<Integer, net.minecraft.client.renderer.item.ItemModel.Unbaked> levels = new java.util.HashMap<>();
        for (int level = 0; level <= 6; level++) levels.put(level, ItemModelUtils.plainModel(block("wateringcan_" + tier + "_" + level)));
        itemModels.itemModelOutput.accept(can.asItem(), ItemModelUtils.selectBlockItemProperty(WateringCanBlock.LEVEL, levels.get(0), levels));
    }

    /** A log-like block turned by its axis: the upright model, and the lying one turned to X or Z. The item uses the upright one. */
    private static void pillar(BlockModelGenerators blockModels, Block block, String upright, String lying) {
        blockModels.blockStateOutput.accept(MultiVariantGenerator.dispatch(block)
                .with(PropertyDispatch.initial(BlockStateProperties.AXIS).generate(axis -> switch (axis) {
                    case Y -> BlockModelGenerators.plainVariant(block(upright));
                    case Z -> BlockModelGenerators.plainVariant(block(lying)).with(BlockModelGenerators.X_ROT_90);
                    case X -> BlockModelGenerators.plainVariant(block(lying)).with(BlockModelGenerators.X_ROT_90).with(BlockModelGenerators.Y_ROT_90);
                })));
        blockModels.registerSimpleItemModel(block, block(upright));
    }

    /** Blockstate and item model pointing at a hand-made block model (block/<name>.json). */
    private static void customModelBlock(BlockModelGenerators blockModels, Block block, String modelName) {
        Identifier model = Identifier.fromNamespaceAndPath(PCReferences.MODID, "block/" + modelName);
        blockModels.blockStateOutput.accept(BlockModelGenerators.createSimpleBlock(block, BlockModelGenerators.plainVariant(model)));
        blockModels.registerSimpleItemModel(block, model);
    }
}
