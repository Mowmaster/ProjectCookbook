package com.mowmaster.projectcookbook.Cooking;

import com.mowmaster.projectcookbook.Food.Freshness;
import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.PCServerConfig;
import com.mowmaster.projectcookbook.Quality.QualityHelper;
import com.mowmaster.projectcookbook.Registry.PCBlockEntities;
import com.mowmaster.projectcookbook.Registry.PCCooking;
import com.mowmaster.projectcookbook.Registry.PCDataMaps;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * A stove: burns fuel, and cooks whatever is in the pan or pot on it while lit.
 * Pan: up to 4 items, each with its own timer. Pot: ingredients that match a pot recipe cook into servings of a dish.
 * Food goes cooking, then perfect (+1 quality star), overcooked (-1 star), burnt; left burning, the stove catches fire.
 * Ticks on both sides (the client too, so progress shown to players moves smoothly); the server syncs on changes.
 */
public class StoveBlockEntity extends BlockEntity {
    public static final int MAX_FUEL_TICKS = 20 * 60 * 20; // 20 minutes

    private int fuelTicks;
    private @Nullable CookwareType cookware;
    private @Nullable ItemStackTemplate cookwareItem;
    /** Which way the pan or pot's handle points. */
    private Direction handle = Direction.EAST;

    private final List<CookingSlot> pan = new ArrayList<>();

    private final List<ItemStackTemplate> potIngredients = new ArrayList<>();
    private @Nullable Identifier potLiquid;
    private int potLiquidLevels;
    private @Nullable ItemStackTemplate potResult;
    private int potProgress;
    private int potCookTicks;
    private int potServings;

    private int lastStage = Integer.MIN_VALUE;

    public StoveBlockEntity(BlockPos pos, BlockState state) {
        super(PCBlockEntities.STOVE.get(), pos, state);
    }

    // ---- Reading ----

    public boolean isLit() {
        return fuelTicks > 0;
    }

    public int fuelTicks() {
        return fuelTicks;
    }

    public @Nullable CookwareType cookware() {
        return cookware;
    }

    public @Nullable ItemStackTemplate cookwareItem() {
        return cookwareItem;
    }

    public Direction handle() {
        return handle;
    }


    public List<CookingSlot> pan() {
        return pan;
    }

    public List<ItemStackTemplate> potIngredients() {
        return potIngredients;
    }

    public @Nullable ItemStackTemplate potResult() {
        return potResult;
    }

    public int potServings() {
        return potServings;
    }

    public @Nullable Identifier potLiquid() {
        return potLiquid;
    }

    public int potLiquidLevels() {
        return potLiquidLevels;
    }

    /** Nothing in the pan or pot except maybe liquid (taking the pot off pours that out). */
    public boolean isCookwareEmpty() {
        return pan.isEmpty() && potIngredients.isEmpty() && potServings == 0;
    }

    /** Cooking progress of the pot (progress / cook time), or -1 with no dish matched. */
    public float potRatio() {
        return potResult == null || potCookTicks <= 0 ? -1 : (float) potProgress / potCookTicks;
    }

    /** The progress bar shown over the stove: the pot, or the pan item furthest along (the next one done, or burning). -1 for none. */
    public float displayRatio() {
        if (cookware == CookwareType.PAN) {
            float best = -1;
            for (CookingSlot slot : pan) best = Math.max(best, slot.ratio());
            return best;
        }
        return cookware == CookwareType.POT ? potRatio() : -1;
    }

    public @Nullable Doneness potDoneness() {
        return potResult == null ? null : Doneness.of(potProgress, potCookTicks);
    }

    /** The furthest-along food on the stove, for particles and sounds. */
    public @Nullable Doneness worstDoneness() {
        Doneness worst = null;
        for (CookingSlot slot : pan) worst = later(worst, slot.doneness());
        return later(worst, potDoneness());
    }

    private static @Nullable Doneness later(@Nullable Doneness a, @Nullable Doneness b) {
        if (a == null) return b;
        if (b == null) return a;
        return a.ordinal() >= b.ordinal() ? a : b;
    }

    // ---- Fuel ----

    public static int fuelTicksFor(ItemStack stack) {
        if (stack.isEmpty()) return 0;
        StoveFuel fuel = stack.typeHolder().getData(PCDataMaps.STOVE_FUELS);
        return fuel != null ? fuel.seconds() * 20 : 0;
    }

