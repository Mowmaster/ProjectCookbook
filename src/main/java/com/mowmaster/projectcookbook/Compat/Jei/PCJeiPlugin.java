package com.mowmaster.projectcookbook.Compat.Jei;

import com.mowmaster.projectcookbook.Butchery.CuringRecipe;
import com.mowmaster.projectcookbook.Cooking.ChoppingRecipe;
import com.mowmaster.projectcookbook.Cooking.CookwareMaterial;
import com.mowmaster.projectcookbook.Cooking.CookwareType;
import com.mowmaster.projectcookbook.Cooking.FryingRecipe;
import com.mowmaster.projectcookbook.Cookbook.CookbookRecipe;
import com.mowmaster.projectcookbook.Milling.MillingRecipe;
import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Registry.PCButchery;
import com.mowmaster.projectcookbook.Registry.PCCooking;
import com.mowmaster.projectcookbook.Registry.PCDataMaps;
import com.mowmaster.projectcookbook.Registry.PCPantry;
import com.mowmaster.projectcookbook.Registry.PCSmoking;
import com.mowmaster.projectcookbook.Smoking.HangCuring;
import com.mowmaster.projectcookbook.Smoking.SmokingRecipe;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.types.IRecipeType;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IExtraIngredientRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import net.neoforged.neoforge.registries.datamaps.DataMapType;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.stream.Collectors;

/**
 * JEI support (optional; only loaded when JEI is installed): every cookbook recipe, by the station it's made at, and the
 * stations' one-item conversions (frying in a pan, baking in an oven, cutting board, quern, curing rack, smoking, hang
 * curing), each with the stations that make it as catalysts. Recipes come from the (synced) data maps.
 */
@JeiPlugin
public class PCJeiPlugin implements IModPlugin {
    private static final String KEY = "jei." + PCReferences.MODID + ".";

    public static final IRecipeType<ConversionRecipe> FRYING = type("frying");
    public static final IRecipeType<ConversionRecipe> BAKING = type("baking");
    public static final IRecipeType<ConversionRecipe> CHOPPING = type("chopping");
    public static final IRecipeType<ConversionRecipe> MILLING = type("milling");
    public static final IRecipeType<ConversionRecipe> CURING = type("curing");
    public static final IRecipeType<ConversionRecipe> SMOKING = type("smoking");
    public static final IRecipeType<ConversionRecipe> HANG_CURING = type("hang_curing");

    private static final Map<CookbookRecipe.Station, IRecipeType<CookbookDisplay>> COOKBOOK = new EnumMap<>(CookbookRecipe.Station.class);

    static {
        for (CookbookRecipe.Station station : CookbookRecipe.Station.values()) {
            COOKBOOK.put(station, IRecipeType.create(PCReferences.MODID, "cookbook_" + station.getSerializedName(), CookbookDisplay.class));
        }
    }

    private static IRecipeType<ConversionRecipe> type(String name) {
        return IRecipeType.create(PCReferences.MODID, name, ConversionRecipe.class);
    }

    @Override
    public Identifier getPluginUid() {
        return Identifier.fromNamespaceAndPath(PCReferences.MODID, "jei_plugin");
    }

    // ---- Stations ----

    /**
     * Every one of our items. JEI lists what the creative tabs show, and ours stay empty until the player finds the mod
     * (Hud/Discovery), so without this JEI would show none of them.
     */
    @Override
    public void registerExtraIngredients(IExtraIngredientRegistration registration) {
        List<ItemStack> ours = new ArrayList<>();
        for (Item item : BuiltInRegistries.ITEM) {
            if (BuiltInRegistries.ITEM.getKey(item).getNamespace().equals(PCReferences.MODID)) ours.add(new ItemStack(item));
        }
        registration.addExtraItemStacks(ours);
    }

    private static List<ItemLike> cookware(CookwareType type) {
        List<ItemLike> items = new ArrayList<>();
        for (CookwareMaterial material : CookwareMaterial.values()) items.add(PCCooking.cookware(type, material).get());
        return items;
    }

