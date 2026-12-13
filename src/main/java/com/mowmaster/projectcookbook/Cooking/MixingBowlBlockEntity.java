package com.mowmaster.projectcookbook.Cooking;

import com.mowmaster.projectcookbook.Cookbook.CookbookRecipe;
import com.mowmaster.projectcookbook.Cookbook.IngredientUnits;
import com.mowmaster.projectcookbook.Quality.QualityHelper;
import com.mowmaster.projectcookbook.Registry.PCBlockEntities;
import com.mowmaster.projectcookbook.Registry.PCDataMaps;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * What's in a mixing bowl (MixingBowlBlock): ingredients (SLOTS kinds, each up to a slot's units: IngredientUnits), a
 * liquid (up to a bucket), the cookbook recipe it follows (if any), and how many times it's been stirred.
 * What it makes, as a pot does (Cooktop): following a recipe, only that one (extras are fine, as long as its key
 * ingredients and liquid are in); otherwise the known mixing bowl recipe everything in it belongs to. More of it all than
 * the recipe asks makes more: by the liquid, or whole copies of the key ingredients.
 */
public class MixingBowlBlockEntity extends BlockEntity {
    public static final int SLOTS = 8;
    public static final int LIQUID_UNITS = PotLiquidSource.BUCKET;

    private final List<ItemStackTemplate> ingredients = new ArrayList<>();
    private @Nullable Identifier liquid;
    /** Whose milk its liquid is, if it's milk (Food/DishMilk). */
    private com.mowmaster.projectcookbook.Dairy.@Nullable MilkKind liquidMilk;
    private int liquidUnits;
    private int stirs;
    private @Nullable Identifier guide;

    public MixingBowlBlockEntity(BlockPos pos, BlockState state) {
        super(PCBlockEntities.MIXING_BOWL.get(), pos, state);
    }

    public List<ItemStackTemplate> ingredients() {
        return ingredients;
    }

    public @Nullable Identifier liquid() {
        return liquid;
    }

    public int liquidUnits() {
        return liquidUnits;
    }

    public int stirs() {
        return stirs;
    }

    public @Nullable Identifier guide() {
        return guide;
    }

    public void setGuide(@Nullable Identifier guide) {
        this.guide = guide;
        stirs = 0;
        changed();
    }

    public boolean isEmpty() {
        return ingredients.isEmpty() && liquidUnits == 0;
    }

    // ---- putting in and taking out ----

    private List<ItemStack> items() {
        return ingredients.stream().map(ItemStackTemplate::create).toList();
    }

    /** Room for one more of this: its kind's slot has room, or there's a free slot. */
    public boolean fits(ItemStack stack) {
        int units = IngredientUnits.of(stack);
        Map<Item, Integer> slots = new LinkedHashMap<>();
        for (ItemStack item : items()) slots.merge(item.getItem(), IngredientUnits.of(item), Integer::sum);
        Integer used = slots.get(stack.getItem());
        if (used != null) return used + units <= IngredientUnits.SLOT;
        return slots.size() < SLOTS && units <= IngredientUnits.SLOT;
    }

    /** Whether it could go in at all: following a recipe, anything; otherwise an ingredient of a mixing bowl recipe. */
    public boolean accepts(ItemStack stack) {
        // Measuring tools and jars pour what's in them instead (Pantry/StationPantry)
        if (stack.isEmpty() || com.mowmaster.projectcookbook.Pantry.StationPantry.isKitchenware(stack)) return false;
        if (guide != null) return true;
        for (CookbookRecipe recipe : BuiltInRegistries.ITEM.getDataMap(PCDataMaps.COOKBOOK).values()) {
            if (recipe.station() == CookbookRecipe.Station.MIXING_BOWL && recipe.uses(stack)) return true;
        }
        return false;
    }

    public void add(ItemStack stack) {
        ingredients.add(ItemStackTemplate.fromNonEmptyStack(stack, 1));
        stirs = 0;
        changed();
    }

    /** Some ingredients were scooped back out (a measuring tool or jar: Pantry/StationPantry). */
    public void scooped() {
        stirs = 0;
        changed();
    }