    public boolean addFuel(ItemStack stack) {
        int ticks = fuelTicksFor(stack);
        if (ticks <= 0 || fuelTicks >= MAX_FUEL_TICKS) return false;
        fuelTicks = Math.min(fuelTicks + ticks, MAX_FUEL_TICKS);
        updateLit();
        changed();
        return true;
    }

    // ---- Cookware ----

    public void setCookware(CookwareType type, ItemStack item, Direction handle) {
        cookware = type;
        cookwareItem = ItemStackTemplate.fromNonEmptyStack(item, 1);
        this.handle = handle.getAxis().isHorizontal() ? handle : Direction.EAST;
        changed();
    }

    public ItemStack removeCookware() {
        ItemStack item = cookwareItem != null ? cookwareItem.create() : ItemStack.EMPTY;
        cookware = null;
        cookwareItem = null;
        clearContents();
        changed();
        return item;
    }

    private void clearContents() {
        pan.clear();
        potIngredients.clear();
        potLiquid = null;
        potLiquidLevels = 0;
        potResult = null;
        potProgress = 0;
        potCookTicks = 0;
        potServings = 0;
    }

    // ---- Pan ----

    public static @Nullable FryingRecipe fryingRecipe(ItemStack stack) {
        return stack.isEmpty() ? null : stack.typeHolder().getData(PCDataMaps.FRYING);
    }

    public boolean canFry(ItemStack stack) {
        return cookware == CookwareType.PAN && pan.size() < CookwareType.PAN_SLOTS && fryingRecipe(stack) != null;
    }

    public void addToPan(ItemStack stack) {
        FryingRecipe recipe = fryingRecipe(stack);
        if (recipe == null) return;
        pan.add(new CookingSlot(ItemStackTemplate.fromNonEmptyStack(stack, 1), 0, recipe.ticks(), recipe.result()));
        changed();
    }

    /** Takes the furthest-along item out of the pan: raw if not done yet, cooked (with doneness) or burnt. */
    public ItemStack takeFromPan() {
        if (pan.isEmpty()) return ItemStack.EMPTY;
        int best = 0;
        for (int i = 1; i < pan.size(); i++) {
            if (pan.get(i).ratio() > pan.get(best).ratio()) best = i;
        }
        CookingSlot slot = pan.remove(best);
        changed();
        ItemStack input = slot.input().create();
        return switch (slot.doneness()) {
            case COOKING -> input;
            case BURNT -> new ItemStack(PCCooking.BURNT_FOOD.get());
            default -> cooked(slot.result().create(), QualityHelper.getLevel(input), slot.doneness());
        };
    }

    /** A cooked result: the ingredients' quality, changed by doneness, and warm from the moment it leaves the stove. */
    private ItemStack cooked(ItemStack result, int ingredientLevel, Doneness doneness) {
        QualityHelper.withLevel(result, Math.max(0, ingredientLevel + doneness.qualityChange()));
        if (level != null) {
            Freshness.markCooked(result);
            Freshness.update(result, level);
        }
        return result;
    }

    // ---- Pot ----

    /** The dish these ingredients make in this liquid, if any: key is the dish item. */
    public static Map.@Nullable Entry<ResourceKey<Item>, PotRecipe> findPotRecipe(List<ItemStack> items, @Nullable Identifier liquid, int levels) {
        for (Map.Entry<ResourceKey<Item>, PotRecipe> entry : BuiltInRegistries.ITEM.getDataMap(PCDataMaps.POT_RECIPES).entrySet()) {
            if (entry.getValue().matches(items) && entry.getValue().hasLiquid(liquid, levels)) return entry;
        }
        return null;
    }

    // ---- Pot liquid ----

    /** What pouring this item into the pot gives: water bottles in code, everything else from projectcookbook:pot_liquids. */
    public static @Nullable PotLiquidSource liquidSource(ItemStack stack) {
        if (stack.isEmpty()) return null;
        PotionContents potion = stack.get(DataComponents.POTION_CONTENTS);
        if (stack.is(Items.POTION) && potion != null && potion.is(Potions.WATER)) {
            return new PotLiquidSource(PotRecipe.WATER, 1, Optional.of(new ItemStackTemplate(Items.GLASS_BOTTLE)));
        }
        return stack.typeHolder().getData(PCDataMaps.POT_LIQUIDS);
    }

    private boolean potAcceptsLiquid() {
        return cookware == CookwareType.POT && potServings == 0 && (potResult == null || potProgress < potCookTicks);
    }

