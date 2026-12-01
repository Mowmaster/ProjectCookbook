package com.mowmaster.projectcookbook.PCDataGeneration;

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

        // Kitchen: stove (lit/unlit), cutting board and cookware use hand-made models in src/main/resources
        Identifier stove = Identifier.fromNamespaceAndPath(PCReferences.MODID, "block/stove");
        Identifier stoveLit = Identifier.fromNamespaceAndPath(PCReferences.MODID, "block/stove_lit");
        blockModels.blockStateOutput.accept(MultiVariantGenerator.dispatch(PCCooking.STOVE.get())
                .with(BlockModelGenerators.createBooleanModelDispatch(BlockStateProperties.LIT, BlockModelGenerators.plainVariant(stoveLit), BlockModelGenerators.plainVariant(stove)))
                .with(BlockModelGenerators.ROTATION_HORIZONTAL_FACING));
        blockModels.registerSimpleItemModel(PCCooking.STOVE.get(), stove);
        customModelBlock(blockModels, PCCooking.CUTTING_BOARD.get(), "cutting_board");
        itemModels.itemModelOutput.accept(PCCooking.FRYING_PAN.get(), ItemModelUtils.plainModel(Identifier.fromNamespaceAndPath(PCReferences.MODID, "item/frying_pan")));
        itemModels.itemModelOutput.accept(PCCooking.COOKING_POT.get(), ItemModelUtils.plainModel(Identifier.fromNamespaceAndPath(PCReferences.MODID, "item/cooking_pot")));
        itemModels.generateFlatItem(PCCooking.KITCHEN_KNIFE.get(), ModelTemplates.FLAT_HANDHELD_ITEM);
        itemModels.generateFlatItem(PCCooking.FRIED_EGG.get(), ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(PCCooking.BURNT_FOOD.get(), ModelTemplates.FLAT_ITEM);

        // Butchery
        facingModelBlock(blockModels, PCButchery.MEAT_HOOK.get(), "meat_hook");
        facingModelBlock(blockModels, PCButchery.CURING_RACK.get(), "curing_rack");
        // Butcher's knives: hand-made 3D models (item/butcher_knife_<tier>.json)
        for (var knife : PCButchery.butcherKnives()) {
            itemModels.itemModelOutput.accept(knife.get(), ItemModelUtils.plainModel(Identifier.fromNamespaceAndPath(PCReferences.MODID, "item/" + knife.getId().getPath())));
        }
        itemModels.generateFlatItem(PCButchery.GUIDE_TO_BUTCHERING.get(), ModelTemplates.FLAT_ITEM);
        for (Item item : new Item[] {PCButchery.CARCASS.get(), PCButchery.RAW_BACON.get(), PCButchery.COOKED_BACON.get(),
                PCButchery.JERKY.get(), PCButchery.SALT_PORK.get(), PCButchery.DRIED_FISH.get(), PCButchery.BLOOD_BUCKET.get(), PCButchery.BLOOD_BOTTLE.get(),
                PCButchery.BRISKET.get(), PCButchery.COOKED_BRISKET.get(), PCButchery.RIBEYE.get(), PCButchery.COOKED_RIBEYE.get(),
                PCButchery.SIRLOIN.get(), PCButchery.COOKED_SIRLOIN.get(), PCButchery.PORK_LOIN.get(), PCButchery.COOKED_PORK_LOIN.get(),
                PCButchery.RAW_HAM.get(), PCButchery.COOKED_HAM.get(), PCButchery.LAMB_RACK.get(), PCButchery.COOKED_LAMB_RACK.get(),
                PCButchery.LEG_OF_LAMB.get(), PCButchery.ROAST_LEG_OF_LAMB.get(), PCButchery.CHICKEN_BREAST.get(), PCButchery.COOKED_CHICKEN_BREAST.get(),
                PCButchery.DRUMSTICK.get(), PCButchery.COOKED_DRUMSTICK.get()}) {
            itemModels.generateFlatItem(item, ModelTemplates.FLAT_ITEM);
        }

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

    /** A hand-made block model (block/<name>.json) turned by the block's horizontal facing; the item uses the same model. */
    private static void facingModelBlock(BlockModelGenerators blockModels, Block block, String modelName) {
        Identifier model = Identifier.fromNamespaceAndPath(PCReferences.MODID, "block/" + modelName);
        blockModels.blockStateOutput.accept(MultiVariantGenerator.dispatch(block, BlockModelGenerators.plainVariant(model))
                .with(BlockModelGenerators.ROTATION_HORIZONTAL_FACING));
        blockModels.registerSimpleItemModel(block, model);
    }

    /** Blockstate and item model pointing at a hand-made block model (block/<name>.json). */
    private static void customModelBlock(BlockModelGenerators blockModels, Block block, String modelName) {
        Identifier model = Identifier.fromNamespaceAndPath(PCReferences.MODID, "block/" + modelName);
        blockModels.blockStateOutput.accept(BlockModelGenerators.createSimpleBlock(block, BlockModelGenerators.plainVariant(model)));
        blockModels.registerSimpleItemModel(block, model);
    }
}