    private static List<ItemLike> ovens() {
        return List.of(PCCooking.OVEN_POOR_ITEM.get(), PCCooking.OVEN_WARMER_COMMON_ITEM.get(), PCCooking.OVEN_WARMER_FINE_ITEM.get(),
                PCCooking.OVEN_WARMER_EXQUISITE_ITEM.get());
    }

    /** What a cookbook recipe at this station is made with. */
    private static List<ItemLike> stations(CookbookRecipe.Station station) {
        return switch (station) {
            case SKILLET -> cookware(CookwareType.PAN);
            case POT -> cookware(CookwareType.POT);
            case STOCK_POT -> cookware(CookwareType.STOCK_POT);
            case OVEN -> ovens();
            case CUTTING_BOARD -> List.of(PCCooking.CUTTING_BOARD_ITEM.get());
            case CURING_RACK -> List.of(PCButchery.CURING_RACK_ITEM.get());
            case SMOKER -> List.of(PCSmoking.SMOKER_BOX_ITEM.get());
            case MIXING_BOWL -> List.of(PCCooking.MIXING_BOWL_ITEM.get());
            case HOOK -> List.of(PCSmoking.SMOKING_HOOK_ITEM.get());
        };
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        IGuiHelper gui = registration.getJeiHelpers().getGuiHelper();
        registration.addRecipeCategories(
                new ConversionCategory(gui, FRYING, Component.translatable(KEY + "frying"), PCCooking.cookware(CookwareType.PAN, CookwareMaterial.IRON).get()),
                new ConversionCategory(gui, BAKING, Component.translatable(KEY + "baking"), PCCooking.OVEN_POOR_ITEM.get()),
                new ConversionCategory(gui, CHOPPING, Component.translatable(KEY + "chopping"), PCCooking.CUTTING_BOARD_ITEM.get()),
                new ConversionCategory(gui, MILLING, Component.translatable(KEY + "milling"), PCPantry.QUERN_ITEM.get()),
                new ConversionCategory(gui, CURING, Component.translatable(KEY + "curing"), PCButchery.CURING_RACK_ITEM.get()),
                new ConversionCategory(gui, SMOKING, Component.translatable(KEY + "smoking"), PCSmoking.SMOKER_BOX_ITEM.get()),
                new ConversionCategory(gui, HANG_CURING, Component.translatable(KEY + "hang_curing"), PCSmoking.SMOKING_HOOK_ITEM.get()));
        for (CookbookRecipe.Station station : CookbookRecipe.Station.values()) {
            registration.addRecipeCategories(new CookbookCategory(gui, COOKBOOK.get(station), station, stations(station).getFirst()));
        }
    }

    // ---- Recipes, from the data maps ----

    /** One conversion per entry of a data map keyed by its input. */
    private static <T> List<ConversionRecipe> conversions(DataMapType<Item, T> map, BiFunction<Item, T, ConversionRecipe> make) {
        List<ConversionRecipe> recipes = new ArrayList<>();
        for (Map.Entry<ResourceKey<Item>, T> entry : BuiltInRegistries.ITEM.getDataMap(map).entrySet()) {
            Item input = BuiltInRegistries.ITEM.getValueOrThrow(entry.getKey());
            ConversionRecipe recipe = make.apply(input, entry.getValue());
            if (recipe != null && !recipe.output().isEmpty()) recipes.add(recipe);
        }
        return recipes;
    }

    private static ConversionRecipe of(Item input, ItemStack output, Component... info) {
        return new ConversionRecipe(Ingredient.of(input), output, List.of(info));
    }

    /** "45s", "2m 30s". */
    public static String time(int seconds) {
        if (seconds < 60) return seconds + "s";
        return seconds % 60 == 0 ? seconds / 60 + "m" : seconds / 60 + "m " + seconds % 60 + "s";
    }