    public boolean canPourIn(ItemStack stack) {
        PotLiquidSource source = liquidSource(stack);
        return source != null && potAcceptsLiquid() && (potLiquid == null || potLiquid.equals(source.liquid()))
                && potLiquidLevels + source.levels() <= PotRecipe.MAX_LIQUID;
    }

    /** Pours the item's liquid in; returns what's left in hand (empty bucket, glass bottle). */
    public ItemStack pourIn(ItemStack stack) {
        PotLiquidSource source = liquidSource(stack);
        if (source == null) return ItemStack.EMPTY;
        potLiquid = source.liquid();
        potLiquidLevels += source.levels();
        rematchPot();
        changed();
        return source.remainder().map(ItemStackTemplate::create).orElse(ItemStack.EMPTY);
    }

    /** Scoops water back out before cooking starts: an empty bucket takes 3 levels, a glass bottle 1. Returns the filled item or empty. */
    public ItemStack scoopOut(ItemStack container) {
        if (!potAcceptsLiquid() || !PotRecipe.WATER.equals(potLiquid) || (potResult != null && potProgress > 0)) return ItemStack.EMPTY;
        ItemStack filled;
        int levels;
        if (container.is(Items.BUCKET)) {
            filled = new ItemStack(Items.WATER_BUCKET);
            levels = PotRecipe.MAX_LIQUID;
        } else if (container.is(Items.GLASS_BOTTLE)) {
            filled = PotionContents.createItemStack(Items.POTION, Potions.WATER);
            levels = 1;
        } else {
            return ItemStack.EMPTY;
        }
        if (potLiquidLevels < levels) return ItemStack.EMPTY;
        potLiquidLevels -= levels;
        if (potLiquidLevels == 0) potLiquid = null;
        rematchPot();
        changed();
        return filled;
    }

    /** Ingredients can go in until the dish is done cooking. */
    public boolean canAddToPot(ItemStack stack) {
        return cookware == CookwareType.POT && !stack.isEmpty() && potIngredients.size() < PotRecipe.MAX_INGREDIENTS
                && potServings == 0 && (potResult == null || potProgress < potCookTicks)
                && (stack.has(DataComponents.FOOD) || isPotIngredient(stack));
    }

    private static boolean isPotIngredient(ItemStack stack) {
        for (PotRecipe recipe : BuiltInRegistries.ITEM.getDataMap(PCDataMaps.POT_RECIPES).values()) {
            for (var ingredient : recipe.ingredients()) {
                if (ingredient.test(stack)) return true;
            }
        }
        return false;
    }

    public void addToPot(ItemStack stack) {
        potIngredients.add(ItemStackTemplate.fromNonEmptyStack(stack, 1));
        rematchPot();
        changed();
    }

    /** Takes the last ingredient back out, while the dish isn't done. */
    public ItemStack takeLastIngredient() {
        if (potIngredients.isEmpty() || potServings > 0 || (potResult != null && potProgress >= potCookTicks)) return ItemStack.EMPTY;
        ItemStack stack = potIngredients.removeLast().create();
        rematchPot();
        changed();
        return stack;
    }

    private void rematchPot() {
        List<ItemStack> items = potIngredients.stream().map(ItemStackTemplate::create).toList();
        Map.Entry<ResourceKey<Item>, PotRecipe> match = findPotRecipe(items, potLiquid, potLiquidLevels);
        if (match == null) {
            potResult = null;
            potCookTicks = 0;
            potProgress = 0;
            return;
        }
        ItemStackTemplate result = new ItemStackTemplate(BuiltInRegistries.ITEM.getValueOrThrow(match.getKey()));
        if (potResult == null || !potResult.equals(result)) potProgress = 0;
        potResult = result;
        potCookTicks = match.getValue().ticks();
        potServings = 0;
        // Servings are fixed when the dish finishes cooking
    }

    /** The finished dish's servings, once it's done. */
    private int recipeServings() {
        if (potResult == null) return 0;
        PotRecipe recipe = potResult.typeHolder().getData(PCDataMaps.POT_RECIPES);
        return recipe != null ? recipe.servings() : 1;
    }

    public boolean isPotReady() {
        Doneness doneness = potDoneness();
        return doneness != null && doneness != Doneness.COOKING && potServings > 0;
    }

    /** The container a serving goes into (stew: bowl), or empty if it's taken by hand. */
    public ItemStack potContainer() {
        if (potResult == null) return ItemStack.EMPTY;
        var remainder = potResult.create().get(DataComponents.USE_REMAINDER);
        return remainder != null ? remainder.convertInto().create() : ItemStack.EMPTY;
    }

