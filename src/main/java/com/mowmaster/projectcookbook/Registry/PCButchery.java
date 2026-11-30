package com.mowmaster.projectcookbook.Registry;

import com.mowmaster.projectcookbook.Butchery.CuringRackBlock;
import com.mowmaster.projectcookbook.Butchery.MeatHookBlock;
import com.mowmaster.projectcookbook.Food.QualityScaledEffects;
import com.mowmaster.projectcookbook.PCReferences;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Butchery: the butcher's knife, carcasses, the meat hook and curing rack, and the cuts and cured foods they make. */
public class PCButchery {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(PCReferences.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(PCReferences.MODID);

    /** A weapon (iron sword damage, a little faster) and a quality tool; animals it kills drop carcasses (Butchery/ButcheryEvents). */
    public static final DeferredItem<Item> BUTCHER_KNIFE = ITEMS.registerSimpleItem("butcher_knife", properties -> properties.sword(ToolMaterial.IRON, 2.5F, -2.2F));

    /** A carcass; which animal is in projectcookbook:carcass. */
    public static final DeferredItem<Item> CARCASS = ITEMS.registerSimpleItem("carcass", properties -> properties.stacksTo(1));
    /** Only drawn on the meat hook once a carcass is skinned. */
    public static final DeferredItem<Item> SKINNED_CARCASS = ITEMS.registerSimpleItem("skinned_carcass", properties -> properties.stacksTo(1));

    public static final DeferredBlock<MeatHookBlock> MEAT_HOOK = BLOCKS.registerBlock("meat_hook", MeatHookBlock::new,
            properties -> properties.mapColor(MapColor.METAL).strength(2.0F).sound(SoundType.CHAIN).noOcclusion());
    public static final DeferredItem<BlockItem> MEAT_HOOK_ITEM = ITEMS.registerSimpleBlockItem("meat_hook", MEAT_HOOK);

    public static final DeferredBlock<CuringRackBlock> CURING_RACK = BLOCKS.registerBlock("curing_rack", CuringRackBlock::new,
            properties -> properties.mapColor(MapColor.WOOD).strength(1.0F).sound(SoundType.WOOD).noOcclusion());
    public static final DeferredItem<BlockItem> CURING_RACK_ITEM = ITEMS.registerSimpleBlockItem("curing_rack", CURING_RACK);

    // Cuts and cured foods. Their buffs scale with quality (bonus saturation).
    private static Consumable qualityFood() {
        return Consumables.defaultFood().onConsume(QualityScaledEffects.saturationOnly()).build();
    }

    public static final DeferredItem<Item> RAW_BACON = ITEMS.registerSimpleItem("raw_bacon",
            properties -> properties.food(new FoodProperties.Builder().nutrition(2).saturationModifier(0.3F).build(), qualityFood()));
    public static final DeferredItem<Item> COOKED_BACON = ITEMS.registerSimpleItem("cooked_bacon",
            properties -> properties.food(new FoodProperties.Builder().nutrition(6).saturationModifier(0.8F).build(), qualityFood()));
    public static final DeferredItem<Item> JERKY = ITEMS.registerSimpleItem("jerky",
            properties -> properties.food(new FoodProperties.Builder().nutrition(5).saturationModifier(0.7F).build(), qualityFood()));
    public static final DeferredItem<Item> SALT_PORK = ITEMS.registerSimpleItem("salt_pork",
            properties -> properties.food(new FoodProperties.Builder().nutrition(6).saturationModifier(0.7F).build(), qualityFood()));
    public static final DeferredItem<Item> DRIED_FISH = ITEMS.registerSimpleItem("dried_fish",
            properties -> properties.food(new FoodProperties.Builder().nutrition(5).saturationModifier(0.6F).build(), qualityFood()));

    public static void register(IEventBus eventBus) {
        BLOCKS.register(eventBus);
        ITEMS.register(eventBus);
    }
}