    private static String days(float days) {
        return days == Math.floor(days) ? String.valueOf((int) days) : String.format("%.1f", days);
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        registration.addRecipes(FRYING, conversions(PCDataMaps.FRYING, (Item input, FryingRecipe recipe) ->
                of(input, recipe.result().create(), Component.translatable(KEY + "time", time(recipe.seconds())))));
        registration.addRecipes(BAKING, conversions(PCDataMaps.BAKING, (Item input, FryingRecipe recipe) ->
                of(input, recipe.result().create(), Component.translatable(KEY + "time", time(recipe.seconds())))));
        registration.addRecipes(CHOPPING, conversions(PCDataMaps.CHOPPING, (Item input, ChoppingRecipe recipe) ->
                of(input, recipe.result().create(), Component.translatable(KEY + "chops", recipe.chops()))));
        registration.addRecipes(MILLING, conversions(PCDataMaps.MILLING, (Item input, MillingRecipe recipe) -> {
            ItemStack out = recipe.result().create();
            if (!recipe.yields().isEmpty()) out.setCount(Math.max(1, Math.min(64, recipe.yields().getFirst())));
            String yields = recipe.yields().stream().map(String::valueOf).collect(Collectors.joining(" / "));
            return of(input, out, Component.translatable(KEY + "yields", yields));
        }));
        registration.addRecipes(CURING, conversions(PCDataMaps.CURING, (Item input, CuringRecipe recipe) -> recipe.salt()
                ? of(input, recipe.result().create(), Component.translatable(KEY + "time", time(recipe.seconds())), Component.translatable(KEY + "salt"))
                : of(input, recipe.result().create(), Component.translatable(KEY + "time", time(recipe.seconds())))));
        registration.addRecipes(SMOKING, conversions(PCDataMaps.SMOKING, (Item input, SmokingRecipe recipe) -> recipe.result()
                .map(result -> of(input, new ItemStack(result), Component.translatable(KEY + "smoke_days", days(recipe.days()))))
                .orElse(null)));
        registration.addRecipes(HANG_CURING, conversions(PCDataMaps.HANG_CURING, (Item input, HangCuring recipe) ->
                of(input, recipe.result().create(), Component.translatable(KEY + "hang_days", days(recipe.days())))));

        Map<CookbookRecipe.Station, List<CookbookDisplay>> byStation = new EnumMap<>(CookbookRecipe.Station.class);
        for (Map.Entry<ResourceKey<Item>, CookbookRecipe> entry : BuiltInRegistries.ITEM.getDataMap(PCDataMaps.COOKBOOK).entrySet()) {
            Item dish = BuiltInRegistries.ITEM.getValueOrThrow(entry.getKey());
            byStation.computeIfAbsent(entry.getValue().station(), station -> new ArrayList<>()).add(new CookbookDisplay(dish, entry.getValue()));
        }
        for (Map.Entry<CookbookRecipe.Station, List<CookbookDisplay>> entry : byStation.entrySet()) {
            registration.addRecipes(COOKBOOK.get(entry.getKey()), entry.getValue());
        }
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        for (ItemLike pan : cookware(CookwareType.PAN)) registration.addCraftingStation(FRYING, pan);
        for (ItemLike oven : ovens()) registration.addCraftingStation(BAKING, oven);
        registration.addCraftingStation(CHOPPING, PCCooking.CUTTING_BOARD_ITEM.get());
        registration.addCraftingStation(MILLING, PCPantry.QUERN_ITEM.get());
        registration.addCraftingStation(CURING, PCButchery.CURING_RACK_ITEM.get());
        registration.addCraftingStation(SMOKING, PCSmoking.SMOKER_BOX_ITEM.get(), PCSmoking.SMOKING_HOOK_ITEM.get());
        registration.addCraftingStation(HANG_CURING, PCSmoking.SMOKING_HOOK_ITEM.get());
        for (CookbookRecipe.Station station : CookbookRecipe.Station.values()) {
            for (ItemLike item : stations(station)) registration.addCraftingStation(COOKBOOK.get(station), item);
        }
    }
}