    public ItemStack takeLast() {
        if (ingredients.isEmpty()) return ItemStack.EMPTY;
        ItemStack stack = ingredients.removeLast().create();
        stirs = 0;
        changed();
        return stack;
    }

    /** One liquid at a time, and one milk: cow's and goat's don't mix. */
    public boolean canPour(PotLiquidSource source, ItemStack poured) {
        return (liquid == null || (liquid.equals(source.liquid()) && java.util.Objects.equals(liquidMilk, com.mowmaster.projectcookbook.Food.DishMilk.ofLiquid(poured))))
                && liquidUnits + source.units() <= LIQUID_UNITS;
    }

    public void pour(PotLiquidSource source, ItemStack poured) {
        if (liquid == null) liquidMilk = com.mowmaster.projectcookbook.Food.DishMilk.ofLiquid(poured);
        liquid = source.liquid();
        liquidUnits += source.units();
        stirs = 0;
        changed();
    }

    /**
     * Scoops liquid back out: an empty container takes what a full one of this liquid pours in (an empty bucket a bucket
     * of water, milk or broth; a glass bottle a bottle of water or blood), if there's that much. Empty if it can't.
     */
    public ItemStack scoopOut(ItemStack container) {
        if (liquidUnits <= 0) return ItemStack.EMPTY;
        PotLiquidSource.Scooped scooped = PotLiquidSource.scoop(liquid, container);
        if (scooped == null || liquidUnits < scooped.units()) return ItemStack.EMPTY;
        liquidUnits -= scooped.units();
        ItemStack filled = com.mowmaster.projectcookbook.Food.DishMilk.withMilk(scooped.filled(), liquidMilk);
        if (liquidUnits == 0) {
            liquid = null;
            liquidMilk = null;
        }
        stirs = 0;
        changed();
        return filled;
    }

    // ---- what it makes ----

    /** The recipe it makes now (its dish's id and the recipe), or null. */
    public Map.@Nullable Entry<Identifier, CookbookRecipe> recipe() {
        List<ItemStack> items = items();
        if (items.isEmpty()) return null;
        if (guide != null) {
            CookbookRecipe guided = CookbookRecipe.of(guide);
            return guided != null && matches(guided, items, false) ? Map.entry(guide, guided) : null;
        }
        Map.Entry<Identifier, CookbookRecipe> best = null;
        int bestKeys = -1;
        int bestAmount = -1;
        for (var entry : BuiltInRegistries.ITEM.getDataMap(PCDataMaps.COOKBOOK).entrySet()) {
            CookbookRecipe recipe = entry.getValue();
            if (recipe.station() != CookbookRecipe.Station.MIXING_BOWL || !recipe.known() || !matches(recipe, items, true)) continue;
            int keys = 0;
            int amount = 0;
            for (var step : recipe.steps()) {
                if (!step.key()) continue;
                keys++;
                amount += step.count();
            }
            if (keys > bestKeys || (keys == bestKeys && amount > bestAmount)) {
                bestKeys = keys;
                bestAmount = amount;
                best = Map.entry(entry.getKey().identifier(), recipe);
            }
        }
        return best;
    }

    private boolean matches(CookbookRecipe recipe, List<ItemStack> items, boolean strict) {
        if (strict) for (ItemStack item : items) if (!recipe.uses(item)) return false;
        for (var step : recipe.steps()) if (step.key() && count(step, items) < step.count()) return false;
        if (recipe.liquid().isPresent()) return recipe.liquid().get().id().equals(liquid) && liquidUnits >= recipe.liquid().get().units();
        return liquidUnits == 0;
    }

    private static int count(CookbookRecipe.Step step, List<ItemStack> items) {
        int count = 0;
        for (ItemStack item : items) if (step.ingredient().test(item)) count++;
        return count;
    }

    /** How many times the recipe it holds: by its liquid, or whole copies of its key ingredients. */
    private float scale(CookbookRecipe recipe, List<ItemStack> items) {
        if (recipe.liquid().isPresent()) return Math.max(1.0F, (float) liquidUnits / recipe.liquid().get().units());
        int copies = Integer.MAX_VALUE;
        for (var step : recipe.steps()) if (step.key()) copies = Math.min(copies, count(step, items) / step.count());
        return copies == Integer.MAX_VALUE ? 1.0F : Math.max(1, copies);
    }