    /** Serves one portion of the finished dish (or the burnt mess, all at once). */
    public ItemStack servePot() {
        if (!isPotReady() || potResult == null) return ItemStack.EMPTY;
        Doneness doneness = potDoneness();
        ItemStack served;
        if (doneness == Doneness.BURNT) {
            served = new ItemStack(PCCooking.BURNT_FOOD.get());
            potServings = 0;
        } else {
            int sum = 0;
            for (ItemStackTemplate ingredient : potIngredients) sum += QualityHelper.getLevel(ingredient.create());
            int average = potIngredients.isEmpty() ? 0 : Math.round((float) sum / potIngredients.size());
            served = cooked(potResult.create(), average, doneness);
            potServings--;
        }
        if (potServings <= 0) clearContents();
        changed();
        return served;
    }

    // ---- Ticking ----

    public static void tick(Level level, BlockPos pos, BlockState state, StoveBlockEntity stove) {
        if (stove.fuelTicks > 0) {
            stove.fuelTicks--;
            for (int i = 0; i < stove.pan.size(); i++) {
                stove.pan.set(i, stove.pan.get(i).withProgress(stove.pan.get(i).progress() + 1));
            }
            if (stove.potResult != null) {
                stove.potProgress++;
                // Done: the servings are ready
                if (stove.potProgress == stove.potCookTicks && stove.potServings == 0) stove.potServings = stove.recipeServings();
            }
        }
        if (level.isClientSide()) return;

        if (state.getValue(BlockStateProperties.LIT) != stove.isLit()) stove.updateLit();

        if (stove.isLit() && PCServerConfig.KITCHEN_FIRES.getAsBoolean() && stove.isOnFire()) {
            stove.catchFire();
        }

        int stage = stove.stage();
        if (stage != stove.lastStage || level.getGameTime() % 40 == 0) {
            stove.lastStage = stage;
            stove.changed();
        } else {
            stove.setChanged();
        }
    }

    private boolean isOnFire() {
        for (CookingSlot slot : pan) {
            if (Doneness.onFire(slot.progress(), slot.cookTicks())) return true;
        }
        return potResult != null && Doneness.onFire(potProgress, potCookTicks);
    }

    /** Burnt food left too long: flames above the stove, and the food is gone. */
    private void catchFire() {
        if (level == null) return;
        BlockPos above = worldPosition.above();
        if (level.getBlockState(above).canBeReplaced()) {
            level.setBlockAndUpdate(above, BaseFireBlock.getState(level, above));
        }
        level.playSound(null, worldPosition, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 1.0F, 0.8F);
        clearContents();
        changed();
    }

    /** Changes when anything a player would notice changes, so clients are told. */
    private int stage() {
        int stage = (isLit() ? 1 : 0) + (cookware == null ? 0 : cookware.ordinal() + 1) * 2;
        for (CookingSlot slot : pan) stage = stage * 31 + slot.doneness().ordinal() + 1;
        Doneness pot = potDoneness();
        stage = stage * 31 + potIngredients.size();
        stage = stage * 31 + (pot == null ? 0 : pot.ordinal() + 1);
        return stage * 31 + potServings;
    }

    private void updateLit() {
        if (level != null && !level.isClientSide() && getBlockState().getValue(BlockStateProperties.LIT) != isLit()) {
            level.setBlock(worldPosition, getBlockState().setValue(BlockStateProperties.LIT, isLit()), Block.UPDATE_ALL);
        }
    }

    private void changed() {
        setChanged();
        if (level != null && !level.isClientSide()) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    /** Breaking the stove drops the pan or pot and any raw ingredients (cooked food and servings are lost). */
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (level == null) return;
        for (CookingSlot slot : pan) {
            if (slot.doneness() == Doneness.COOKING) Block.popResource(level, pos, slot.input().create());
        }
        if (potResult == null || potProgress < potCookTicks) {
            for (ItemStackTemplate ingredient : potIngredients) Block.popResource(level, pos, ingredient.create());
        }
        if (cookwareItem != null) Block.popResource(level, pos, cookwareItem.create());
    }

    // ---- Status shown to players looking at the stove ----

