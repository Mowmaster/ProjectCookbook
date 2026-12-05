package com.mowmaster.projectcookbook.Registry;

import com.mowmaster.projectcookbook.Apiarist.SmokerItem;
import com.mowmaster.projectcookbook.Apiarist.SmokerTier;
import com.mowmaster.projectcookbook.PCReferences;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.List;

/** The Apiarist: bee smokers, expanded hives and apiaries. */
public class PCApiarist {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(PCReferences.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(PCReferences.MODID);
    public static final DeferredRegister<net.minecraft.world.entity.ai.village.poi.PoiType> POI_TYPES = DeferredRegister.create(net.minecraft.core.registries.Registries.POINT_OF_INTEREST_TYPE, PCReferences.MODID);

    /** A beehive smoked bigger: houses more bees (Apiarist/ExpandedHiveBlock). */
    public static final DeferredBlock<com.mowmaster.projectcookbook.Apiarist.ExpandedHiveBlock> EXPANDED_HIVE = BLOCKS.registerBlock("expanded_hive", com.mowmaster.projectcookbook.Apiarist.ExpandedHiveBlock::new,
            properties -> properties.mapColor(MapColor.WOOD).instrument(net.minecraft.world.level.block.state.properties.NoteBlockInstrument.BASS).strength(0.6F).sound(SoundType.WOOD).ignitedByLava());
    public static final DeferredItem<BlockItem> EXPANDED_HIVE_ITEM = ITEMS.registerSimpleBlockItem("expanded_hive", EXPANDED_HIVE);
    /** Bees find expanded hives as they find any hive: they're a bee home (data/minecraft/tags/point_of_interest_type/bee_home). */
    public static final net.neoforged.neoforge.registries.DeferredHolder<net.minecraft.world.entity.ai.village.poi.PoiType, net.minecraft.world.entity.ai.village.poi.PoiType> EXPANDED_HIVE_POI = POI_TYPES.register("expanded_hive",
            () -> new net.minecraft.world.entity.ai.village.poi.PoiType(java.util.Set.copyOf(EXPANDED_HIVE.get().getStateDefinition().getPossibleStates()), 0, 1));

    /** Goes under a hive (up to 3 stacked) and fills with extra honey (Apiarist/ApiaryBlock). */
    public static final DeferredBlock<com.mowmaster.projectcookbook.Apiarist.ApiaryBlock> APIARY = BLOCKS.registerBlock("apiary", com.mowmaster.projectcookbook.Apiarist.ApiaryBlock::new,
            properties -> properties.mapColor(MapColor.WOOD).instrument(net.minecraft.world.level.block.state.properties.NoteBlockInstrument.BASS).strength(0.6F).sound(SoundType.WOOD).ignitedByLava());
    public static final DeferredItem<BlockItem> APIARY_ITEM = ITEMS.registerSimpleBlockItem("apiary", APIARY);

    public static final DeferredItem<SmokerItem> SMOKER_WOODEN = smoker(SmokerTier.WOODEN);
    public static final DeferredItem<SmokerItem> SMOKER_STONE = smoker(SmokerTier.STONE);
    public static final DeferredItem<SmokerItem> SMOKER_COPPER = smoker(SmokerTier.COPPER);
    public static final DeferredItem<SmokerItem> SMOKER_IRON = smoker(SmokerTier.IRON);
    public static final DeferredItem<SmokerItem> SMOKER_GOLD = smoker(SmokerTier.GOLD);
    public static final DeferredItem<SmokerItem> SMOKER_NETHERITE = smoker(SmokerTier.NETHERITE);

    private static DeferredItem<SmokerItem> smoker(SmokerTier tier) {
        return ITEMS.registerItem("smoker_" + tier.getName(), properties -> new SmokerItem(tier, properties), properties -> properties.stacksTo(1));
    }

    public static List<DeferredItem<SmokerItem>> smokers() {
        return List.of(SMOKER_WOODEN, SMOKER_STONE, SMOKER_COPPER, SMOKER_IRON, SMOKER_GOLD, SMOKER_NETHERITE);
    }

    public static void register(IEventBus eventBus) {
        BLOCKS.register(eventBus);
        ITEMS.register(eventBus);
        POI_TYPES.register(eventBus);
    }
}
