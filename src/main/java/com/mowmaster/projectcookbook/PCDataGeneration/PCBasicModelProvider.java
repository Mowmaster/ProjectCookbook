package com.mowmaster.projectcookbook.PCDataGeneration;

import com.mowmaster.projectcookbook.Items.FirstDraftItemRegistry;
import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Plating.PlateBlock;
import com.mowmaster.projectcookbook.Plating.PlateTier;
import com.mowmaster.projectcookbook.Registry.PCBlocks;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.ModelProvider;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.client.data.models.blockstates.MultiVariantGenerator;
import net.minecraft.client.data.models.model.ItemModelUtils;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.registries.DeferredBlock;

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
        for (Map.Entry<PlateTier, DeferredBlock<PlateBlock>> plate : PCBlocks.PLATES.entrySet()) {
            plateBlock(blockModels, plate.getValue().get(), plate.getKey());
        }
        itemModels.generateFlatItem(PCBlocks.SILVERWARE.get(), ModelTemplates.FLAT_ITEM);
        customModelBlock(blockModels, PCBlocks.SERVING_DISH.get(), "serving_dish");
        itemModels.generateFlatItem(PCBlocks.UNFIRED_CLAY_PLATE.get(), ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(PCBlocks.UNFIRED_PORCELAIN_PLATE.get(), ModelTemplates.FLAT_ITEM);

    }

    /** A plate: clean and messy models (block/plate_<tier>[_dirty].json); the item shows the messy one when dirty. */
    private static void plateBlock(BlockModelGenerators blockModels, Block block, PlateTier tier) {
        Identifier clean = Identifier.fromNamespaceAndPath(PCReferences.MODID, "block/plate_" + tier.getName());
        // A trencher is eaten rather than left messy
        Identifier dirty = tier.isEdible() ? clean : Identifier.fromNamespaceAndPath(PCReferences.MODID, "block/plate_" + tier.getName() + "_dirty");
        blockModels.blockStateOutput.accept(MultiVariantGenerator.dispatch(block)
                .with(BlockModelGenerators.createBooleanModelDispatch(PlateBlock.DIRTY, BlockModelGenerators.plainVariant(dirty), BlockModelGenerators.plainVariant(clean))));
        blockModels.itemModelOutput.accept(block.asItem(), ItemModelUtils.selectBlockItemProperty(PlateBlock.DIRTY,
                ItemModelUtils.plainModel(clean), Map.of(true, ItemModelUtils.plainModel(dirty))));
    }

    /** Blockstate and item model pointing at a hand-made block model (block/<name>.json). */
    private static void customModelBlock(BlockModelGenerators blockModels, Block block, String modelName) {
        Identifier model = Identifier.fromNamespaceAndPath(PCReferences.MODID, "block/" + modelName);
        blockModels.blockStateOutput.accept(BlockModelGenerators.createSimpleBlock(block, BlockModelGenerators.plainVariant(model)));
        blockModels.registerSimpleItemModel(block, model);
    }
}
