package com.mowmaster.projectcookbook.Registry;

import com.mojang.serialization.Codec;
import com.mowmaster.projectcookbook.Butchery.CarcassMob;
import com.mowmaster.projectcookbook.Cooking.Cooktop;
import com.mowmaster.projectcookbook.Farming.CompostContents;
import com.mowmaster.projectcookbook.Food.FreshState;
import com.mowmaster.projectcookbook.Husbandry.AnimalCare;
import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Plating.PlateContents;
import com.mowmaster.projectcookbook.Plating.ServingDishContents;
import com.mowmaster.projectcookbook.Quality.QualityTier;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Unit;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class PCDataComponents {
    public static final DeferredRegister.DataComponents COMPONENTS = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, PCReferences.MODID);

    /** Quality level of an ingredient or food, 0 (Poor 1 star) to 14 (Masterwork 3 stars). Missing means 0. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> QUALITY = COMPONENTS.registerComponentType("quality",
            builder -> builder.persistent(Codec.intRange(QualityTier.MIN_LEVEL, QualityTier.MAX_LEVEL)).networkSynchronized(ByteBufCodecs.VAR_INT));

    /** What's on a plate item (a served meal you can carry and set down again). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<PlateContents>> PLATE_CONTENTS = COMPONENTS.registerComponentType("plate_contents",
            builder -> builder.persistent(PlateContents.CODEC).networkSynchronized(PlateContents.STREAM_CODEC));

    /** Warm or chilled food, and until when (Food/Freshness). */
    /** What a kitchen container or measuring tool holds (Pantry/PantryContents), and a container's label (Pantry/PantryLabel). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<com.mowmaster.projectcookbook.Pantry.PantryContents>> PANTRY_CONTENTS = COMPONENTS.registerComponentType("pantry_contents",
            builder -> builder.persistent(com.mowmaster.projectcookbook.Pantry.PantryContents.CODEC).networkSynchronized(com.mowmaster.projectcookbook.Pantry.PantryContents.STREAM_CODEC));
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<com.mowmaster.projectcookbook.Pantry.PantryLabel>> PANTRY_LABEL = COMPONENTS.registerComponentType("pantry_label",
            builder -> builder.persistent(com.mowmaster.projectcookbook.Pantry.PantryLabel.CODEC).networkSynchronized(com.mowmaster.projectcookbook.Pantry.PantryLabel.STREAM_CODEC));

    /** Smoked, or being smoked: how far it has cooked, its smoke and flavour (Smoking/SmokedFood). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<com.mowmaster.projectcookbook.Smoking.SmokedFood>> SMOKED = COMPONENTS.registerComponentType("smoked",
            builder -> builder.persistent(com.mowmaster.projectcookbook.Smoking.SmokedFood.CODEC).networkSynchronized(com.mowmaster.projectcookbook.Smoking.SmokedFood.STREAM_CODEC));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<FreshState>> FRESH = COMPONENTS.registerComponentType("fresh",
            builder -> builder.persistent(FreshState.CODEC).networkSynchronized(FreshState.STREAM_CODEC));

    /** The dish on a carried serving dish. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ServingDishContents>> SERVING_DISH_CONTENTS = COMPONENTS.registerComponentType("serving_dish_contents",
            builder -> builder.persistent(ServingDishContents.CODEC).networkSynchronized(ServingDishContents.STREAM_CODEC));

    /** Food made at one of our workstations or machines: only that gives food effects (Food/Prepared). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Unit>> PREPARED = COMPONENTS.registerComponentType("prepared",
            builder -> builder.persistent(Unit.CODEC).networkSynchronized(Unit.STREAM_CODEC));

    /** A messy plate, left after a meal; washed off in a water cauldron. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Unit>> DIRTY = COMPONENTS.registerComponentType("dirty",
            builder -> builder.persistent(Unit.CODEC).networkSynchronized(Unit.STREAM_CODEC));

    /** Which mob a carcass is, and how it looked. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<CarcassMob>> CARCASS = COMPONENTS.registerComponentType("carcass",
            builder -> builder.persistent(CarcassMob.CODEC).networkSynchronized(CarcassMob.STREAM_CODEC));

    /** How fat the animal was (1 to AnimalCare.MAX_FATNESS): more cuts from its carcass. Missing means lean. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> FATNESS = COMPONENTS.registerComponentType("fatness",
            builder -> builder.persistent(Codec.intRange(1, AnimalCare.MAX_FATNESS)).networkSynchronized(ByteBufCodecs.VAR_INT));

    /** What's in a pan or pot picked up off a burner (and how hot it was), so it can be set down again. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Cooktop>> COOKTOP = COMPONENTS.registerComponentType("cooktop",
            builder -> builder.persistent(Cooktop.CODEC).networkSynchronized(ByteBufCodecs.fromCodecWithRegistries(Cooktop.CODEC)));

    /** A frying pan's seasoning stars left (1 to 9; missing means none). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> SEASONING = COMPONENTS.registerComponentType("seasoning",
            builder -> builder.persistent(Codec.intRange(1, 9)).networkSynchronized(ByteBufCodecs.VAR_INT));

    /** Food cooked in too much oil (a star worse). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Unit>> GREASY = COMPONENTS.registerComponentType("greasy",
            builder -> builder.persistent(Unit.CODEC).networkSynchronized(Unit.STREAM_CODEC));

    /** How done a cut cooked by degrees was taken out: rare, medium or well done (CookPreference). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<com.mowmaster.projectcookbook.Cooking.CookPreference.Degree>> DONENESS = COMPONENTS.registerComponentType("doneness",
            builder -> builder.persistent(com.mowmaster.projectcookbook.Cooking.CookPreference.Degree.CODEC)
                    .networkSynchronized(ByteBufCodecs.idMapper(i -> com.mowmaster.projectcookbook.Cooking.CookPreference.Degree.values()[i], Enum::ordinal)));

    /** The recipe chosen in a cookbook (the dish's id), for the cookware to follow. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Identifier>> SELECTED_RECIPE = COMPONENTS.registerComponentType("selected_recipe",
            builder -> builder.persistent(Identifier.CODEC).networkSynchronized(Identifier.STREAM_CODEC));

    /** How strong a pot dish's serving is in each key ingredient (Cookbook/DishStrength). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<java.util.Map<Identifier, Float>>> DISH_STRENGTH = COMPONENTS.registerComponentType("dish_strength",
            builder -> builder.persistent(com.mowmaster.projectcookbook.Cookbook.DishStrength.CODEC).networkSynchronized(ByteBufCodecs.fromCodec(com.mowmaster.projectcookbook.Cookbook.DishStrength.CODEC)));

    /**
     * The herbs and spices in the whole batch a pot dish came from, in units (Food/FoodEffects): every serving gets their
     * full effect, however many servings the batch made.
     */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<java.util.Map<Identifier, Integer>>> DISH_SEASONINGS = COMPONENTS.registerComponentType("dish_seasonings",
            builder -> builder.persistent(com.mowmaster.projectcookbook.Food.FoodEffects.SEASONINGS_CODEC).networkSynchronized(ByteBufCodecs.fromCodec(com.mowmaster.projectcookbook.Food.FoodEffects.SEASONINGS_CODEC)));

    /** Whose milk a dish's dairy is (Food/DishMilk; none: cow's). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<com.mowmaster.projectcookbook.Dairy.MilkKind>> DISH_MILK = COMPONENTS.registerComponentType("dish_milk",
            builder -> builder.persistent(com.mowmaster.projectcookbook.Dairy.MilkKind.CODEC).networkSynchronized(ByteBufCodecs.fromCodec(com.mowmaster.projectcookbook.Dairy.MilkKind.CODEC)));

    /** The liquid a dish was cooked or mixed in, by the bucket that pours it, when it has an effect of its own (Food/DishMilk). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Identifier>> DISH_LIQUID = COMPONENTS.registerComponentType("dish_liquid",
            builder -> builder.persistent(Identifier.CODEC).networkSynchronized(ByteBufCodecs.fromCodec(Identifier.CODEC)));

    /** A Romano cheese wheel: pressed double-salted (Dairy/CheeseWheelItem.isRomano). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Unit>> ROMANO = COMPONENTS.registerComponentType("romano",
            builder -> builder.persistent(Unit.CODEC).networkSynchronized(Unit.STREAM_CODEC));

    /** What a compost adds to the soil. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<CompostContents>> COMPOST = COMPONENTS.registerComponentType("compost",
            builder -> builder.persistent(CompostContents.CODEC).networkSynchronized(CompostContents.STREAM_CODEC));

    /** A seed's six genes (Farming/CropGenes), from crop sticks; seeds without it are wild. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<com.mowmaster.projectcookbook.Farming.CropGenes>> SEED_GENES = COMPONENTS.registerComponentType("seed_genes",
            builder -> builder.persistent(com.mowmaster.projectcookbook.Farming.CropGenes.CODEC).networkSynchronized(com.mowmaster.projectcookbook.Farming.CropGenes.STREAM_CODEC));

    /** Water in a watering can, in mB (Farming/WateringCanItem). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> WATER = COMPONENTS.registerComponentType("water",
            builder -> builder.persistent(Codec.intRange(0, 1_000_000)).networkSynchronized(ByteBufCodecs.VAR_INT));

    /** The compost in a compost bag (Farming/CompostBagContents). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<com.mowmaster.projectcookbook.Farming.CompostBagContents>> COMPOST_BAG = COMPONENTS.registerComponentType("compost_bag",
            builder -> builder.persistent(com.mowmaster.projectcookbook.Farming.CompostBagContents.CODEC).networkSynchronized(com.mowmaster.projectcookbook.Farming.CompostBagContents.STREAM_CODEC));

    /** The kind of wood wood chips (and later staves and casks) came from, e.g. minecraft:oak (Arborist/WoodTypes). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Identifier>> WOOD = COMPONENTS.registerComponentType("wood",
            builder -> builder.persistent(Identifier.CODEC).networkSynchronized(Identifier.STREAM_CODEC));

    /** A bottled drink (Brewing/Drink). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<com.mowmaster.projectcookbook.Brewing.Drink>> DRINK = COMPONENTS.registerComponentType("drink",
            builder -> builder.persistent(com.mowmaster.projectcookbook.Brewing.Drink.CODEC).networkSynchronized(com.mowmaster.projectcookbook.Brewing.Drink.STREAM_CODEC));

    /** A bucket of wort's sugar and hops (Brewing/Wort). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<com.mowmaster.projectcookbook.Brewing.Wort>> WORT = COMPONENTS.registerComponentType("wort",
            builder -> builder.persistent(com.mowmaster.projectcookbook.Brewing.Wort.CODEC).networkSynchronized(com.mowmaster.projectcookbook.Brewing.Wort.STREAM_CODEC));

    /** A label on a bottle of a drink (Brewing/BottleLabel). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<com.mowmaster.projectcookbook.Brewing.BottleLabel>> BOTTLE_LABEL = COMPONENTS.registerComponentType("bottle_label",
            builder -> builder.persistent(com.mowmaster.projectcookbook.Brewing.BottleLabel.CODEC).networkSynchronized(com.mowmaster.projectcookbook.Brewing.BottleLabel.STREAM_CODEC));

    /** A bottle of a drink sealed with wax (its ageing stopped: Drink.waxed); its item model shows a wax-tipped cork. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Unit>> WAXED = COMPONENTS.registerComponentType("waxed",
            builder -> builder.persistent(Unit.CODEC).networkSynchronized(Unit.STREAM_CODEC));

    /** The bait in a tackle box (Aquaculture/Fishing/TackleBoxItem). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<java.util.List<net.minecraft.world.item.ItemStack>>> TACKLE_CONTENTS = COMPONENTS.registerComponentType("tackle_contents",
            builder -> builder.persistent(net.minecraft.world.item.ItemStack.OPTIONAL_CODEC.listOf()).networkSynchronized(net.minecraft.world.item.ItemStack.OPTIONAL_STREAM_CODEC.apply(ByteBufCodecs.list())));

    /** A fish scooped up alive in a landing net (Aquaculture/NettedFish). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<com.mowmaster.projectcookbook.Aquaculture.NettedFish>> NETTED_FISH = COMPONENTS.registerComponentType("netted_fish",
            builder -> builder.persistent(com.mowmaster.projectcookbook.Aquaculture.NettedFish.CODEC).networkSynchronized(com.mowmaster.projectcookbook.Aquaculture.NettedFish.STREAM_CODEC));

    /** A tagged fish's care, kept on the bucket it's in (Aquaculture/AquacultureEvents). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<net.minecraft.nbt.CompoundTag>> FISH_CARE = COMPONENTS.registerComponentType("fish_care",
            builder -> builder.persistent(net.minecraft.nbt.CompoundTag.CODEC).networkSynchronized(ByteBufCodecs.COMPOUND_TAG));

    /** What a bottle of vinegar is (Fermenting/VinegarKind). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<com.mowmaster.projectcookbook.Fermenting.VinegarKind>> VINEGAR_KIND = COMPONENTS.registerComponentType("vinegar_kind",
            builder -> builder.persistent(com.mowmaster.projectcookbook.Fermenting.VinegarKind.CODEC).networkSynchronized(ByteBufCodecs.fromCodec(com.mowmaster.projectcookbook.Fermenting.VinegarKind.CODEC)));

    /** Whose milk a milk bucket, cream or curds are (Dairy/MilkKind; none is cow's). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<com.mowmaster.projectcookbook.Dairy.MilkKind>> MILK_KIND = COMPONENTS.registerComponentType("milk_kind",
            builder -> builder.persistent(com.mowmaster.projectcookbook.Dairy.MilkKind.CODEC).networkSynchronized(ByteBufCodecs.fromCodec(com.mowmaster.projectcookbook.Dairy.MilkKind.CODEC)));

    /** Blue mould spores rubbed into a young cheese wheel, not yet pierced (Dairy/CheeseWheelItem.inoculate). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Unit>> CHEESE_INOCULATED = COMPONENTS.registerComponentType("cheese_inoculated",
            builder -> builder.persistent(Unit.CODEC).networkSynchronized(Unit.STREAM_CODEC));

    /** A blue cheese wheel: inoculated and pierced so the mould veins it (Dairy/CheeseWheelItem.pierce); never goes mouldy. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Unit>> BLUE_VEINED = COMPONENTS.registerComponentType("blue_veined",
            builder -> builder.persistent(Unit.CODEC).networkSynchronized(Unit.STREAM_CODEC));

    /** Which side of a cheese wheel its label is on (Dairy/CheeseWheelItem.LABEL_*); missing means on top. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> CHEESE_LABEL_SIDE = COMPONENTS.registerComponentType("cheese_label_side",
            builder -> builder.persistent(Codec.intRange(0, 4)).networkSynchronized(ByteBufCodecs.VAR_INT));

    /** Wedges cut from a cheese wheel (Dairy/CheeseWheelItem.cutWedge); missing means whole. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> CHEESE_CUT = COMPONENTS.registerComponentType("cheese_cut",
            builder -> builder.persistent(Codec.intRange(0, 16)).networkSynchronized(ByteBufCodecs.VAR_INT));

    /** A cheese wheel's making: its milk, the day it was pressed, salt, quality (Dairy/Cheese). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<com.mowmaster.projectcookbook.Dairy.Cheese>> CHEESE = COMPONENTS.registerComponentType("cheese",
            builder -> builder.persistent(com.mowmaster.projectcookbook.Dairy.Cheese.CODEC).networkSynchronized(com.mowmaster.projectcookbook.Dairy.Cheese.STREAM_CODEC));

    /** The flower a honey bottle's honey is from (Apiarist/FlowerHoney). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Identifier>> HONEY_FLOWER = COMPONENTS.registerComponentType("honey_flower",
            builder -> builder.persistent(Identifier.CODEC).networkSynchronized(Identifier.STREAM_CODEC));

    /** Puffs of smoke left in a bee smoker (Apiarist/SmokerItem). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> SMOKER_FUEL = COMPONENTS.registerComponentType("smoker_fuel",
            builder -> builder.persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT));

    /** How many bees an expanded hive houses, kept on its item (Apiarist/ExpandedHiveBlockEntity). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> HIVE_CAPACITY = COMPONENTS.registerComponentType("hive_capacity",
            builder -> builder.persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT));

    /** How much drink (mB) is in a bottle (without it: full, 250) or a glass (Brewing/DrinkContainers). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> DRINK_AMOUNT = COMPONENTS.registerComponentType("drink_amount",
            builder -> builder.persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT));

    /** A glass with ice in it (just for looks: Brewing/GlassItem). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Unit>> ICED = COMPONENTS.registerComponentType("iced",
            builder -> builder.persistent(Unit.CODEC).networkSynchronized(Unit.STREAM_CODEC));

    public static void register(IEventBus eventBus) {
        COMPONENTS.register(eventBus);
    }
}