    public Component status() {
        MutableComponent line = Component.empty();
        if (isLit()) {
            long seconds = fuelTicks / 20;
            line.append(Component.literal(String.format("🔥 %d:%02d  ", seconds / 60, seconds % 60)).withStyle(ChatFormatting.GOLD));
        } else {
            line.append(Component.translatable("stove." + PCReferences.MODID + ".no_fuel").withStyle(ChatFormatting.GRAY)).append("  ");
        }
        if (cookware == CookwareType.PAN) {
            if (pan.isEmpty()) line.append(Component.translatable("stove." + PCReferences.MODID + ".pan_empty").withStyle(ChatFormatting.GRAY));
            for (int i = 0; i < pan.size(); i++) {
                CookingSlot slot = pan.get(i);
                if (i > 0) line.append(Component.literal("  "));
                line.append(progressBar(slot.ratio(), slot.doneness()));
            }
        } else if (cookware == CookwareType.POT) {
            line.append(liquidStatus()).append("  ");
            if (potResult == null) {
                line.append(Component.translatable("stove." + PCReferences.MODID + ".pot_ingredients", potIngredients.size(), PotRecipe.MAX_INGREDIENTS).withStyle(ChatFormatting.GRAY));
            } else {
                line.append(potResult.create().getHoverName()).append(" ");
                line.append(progressBar((float) potProgress / potCookTicks, potDoneness()));
                if (potServings > 0) line.append(Component.translatable("stove." + PCReferences.MODID + ".servings", potServings).withStyle(ChatFormatting.WHITE));
            }
        } else {
            line.append(Component.translatable("stove." + PCReferences.MODID + ".no_cookware").withStyle(ChatFormatting.GRAY));
        }
        return line;
    }

    /** "Water ▮▮▯" or "No liquid". */
    private Component liquidStatus() {
        if (potLiquid == null || potLiquidLevels <= 0) {
            return Component.translatable("stove." + PCReferences.MODID + ".no_liquid").withStyle(ChatFormatting.GRAY);
        }
        return Component.empty()
                .append(Component.translatable(potLiquid.toLanguageKey("liquid")).withStyle(ChatFormatting.AQUA))
                .append(Component.literal(" " + "▮".repeat(potLiquidLevels)).withStyle(ChatFormatting.AQUA))
                .append(Component.literal("▯".repeat(PotRecipe.MAX_LIQUID - potLiquidLevels)).withStyle(ChatFormatting.DARK_GRAY));
    }

    private static Component progressBar(float ratio, @Nullable Doneness doneness) {
        MutableComponent bar = Component.empty().append(Doneness.progressNodes(ratio));
        if (doneness != null && doneness != Doneness.COOKING) bar.append(" ").append(doneness.displayName());
        return bar;
    }

    // ---- Saving and syncing ----

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        fuelTicks = input.getIntOr("fuel", 0);
        cookware = input.read("cookware", CookwareType.CODEC).orElse(null);
        cookwareItem = input.read("cookware_item", ItemStackTemplate.CODEC).orElse(null);
        handle = input.read("handle", Direction.CODEC).orElse(Direction.EAST);
        pan.clear();
        pan.addAll(input.read("pan", CookingSlot.CODEC.listOf()).orElse(List.of()));
        potIngredients.clear();
        potIngredients.addAll(input.read("pot", ItemStackTemplate.CODEC.listOf()).orElse(List.of()));
        potLiquid = input.read("pot_liquid", Identifier.CODEC).orElse(null);
        potLiquidLevels = input.getIntOr("pot_liquid_levels", 0);
        potResult = input.read("pot_result", ItemStackTemplate.CODEC).orElse(null);
        potProgress = input.getIntOr("pot_progress", 0);
        potCookTicks = input.getIntOr("pot_cook_ticks", 0);
        potServings = input.getIntOr("pot_servings", 0);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("fuel", fuelTicks);
        output.storeNullable("cookware", CookwareType.CODEC, cookware);
        output.storeNullable("cookware_item", ItemStackTemplate.CODEC, cookwareItem);
        output.store("handle", Direction.CODEC, handle);
        output.store("pan", CookingSlot.CODEC.listOf(), List.copyOf(pan));
        output.store("pot", ItemStackTemplate.CODEC.listOf(), List.copyOf(potIngredients));
        output.storeNullable("pot_liquid", Identifier.CODEC, potLiquid);
        output.putInt("pot_liquid_levels", potLiquidLevels);
        output.storeNullable("pot_result", ItemStackTemplate.CODEC, potResult);
        output.putInt("pot_progress", potProgress);
        output.putInt("pot_cook_ticks", potCookTicks);
        output.putInt("pot_servings", potServings);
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