    /**
     * One stir; once it's had the recipe's work, it's mixed: returns what it made (and empties the bowl), else empty.
     * The result is as good as its ingredients on average.
     */
    public ItemStack stir(Map.Entry<Identifier, CookbookRecipe> made) {
        stirs++;
        if (stirs < made.getValue().work()) {
            changed();
            return ItemStack.EMPTY;
        }
        List<ItemStack> items = items();
        int count = Math.max(1, Math.min(64, Math.round(made.getValue().servings() * scale(made.getValue(), items))));
        ItemStack result = new ItemStack(BuiltInRegistries.ITEM.getValue(made.getKey()), count);
        QualityHelper.withLevel(result, QualityHelper.computeCraftedLevel(items));
        com.mowmaster.projectcookbook.Food.Prepared.mark(result);
        // Whose milk it was made with, and its liquid, for its food effects
        com.mowmaster.projectcookbook.Food.DishMilk.mark(result, com.mowmaster.projectcookbook.Food.DishMilk.of(liquidMilk, items), liquid);
        ingredients.clear();
        liquid = null;
        liquidMilk = null;
        liquidUnits = 0;
        stirs = 0;
        changed();
        return result;
    }

    /** For the station overlay: what it's making (or that it isn't yet), its stirs, and its liquid. */
    public net.minecraft.network.chat.Component status() {
        String key = "mixing_bowl." + com.mowmaster.projectcookbook.PCReferences.MODID + ".";
        net.minecraft.network.chat.MutableComponent line = net.minecraft.network.chat.Component.empty();
        Map.Entry<Identifier, CookbookRecipe> made = recipe();
        if (made != null) {
            line.append(new ItemStack(BuiltInRegistries.ITEM.getValue(made.getKey())).getHoverName().copy().withStyle(net.minecraft.ChatFormatting.GOLD))
                    .append(" ").append(net.minecraft.network.chat.Component.translatable(key + "stirs", stirs, made.getValue().work()).withStyle(net.minecraft.ChatFormatting.GRAY));
        } else {
            line.append(net.minecraft.network.chat.Component.translatable(key + "ingredients", ingredients.size()).withStyle(net.minecraft.ChatFormatting.GRAY));
        }
        if (liquid != null && liquidUnits > 0) {
            line.append("  ").append(net.minecraft.network.chat.Component.translatable(liquid.toLanguageKey("liquid")).withStyle(net.minecraft.ChatFormatting.AQUA))
                    .append(net.minecraft.network.chat.Component.literal(" " + liquidUnits + "/" + LIQUID_UNITS).withStyle(net.minecraft.ChatFormatting.AQUA));
        }
        return line;
    }

    // ---- saving ----

    /** Broken: what's in it drops (the liquid spills). */
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (level != null && !level.isClientSide()) for (ItemStackTemplate ingredient : ingredients) Block.popResource(level, pos, ingredient.create());
        ingredients.clear();
    }

    private void changed() {
        setChanged();
        if (level != null && !level.isClientSide()) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        ingredients.clear();
        ingredients.addAll(input.read("ingredients", ItemStackTemplate.CODEC.listOf()).orElse(List.of()));
        liquid = input.read("liquid", Identifier.CODEC).orElse(null);
        liquidMilk = input.read("liquid_milk", com.mowmaster.projectcookbook.Dairy.MilkKind.CODEC).orElse(null);
        liquidUnits = input.getIntOr("liquid_units", 0);
        stirs = input.getIntOr("stirs", 0);
        guide = input.read("guide", Identifier.CODEC).orElse(null);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.store("ingredients", ItemStackTemplate.CODEC.listOf(), List.copyOf(ingredients));
        output.storeNullable("liquid", Identifier.CODEC, liquid);
        output.storeNullable("liquid_milk", com.mowmaster.projectcookbook.Dairy.MilkKind.CODEC, liquidMilk);
        output.putInt("liquid_units", liquidUnits);
        output.putInt("stirs", stirs);
        output.storeNullable("guide", Identifier.CODEC, guide);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }
}
