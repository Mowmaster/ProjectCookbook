package com.mowmaster.projectcookbook.Registry;

import com.mowmaster.projectcookbook.Butchery.BloodBasinBlock;
import com.mowmaster.projectcookbook.Butchery.CuringRackBlock;
import com.mowmaster.projectcookbook.Butchery.ItemButchersKnife;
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

import java.util.List;

/** Butchery: the butcher's knife, carcasses, the meat hook and curing rack, and the cuts and cured foods they make. */
public class PCButchery {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(PCReferences.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(PCReferences.MODID);

    // Butcher's knives: weapons and quality tools (projectcookbook:quality_tools); animals they kill leave carcasses
    // (Butchery/ButcheryEvents), and they skin and cut carcasses on the meat hook. Each tier uses its vanilla tool
    // material (durability, enchanting, repairs); the damage numbers are set so the knives deal 1.5 (wood) up to 6
    // (netherite), on top of each material's own bonus.
    public static final DeferredItem<ItemButchersKnife> BUTCHER_KNIFE_WOOD = ITEMS.registerItem("butcher_knife_wood", properties -> new ItemButchersKnife(properties.sword(ToolMaterial.WOOD, 3.0F, -2.2F)));
    public static final DeferredItem<ItemButchersKnife> BUTCHER_KNIFE_STONE = ITEMS.registerItem("butcher_knife_stone", properties -> new ItemButchersKnife(properties.sword(ToolMaterial.STONE, 3.0F, -2.2F)));
    public static final DeferredItem<ItemButchersKnife> BUTCHER_KNIFE_COPPER = ITEMS.registerItem("butcher_knife_copper", properties -> new ItemButchersKnife(properties.sword(ToolMaterial.COPPER, 3.5F, -2.2F)));
    public static final DeferredItem<ItemButchersKnife> BUTCHER_KNIFE_IRON = ITEMS.registerItem("butcher_knife_iron", properties -> new ItemButchersKnife(properties.sword(ToolMaterial.IRON, 3.0F, -2.2F)));
    public static final DeferredItem<ItemButchersKnife> BUTCHER_KNIFE_GOLD = ITEMS.registerItem("butcher_knife_gold", properties -> new ItemButchersKnife(properties.sword(ToolMaterial.GOLD, 6.0F, -1.0F)));
    public static final DeferredItem<ItemButchersKnife> BUTCHER_KNIFE_NETHERITE = ITEMS.registerItem("butcher_knife_netherite", properties -> new ItemButchersKnife(properties.sword(ToolMaterial.NETHERITE, 3.0F, -2.2F).fireResistant()));

    /** Every butcher's knife, worst to best. */
    public static List<DeferredItem<ItemButchersKnife>> butcherKnives() {
        return List.of(BUTCHER_KNIFE_WOOD, BUTCHER_KNIFE_STONE, BUTCHER_KNIFE_COPPER, BUTCHER_KNIFE_IRON, BUTCHER_KNIFE_GOLD, BUTCHER_KNIFE_NETHERITE);
    }

    /** Held in the off hand, shows where to cut on hanging carcasses (Client/CarcassRenderer). */
    public static final DeferredItem<Item> GUIDE_TO_BUTCHERING = ITEMS.registerSimpleItem("guide_to_butchering", properties -> properties.stacksTo(1));

    /** A carcass picked up; which mob (and how it looked) is in projectcookbook:carcass. */
    public static final DeferredItem<Item> CARCASS = ITEMS.registerSimpleItem("carcass", properties -> properties.stacksTo(1));

    public static final DeferredBlock<MeatHookBlock> MEAT_HOOK = BLOCKS.registerBlock("meat_hook", MeatHookBlock::new,
            properties -> properties.mapColor(MapColor.METAL).strength(2.0F).sound(SoundType.CHAIN).noOcclusion());
    public static final DeferredItem<BlockItem> MEAT_HOOK_ITEM = ITEMS.registerSimpleBlockItem("meat_hook", MEAT_HOOK);

    /** Collects blood from a carcass bleeding above it. */
    public static final DeferredBlock<BloodBasinBlock> BLOOD_BASIN = BLOCKS.registerBlock("blood_basin", BloodBasinBlock::new,
            properties -> properties.mapColor(MapColor.METAL).strength(1.5F).sound(SoundType.METAL).noOcclusion());
    public static final DeferredItem<BlockItem> BLOOD_BASIN_ITEM = ITEMS.registerSimpleBlockItem("blood_basin", BLOOD_BASIN);
    /** Blood, a cooking pot liquid (projectcookbook:blood). */
    public static final DeferredItem<Item> BLOOD_BUCKET = ITEMS.registerSimpleItem("blood_bucket", properties -> properties.stacksTo(1));
    public static final DeferredItem<Item> BLOOD_BOTTLE = ITEMS.registerSimpleItem("blood_bottle", properties -> properties.stacksTo(16));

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

    // Cuts from the meat hook: raw, and what they fry into
    public static final DeferredItem<Item> BRISKET = rawCut("brisket", 3);
    public static final DeferredItem<Item> COOKED_BRISKET = cookedCut("cooked_brisket", 7);
    public static final DeferredItem<Item> RIBEYE = rawCut("ribeye", 3);
    public static final DeferredItem<Item> COOKED_RIBEYE = cookedCut("cooked_ribeye", 9);
    public static final DeferredItem<Item> SIRLOIN = rawCut("sirloin", 3);
    public static final DeferredItem<Item> COOKED_SIRLOIN = cookedCut("cooked_sirloin", 8);
    public static final DeferredItem<Item> PORK_LOIN = rawCut("pork_loin", 3);
    public static final DeferredItem<Item> COOKED_PORK_LOIN = cookedCut("cooked_pork_loin", 8);
    public static final DeferredItem<Item> RAW_HAM = rawCut("raw_ham", 3);
    public static final DeferredItem<Item> COOKED_HAM = cookedCut("cooked_ham", 8);
    public static final DeferredItem<Item> LAMB_RACK = rawCut("lamb_rack", 2);
    public static final DeferredItem<Item> COOKED_LAMB_RACK = cookedCut("cooked_lamb_rack", 7);
    public static final DeferredItem<Item> LEG_OF_LAMB = rawCut("leg_of_lamb", 3);
    public static final DeferredItem<Item> ROAST_LEG_OF_LAMB = cookedCut("roast_leg_of_lamb", 8);
    public static final DeferredItem<Item> LAMB_SHOULDER = rawCut("lamb_shoulder", 2);
    public static final DeferredItem<Item> ROAST_LAMB_SHOULDER = cookedCut("roast_lamb_shoulder", 7);
    // Grown sheep: mutton
    public static final DeferredItem<Item> MUTTON_CHOP = rawCut("mutton_chop", 2);
    public static final DeferredItem<Item> COOKED_MUTTON_CHOP = cookedCut("cooked_mutton_chop", 7);
    public static final DeferredItem<Item> LEG_OF_MUTTON = rawCut("leg_of_mutton", 3);
    public static final DeferredItem<Item> ROAST_LEG_OF_MUTTON = cookedCut("roast_leg_of_mutton", 8);
    // Calves: veal
    public static final DeferredItem<Item> VEAL_CHOP = rawCut("veal_chop", 2);
    public static final DeferredItem<Item> COOKED_VEAL_CHOP = cookedCut("cooked_veal_chop", 7);
    public static final DeferredItem<Item> VEAL_CUTLET = rawCut("veal_cutlet", 2);
    public static final DeferredItem<Item> COOKED_VEAL_CUTLET = cookedCut("cooked_veal_cutlet", 7);
    public static final DeferredItem<Item> VEAL_SHANK = rawCut("veal_shank", 3);
    public static final DeferredItem<Item> BRAISED_VEAL_SHANK = cookedCut("braised_veal_shank", 8);
    public static final DeferredItem<Item> CHICKEN_BREAST = rawCut("chicken_breast", 2);
    public static final DeferredItem<Item> COOKED_CHICKEN_BREAST = cookedCut("cooked_chicken_breast", 6);
    public static final DeferredItem<Item> DRUMSTICK = rawCut("drumstick", 1);
    public static final DeferredItem<Item> COOKED_DRUMSTICK = cookedCut("cooked_drumstick", 4);

    // For Italian cooking: the T-bone (between sirloin and round), pork cheek and belly, ground beef (beef cut 12 times on
    // the cutting board), and the cured pork made from cheek and belly: seasoned (salt and black pepper, in a mixing
    // bowl), then guanciale air-cured on a hook out of the smoke, pancetta cured in cold smoke on a hook
    public static final DeferredItem<Item> T_BONE = rawCut("t_bone", 4);
    public static final DeferredItem<Item> COOKED_T_BONE = cookedCut("cooked_t_bone", 10);
    public static final DeferredItem<Item> PORK_CHEEK = rawCut("pork_cheek", 2);
    public static final DeferredItem<Item> PORK_BELLY = rawCut("pork_belly", 3);
    public static final DeferredItem<Item> GROUND_BEEF = rawCut("ground_beef", 2);
    public static final DeferredItem<Item> SEASONED_PORK_CHEEK = rawCut("seasoned_pork_cheek", 2);
    public static final DeferredItem<Item> SEASONED_PORK_BELLY = rawCut("seasoned_pork_belly", 3);
    public static final DeferredItem<Item> GUANCIALE = cookedCut("guanciale", 4);
    public static final DeferredItem<Item> PANCETTA = cookedCut("pancetta", 4);

    public static List<DeferredItem<Item>> italianMeats() {
        return List.of(T_BONE, COOKED_T_BONE, PORK_CHEEK, PORK_BELLY, GROUND_BEEF, SEASONED_PORK_CHEEK, SEASONED_PORK_BELLY, GUANCIALE, PANCETTA);
    }

    private static DeferredItem<Item> rawCut(String name, int nutrition) {
        return ITEMS.registerSimpleItem(name, properties -> properties.food(new FoodProperties.Builder().nutrition(nutrition).saturationModifier(0.3F).build(), qualityFood()));
    }

    private static DeferredItem<Item> cookedCut(String name, int nutrition) {
        return ITEMS.registerSimpleItem(name, properties -> properties.food(new FoodProperties.Builder().nutrition(nutrition).saturationModifier(0.8F).build(), qualityFood()));
    }

    public static void register(IEventBus eventBus) {
        BLOCKS.register(eventBus);
        ITEMS.register(eventBus);
    }
}
