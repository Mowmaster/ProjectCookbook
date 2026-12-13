package com.mowmaster.projectcookbook.Cooking;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.mowmaster.projectcookbook.Brewing.BrewAddition;
import com.mowmaster.projectcookbook.Brewing.Wort;
import com.mowmaster.projectcookbook.Brewing.WortBucketItem;
import com.mowmaster.projectcookbook.Registry.PCBrewing;
import com.mowmaster.projectcookbook.Food.Freshness;
import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Quality.QualityHelper;
import com.mowmaster.projectcookbook.Registry.PCCooking;
import com.mowmaster.projectcookbook.Registry.PCDataComponents;
import com.mowmaster.projectcookbook.Registry.PCDataMaps;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * A burner and the pan or pot on it: stoves have one, and so do the oven/warmers beside them. Holds the cookware item
 * and what's cooking in it, and the cookware's own heat.
 *
 * Cookware heat: 0 is cold, 1 is cooking heat. On a lit burner it heats up (CookwareMaterial: how fast); with nothing
 * in it, it keeps heating, up to 5 times cooking heat, and food added then cooks fast at first while the extra heat
 * fades. Off the heat it cools over the material's retention time. Food cooks at the burner's speed times the
 * cookware's heat: barely (1/10) just above half warm, not at all below. Off the burner (picked up, or the stove out)
 * it still cooks a little from the heat left in the cookware.
 *
 * Frying pans take seasoning from cooking oil, a star used up per batch (from the first food into an empty pan until
 * it's empty again); with none left food may stick, and some pans leave food greasy (CookwareMaterial).
 *
 * The whole thing is saved as one value (CODEC), so it can go into the cookware item when it's picked up hot
 * (projectcookbook:cooktop) and come back out when it's set down again.
 */
public class Cooktop {
    public static final float MAX_OVERHEAT = 5.0F;
    /** Below this much heat food stops cooking. */
    public static final float COOKING_HEAT = 0.5F;
    /** Below this much heat cooked food starts losing its warm time. */
    public static final float WARM_HEAT = 0.3F;
    /** Cooking speed off the burner, from the heat left in the cookware (times its heat factor). */
    private static final float RESIDUAL_SPEED = 0.25F;
    /** Carried cookware cools this many times slower (it's out of the draught of the kitchen... and it's a game). */
    private static final int CARRIED_RETENTION = 2;

    /** Everything but the recipe followed (a record codec takes at most 16 fields; CODEC adds it alongside, flat). */
    private static final com.mojang.serialization.MapCodec<Cooktop> CORE = RecordCodecBuilder.mapCodec(instance -> instance.group(
            ItemStackTemplate.CODEC.optionalFieldOf("cookware").forGetter(c -> Optional.ofNullable(c.cookwareItem)),
            Direction.CODEC.optionalFieldOf("handle", Direction.EAST).forGetter(c -> c.handle),
            CookingSlot.CODEC.listOf().optionalFieldOf("pan", List.of()).forGetter(c -> List.copyOf(c.pan)),
            ItemStackTemplate.CODEC.listOf().optionalFieldOf("pot", List.of()).forGetter(c -> List.copyOf(c.potIngredients)),
            Identifier.CODEC.optionalFieldOf("pot_liquid").forGetter(c -> Optional.ofNullable(c.potLiquid)),
            Codec.INT.optionalFieldOf("pot_liquid_units", 0).forGetter(c -> c.potLiquidUnits),
            ItemStackTemplate.CODEC.optionalFieldOf("pot_result").forGetter(c -> Optional.ofNullable(c.potResult)),
            Codec.FLOAT.optionalFieldOf("pot_progress", 0.0F).forGetter(c -> c.potProgress),
            Codec.INT.optionalFieldOf("pot_cook_ticks", 0).forGetter(c -> c.potCookTicks),
            Codec.INT.optionalFieldOf("pot_servings", 0).forGetter(c -> c.potServings),
            Codec.INT.optionalFieldOf("pot_batch", 1).forGetter(c -> c.potBatch),
            Codec.FLOAT.optionalFieldOf("heat", 0.0F).forGetter(c -> c.heat),
            Codec.INT.optionalFieldOf("heated_ticks", 0).forGetter(c -> c.heatedTicks),
            Codec.LONG.optionalFieldOf("picked_up_at", -1L).forGetter(c -> c.pickedUpAt),
            Codec.BOOL.optionalFieldOf("batch_seasoned", false).forGetter(c -> c.batchSeasoned),
            BrewAddition.CODEC.listOf().optionalFieldOf("brew_additions", List.of()).forGetter(c -> List.copyOf(c.brewAdditions))
    ).apply(instance, Cooktop::new));

    public static final Codec<Cooktop> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            CORE.forGetter(c -> c),
            Identifier.CODEC.optionalFieldOf("guide").forGetter(c -> Optional.ofNullable(c.guide)),
            com.mowmaster.projectcookbook.Dairy.MilkKind.CODEC.optionalFieldOf("pot_liquid_milk").forGetter(c -> Optional.ofNullable(c.potLiquidMilk))
    ).apply(instance, (cooktop, guide, milk) -> {
        cooktop.guide = guide.orElse(null);
        cooktop.potLiquidMilk = milk.orElse(null);
        return cooktop;
    }));

    /** Chance stuck food doesn't come out on a try (it comes loose for the next one). */
    private static final float STUCK_HOLD = 0.5F;
    /** How much faster stuck food overcooks and burns. */
    private static final float STUCK_BURN = 1.5F;

    private @Nullable ItemStackTemplate cookwareItem;
    /** Which way the pan or pot's handle points. */
    private Direction handle;
    private final List<CookingSlot> pan = new ArrayList<>();
    private final List<ItemStackTemplate> potIngredients = new ArrayList<>();
    private @Nullable Identifier potLiquid;
    /** Whose milk the pot's liquid is, if it's milk (Food/DishMilk). */
    private com.mowmaster.projectcookbook.Dairy.@Nullable MilkKind potLiquidMilk;
    private int potLiquidUnits;
    private @Nullable ItemStackTemplate potResult;
    private float potProgress;
    private int potCookTicks;
    private int potServings;
    /** Copies of the recipe in the pot (stock pots: up to 4). */
    private int potBatch;
    private float heat;
    /** How long the cookware has been on the heat (iron holds heat longer after a long time). */
    private int heatedTicks;
    /** Game time it was picked up (in the item), or -1. */
    private long pickedUpAt;
    /** Whether the batch cooking now went into a seasoned pan. */
    private boolean batchSeasoned;
    /** Hops and spices in a pot of wort, and when they went in. */
    private final List<BrewAddition> brewAdditions = new ArrayList<>();
    /** The cookbook recipe being followed here (the dish's id), or null: set with a cookbook, kept until changed. */
    private @Nullable Identifier guide;

    public Cooktop() {
        this(Optional.empty(), Direction.EAST, List.of(), List.of(), Optional.empty(), 0, Optional.empty(), 0.0F, 0, 0, 1, 0.0F, 0, -1L, false, List.of());
    }

    private Cooktop(Optional<ItemStackTemplate> cookwareItem, Direction handle, List<CookingSlot> pan, List<ItemStackTemplate> potIngredients,
                    Optional<Identifier> potLiquid, int potLiquidUnits, Optional<ItemStackTemplate> potResult, float potProgress,
                    int potCookTicks, int potServings, int potBatch, float heat, int heatedTicks, long pickedUpAt, boolean batchSeasoned,
                    List<BrewAddition> brewAdditions) {
        this.cookwareItem = cookwareItem.orElse(null);
        this.handle = handle;
        this.pan.addAll(pan);
        this.potIngredients.addAll(potIngredients);
        this.potLiquid = potLiquid.orElse(null);
        this.potLiquidUnits = potLiquidUnits;
        this.potResult = potResult.orElse(null);
        this.potProgress = potProgress;
        this.potCookTicks = potCookTicks;
        this.potServings = potServings;
        this.potBatch = Math.max(1, potBatch);
        this.heat = heat;
        this.heatedTicks = heatedTicks;
        this.pickedUpAt = pickedUpAt;
        this.batchSeasoned = batchSeasoned;
        this.brewAdditions.addAll(brewAdditions);
    }

    /** Copies another cooktop's contents into this one (loading). */
    public void copyFrom(Cooktop other) {
        cookwareItem = other.cookwareItem;
        handle = other.handle;
        pan.clear();
        pan.addAll(other.pan);
        potIngredients.clear();
        potIngredients.addAll(other.potIngredients);
        potLiquid = other.potLiquid;
        potLiquidMilk = other.potLiquidMilk;
        potLiquidUnits = other.potLiquidUnits;
        potResult = other.potResult;
        potProgress = other.potProgress;
        potCookTicks = other.potCookTicks;
        potServings = other.potServings;
        potBatch = other.potBatch;
        heat = other.heat;
        heatedTicks = other.heatedTicks;
        pickedUpAt = other.pickedUpAt;
        batchSeasoned = other.batchSeasoned;
        brewAdditions.clear();
        brewAdditions.addAll(other.brewAdditions);
        guide = other.guide;
    }

    // ---- Following a cookbook recipe ----

    public @Nullable Identifier guide() {
        return guide;
    }

    /** Follows a recipe (or stops); a pot not yet done looks again at what it's cooking (only that dish, or goo). */
    public void setGuide(@Nullable Identifier guide) {
        this.guide = guide;
        if (isPot() && potServings == 0 && (potResult == null || potProgress < potCookTicks)) rematchPot();
    }

    /** Whether a recipe cooked at this station can be followed in this cookware (a pot's recipes fit a stock pot too). */
    public boolean suits(com.mowmaster.projectcookbook.Cookbook.CookbookRecipe.Station station) {
        CookwareType type = type();
        if (type == null) return false;
        return switch (station) {
            case SKILLET -> type == CookwareType.PAN;
            case POT -> type.isPot();
            case STOCK_POT -> type == CookwareType.STOCK_POT;
            default -> false;
        };
    }

    /**
     * The next key ingredient the followed recipe wants that isn't in yet (as many as are still wanted), or empty: no
     * recipe followed, or everything's in. What's in the pan or pot counts toward the steps in order.
     */
    public ItemStack nextIngredient() {
        if (guide == null) return ItemStack.EMPTY;
        com.mowmaster.projectcookbook.Cookbook.CookbookRecipe recipe = com.mowmaster.projectcookbook.Cookbook.CookbookRecipe.of(guide);
        if (recipe == null) return ItemStack.EMPTY;
        List<ItemStack> inside = new ArrayList<>();
        for (CookingSlot slot : pan) inside.add(slot.input().create());
        for (ItemStackTemplate ingredient : potIngredients) inside.add(ingredient.create());
        // Done cooking (or serving): nothing more to add
        if (potResult != null && potServings > 0) return ItemStack.EMPTY;
        for (var step : recipe.steps()) {
            if (!step.key()) continue;
            int wanted = step.count();
            for (int i = 0; i < inside.size() && wanted > 0; i++) {
                if (step.ingredient().test(inside.get(i))) {
                    inside.remove(i--);
                    wanted--;
                }
            }
            if (wanted > 0) {
                ItemStack icon = step.icon();
                if (!icon.isEmpty()) icon.setCount(Math.min(64, wanted));
                return icon;
            }
        }
        // Then its liquid
        if (recipe.liquid().isPresent()) {
            var liquid = recipe.liquid().get();
            if (!liquid.id().equals(potLiquid) || potLiquidUnits < liquid.units()) return liquidItem(liquid.id());
        }
        return ItemStack.EMPTY;
    }

    /** Something that pours this liquid in (the one that pours the most: a bucket over a bottle), or empty. */
    public static ItemStack liquidItem(Identifier liquid) {
        Item best = null;
        int units = 0;
        for (var entry : BuiltInRegistries.ITEM.getDataMap(PCDataMaps.POT_LIQUIDS).entrySet()) {
            if (entry.getValue().liquid().equals(liquid) && entry.getValue().units() > units) {
                units = entry.getValue().units();
                best = BuiltInRegistries.ITEM.getValueOrThrow(entry.getKey());
            }
        }
        return best == null ? ItemStack.EMPTY : new ItemStack(best);
    }

    // ---- Reading ----

    public @Nullable ItemStackTemplate cookwareItem() {
        return cookwareItem;
    }

    public boolean hasCookware() {
        return cookwareItem != null;
    }

    public @Nullable CookwareType type() {
        return cookwareItem != null && cookwareItem.item().value() instanceof CookwareItem cookware ? cookware.type() : null;
    }

    public CookwareMaterial material() {
        return cookwareItem != null && cookwareItem.item().value() instanceof CookwareItem cookware ? cookware.material() : CookwareMaterial.IRON;
    }

    public boolean isPot() {
        CookwareType type = type();
        return type != null && type.isPot();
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

    public int potLiquidUnits() {
        return potLiquidUnits;
    }

    /**
     * How high what's in a pot comes, in pixels above the burner (0: nothing liquid in it): its liquid by how full the pot
     * is, or a finished dish by the servings left. For the renderer and the boiling bubbles.
     */
    public float potSurface() {
        CookwareType type = type();
        if (type == null || !type.isPot()) return 0.0F;
        float fill;
        if (potServings > 0 && potResult != null) fill = (float) potServings / Math.max(1, recipeServings());
        else if (potLiquidUnits > 0) fill = (float) potLiquidUnits / Math.max(1, type.liquidUnits(material()));
        else return 0.0F;
        float low = CookwareType.POT_FLOOR + 0.5F, high = type.rimHeight() - 1.0F;
        return low + (high - low) * Math.max(0.15F, Math.min(1.0F, fill));
    }

    public float heat() {
        return heat;
    }

    /** Nothing cooking (liquid aside). */
    public boolean isEmpty() {
        return pan.isEmpty() && potIngredients.isEmpty() && potServings == 0;
    }

    /** Cooking speed from the cookware's heat: none below half warm, 1/10 to full while warming up, more when overheated. */
    public float heatFactor() {
        if (heat < COOKING_HEAT) return 0.0F;
        if (heat <= 1.0F) return 0.1F + 0.9F * (heat - COOKING_HEAT) / (1.0F - COOKING_HEAT);
        return heat;
    }

    public float potRatio() {
        return potResult == null || potCookTicks <= 0 ? -1 : potProgress / potCookTicks;
    }

    /** The progress bar shown over the burner: the pot, or the pan item furthest along. -1 for none. */
    public float displayRatio() {
        CookwareType type = type();
        if (type == CookwareType.PAN) {
            float best = -1;
            for (CookingSlot slot : pan) best = Math.max(best, slot.ratio());
            return best;
        }
        return type != null ? potRatio() : -1;
    }

    public @Nullable Doneness potDoneness() {
        return potResult == null ? null : Doneness.of(potProgress, potCookTicks);
    }

    /** The furthest-along food, for particles and sounds. */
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

    // ---- Cookware on and off ----

    /** Sets a pan or pot down: hot cookware picked up earlier brings its food back, cooled for the time it was carried. */
    public void setCookware(ItemStack item, Direction handle, Level level) {
        Cooktop carried = item.get(PCDataComponents.COOKTOP.get());
        if (carried != null) {
            copyFrom(carried);
            catchUp(level);
        } else {
            clearContents();
            heat = 0.0F;
            heatedTicks = 0;
            batchSeasoned = false;
        }
        ItemStack plain = item.copyWithCount(1);
        plain.remove(PCDataComponents.COOKTOP.get());
        if (carried == null) guide = null;
        cookwareItem = ItemStackTemplate.fromNonEmptyStack(plain, 1);
        this.handle = handle.getAxis().isHorizontal() ? handle : Direction.EAST;
        pickedUpAt = -1L;
    }

    /** Picks the pan or pot up; if it's hot or has anything in it, that goes with it. */
    public ItemStack takeCookware(Level level) {
        if (cookwareItem == null) return ItemStack.EMPTY;
        ItemStack item = cookwareItem.create();
        if (!isEmpty() || potLiquidUnits > 0 || heat > 0.0F) {
            pickedUpAt = level.getGameTime();
            Cooktop carried = new Cooktop();
            carried.copyFrom(this);
            carried.cookwareItem = null;
            item.set(PCDataComponents.COOKTOP.get(), carried);
        }
        cookwareItem = null;
        clearContents();
        heat = 0.0F;
        heatedTicks = 0;
        pickedUpAt = -1L;
        batchSeasoned = false;
        guide = null;
        return item;
    }

    /** Cooling (and a little cooking) for the time it was carried. */
    private void catchUp(Level level) {
        if (pickedUpAt < 0) return;
        long elapsed = level.getGameTime() - pickedUpAt;
        pickedUpAt = -1L;
        CookwareType type = type();
        int limit = material().retentionTicks(heatedTicks) * CARRIED_RETENTION * (type != null ? type.retentionMultiplier() : 1) + 20;
        for (long i = 0; i < Math.min(elapsed, limit); i++) {
            tick(Heat.COLD, false, CARRIED_RETENTION);
        }
    }

    /** How warm a carried pan or pot is now (0 to 1+), for its tooltip. */
    public float carriedHeat(long gameTime, CookwareType type, CookwareMaterial material) {
        if (pickedUpAt < 0) return heat;
        long elapsed = gameTime - pickedUpAt;
        float perTick = Math.max(1.0F, heat) / (material.retentionTicks(heatedTicks) * CARRIED_RETENTION * type.retentionMultiplier());
        return Math.max(0.0F, heat - elapsed * perTick);
    }

    public void clearContents() {
        pan.clear();
        potIngredients.clear();
        potLiquid = null;
        potLiquidMilk = null;
        potLiquidUnits = 0;
        potResult = null;
        potProgress = 0;
        potCookTicks = 0;
        potServings = 0;
        potBatch = 1;
        brewAdditions.clear();
    }

    /** The block holding it is gone: the cookware and raw ingredients drop (cooked food is lost). */
    public void dropContents(Level level, BlockPos pos) {
        for (CookingSlot slot : pan) {
            if (slot.doneness() == Doneness.COOKING) Block.popResource(level, pos, slot.input().create());
        }
        if (potResult == null || potProgress < potCookTicks) {
            for (ItemStackTemplate ingredient : potIngredients) Block.popResource(level, pos, ingredient.create());
        }
        if (cookwareItem != null) Block.popResource(level, pos, cookwareItem.create());
        cookwareItem = null;
        clearContents();
    }

    // ---- Cooking ----

    /**
     * One tick on a burner at this heat. Returns true if burnt food has caught fire (fireAt: how far past its cook
     * time burnt food catches fire; 0 never). Off the burner, pass Heat.COLD.
     */
    public boolean tick(Heat burner, float fireAt) {
        if (cookwareItem == null) return false;
        tick(burner, burner.isOn(), 1);
        if (fireAt <= 0 || !burner.isOn() || !material().canBurnFood()) return false;
        for (CookingSlot slot : pan) {
            if (Doneness.onFire(slot.progress(), slot.cookTicks(), fireAt)) return true;
        }
        return potResult != null && Doneness.onFire(potProgress, potCookTicks, fireAt);
    }

    private void tick(Heat burner, boolean onHeat, int retentionMultiplier) {
        CookwareType type = type();
        CookwareMaterial material = material();
        int retention = Math.max(1, material.retentionTicks(heatedTicks) * retentionMultiplier * (type != null ? type.retentionMultiplier() : 1));
        if (onHeat) {
            heatedTicks++;
            float target = isEmpty() ? MAX_OVERHEAT : 1.0F;
            if (heat < target) heat = Math.min(target, heat + burner.cookSpeed() / material.heatUpTicks());
            else if (heat > target) heat = Math.max(target, heat - (MAX_OVERHEAT - 1.0F) / retention);
        } else {
            heat = Math.max(0.0F, heat - Math.max(1.0F, heat) / retention);
        }

        float speed = (onHeat ? burner.cookSpeed() : RESIDUAL_SPEED) * heatFactor();
        if (speed <= 0) return;
        boolean hold = !onHeat && material.holdsFoodOffHeat();
        for (int i = 0; i < pan.size(); i++) {
            CookingSlot slot = pan.get(i);
            pan.set(i, slot.withProgress(advance(slot.progress(), slot.cookTicks(), speed, burner, material, hold, slot.stuck() ? STUCK_BURN : 1.0F)));
        }
        if (potResult != null) {
            potProgress = advance(potProgress, potCookTicks, speed, burner, material, hold, 1.0F);
            // Done: the servings are ready
            if (potProgress >= potCookTicks && potServings == 0) potServings = recipeServings();
        }
    }

    /** Progress after a tick: faster or slower past done by material; netherite never burns, and holds off the heat. */
    private static float advance(float progress, int cookTicks, float speed, Heat burner, CookwareMaterial material, boolean hold, float stuck) {
        if (cookTicks <= 0) return progress;
        float ratio = progress / cookTicks;
        float multiplier = 1.0F;
        if (ratio >= Doneness.OVERCOOKED_UNTIL) multiplier = material.burnSpeed() * stuck;
        else if (ratio >= 1.0F) multiplier = material.overcookSpeed(burner) * stuck;
        float next = progress + speed * multiplier;
        if (hold) next = Math.min(next, Math.max(progress, cookTicks));
        if (!material.canBurnFood()) next = Math.min(next, Math.max(progress, cookTicks * Doneness.OVERCOOKED_UNTIL - 0.01F));
        return next;
    }

    /**
     * A cooked result: the ingredients' quality changed by doneness, warm from the moment it leaves the cookware, but
     * with less warm time if the cookware had started to cool (none if it's cold).
     */
    public static ItemStack cooked(ItemStack result, int ingredientLevel, Doneness doneness, Level level, float warmth) {
        return cooked(result, ingredientLevel, doneness.qualityChange(), level, warmth);
    }

    /** As above, with the stars it gains or loses given (food cooked by degrees: CookingSlot.qualityChange). */
    public static ItemStack cooked(ItemStack result, int ingredientLevel, int qualityChange, Level level, float warmth) {
        QualityHelper.withLevel(result, Math.max(0, ingredientLevel + qualityChange));
        com.mowmaster.projectcookbook.Food.Prepared.mark(result);
        Freshness.markCooked(result);
        Freshness.update(result, level);
        Freshness.scaleWarmth(result, level, warmth);
        return result;
    }

    private float warmth() {
        return heat >= WARM_HEAT ? 1.0F : heat / WARM_HEAT;
    }

    // ---- Pan ----

    public static @Nullable FryingRecipe fryingRecipe(ItemStack stack) {
        return stack.isEmpty() ? null : stack.typeHolder().getData(PCDataMaps.FRYING);
    }

    /**
     * Following a skillet recipe, only its ingredients go in the pan (true: this one doesn't). Food the pan can't fry
     * at all is turned away as usual.
     */
    public boolean guideRefuses(ItemStack stack) {
        if (guide == null || type() != CookwareType.PAN) return false;
        var recipe = com.mowmaster.projectcookbook.Cookbook.CookbookRecipe.of(guide);
        return recipe != null && recipe.station() == com.mowmaster.projectcookbook.Cookbook.CookbookRecipe.Station.SKILLET && !recipe.uses(stack);
    }

    public boolean canFry(ItemStack stack) {
        CookwareType type = type();
        return type == CookwareType.PAN && pan.size() < type.slots(material()) && fryingRecipe(stack) != null;
    }

    /**
     * Adds food to the pan. The first food into an empty pan starts a batch. With no seasoning left the food may stick;
     * seasoned, a stone or copper pan may leave it greasy.
     */
    public void addToPan(ItemStack stack, RandomSource random) {
        FryingRecipe recipe = fryingRecipe(stack);
        if (recipe == null) return;
        CookwareMaterial material = material();
        if (pan.isEmpty()) batchSeasoned = material.isNonStick() || seasoning() > 0;
        boolean stuck = !batchSeasoned && random.nextFloat() < material.stickChance();
        boolean greasy = batchSeasoned && random.nextFloat() < material.greasyChance();
        int ticks = Math.max(1, Math.round(recipe.ticks() * CookTime.of(stack)));
        pan.add(new CookingSlot(ItemStackTemplate.fromNonEmptyStack(stack, 1), 0, ticks, recipe.result(), stuck, greasy));
    }

    /**
     * Takes the furthest-along item out of the pan: raw if not done yet, cooked (with doneness) or burnt. Stuck food
     * may not come out (returns empty; it's loose for the next try). The last item out ends the batch.
     */
    public ItemStack takeFromPan(Level level) {
        if (pan.isEmpty()) return ItemStack.EMPTY;
        int best = 0;
        for (int i = 1; i < pan.size(); i++) {
            if (pan.get(i).ratio() > pan.get(best).ratio()) best = i;
        }
        CookingSlot slot = pan.get(best);
        if (slot.stuck() && level.getRandom().nextFloat() < STUCK_HOLD) {
            pan.set(best, slot.unstuck().withProgress(slot.progress()));
            stuckLoose = true;
            return ItemStack.EMPTY;
        }
        pan.remove(best);
        if (pan.isEmpty()) endBatch();
        lastTaken = slot.doneness();
        ItemStack input = slot.input().create();
        return switch (slot.doneness()) {
            case COOKING -> input;
            case BURNT -> new ItemStack(PCCooking.BURNT_FOOD.get());
            default -> {
                // Stuck food is a star worse (torn), greasy food a star worse too
                int level0 = QualityHelper.getLevel(input) - (slot.stuck() ? 1 : 0) - (slot.greasy() ? 1 : 0);
                ItemStack result = slot.cookedResult(Math.max(0, level0), level, warmth());
                if (slot.greasy()) result.set(PCDataComponents.GREASY.get(), net.minecraft.util.Unit.INSTANCE);
                yield result;
            }
        };
    }

    /** How done the last food taken out was (for skill experience), cleared when read. */
    private @Nullable Doneness lastTaken;

    public @Nullable Doneness takeLastDoneness() {
        Doneness taken = lastTaken;
        lastTaken = null;
        return taken;
    }

    /** Set when the last try at taking food out found it stuck (for the message), cleared when read. */
    private boolean stuckLoose;

    public boolean wasStuck() {
        boolean was = stuckLoose;
        stuckLoose = false;
        return was;
    }

    /** The pan is empty: the batch used up a star of seasoning (gold never runs out). */
    private void endBatch() {
        if (batchSeasoned && !material().isNonStick()) setSeasoning(seasoning() - 1);
        batchSeasoned = false;
    }

    // ---- Oil and seasoning (frying pans) ----

    /** Whether oil would add seasoning: a frying pan that isn't gold and isn't full. */
    public boolean canOil() {
        return type() == CookwareType.PAN && !material().isNonStick() && seasoning() < material().maxSeasoning();
    }

    /** Oil seasons the pan to its most stars. */
    public void oil() {
        setSeasoning(material().maxSeasoning());
    }

    /** The pan's seasoning stars, kept on the pan item. */
    public int seasoning() {
        return cookwareItem == null ? 0 : seasoningOf(cookwareItem.create());
    }

    public static int seasoningOf(ItemStack pan) {
        return pan.getOrDefault(PCDataComponents.SEASONING.get(), 0);
    }

    /** Whether a pan sparkles (4 stars or more, or gold). */
    public boolean sparkles() {
        return type() == CookwareType.PAN && (material().isNonStick() || seasoning() >= CookwareMaterial.WELL_SEASONED);
    }

    /** Sets the seasoning on the pan item; from 4 stars it gets the sparkle (enchantment glint). */
    private void setSeasoning(int seasoning) {
        if (cookwareItem == null) return;
        int value = Math.clamp(seasoning, 0, material().maxSeasoning());
        ItemStack item = cookwareItem.create();
        if (value <= 0) item.remove(PCDataComponents.SEASONING.get());
        else item.set(PCDataComponents.SEASONING.get(), value);
        if (value >= CookwareMaterial.WELL_SEASONED) item.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        else item.remove(DataComponents.ENCHANTMENT_GLINT_OVERRIDE);
        cookwareItem = ItemStackTemplate.fromNonEmptyStack(item, 1);
    }

    /** Seasoning stars, filled up to the pan's most (★★★☆☆), or ∞ for gold. Aqua from 4 stars (sparkling). */
    public static Component seasoningText(CookwareMaterial material, int seasoning) {
        String key = "cookware." + PCReferences.MODID + ".seasoning";
        if (material.isNonStick()) return Component.translatable(key, "∞").withStyle(ChatFormatting.AQUA);
        int max = material.maxSeasoning();
        int stars = Math.clamp(seasoning, 0, max);
        ChatFormatting color = stars >= CookwareMaterial.WELL_SEASONED ? ChatFormatting.AQUA : stars > 0 ? ChatFormatting.GOLD : ChatFormatting.GRAY;
        return Component.translatable(key, "★".repeat(stars) + "☆".repeat(max - stars)).withStyle(color);
    }

    // ---- Pot ----

    /** What pouring this item in gives: water bottles in code, everything else from projectcookbook:pot_liquids. */
    public static @Nullable PotLiquidSource liquidSource(ItemStack stack) {
        if (stack.isEmpty()) return null;
        PotionContents potion = stack.get(DataComponents.POTION_CONTENTS);
        if (stack.is(Items.POTION) && potion != null && potion.is(Potions.WATER)) {
            return new PotLiquidSource(PotLiquidSource.WATER, PotLiquidSource.BOTTLE, Optional.of(new ItemStackTemplate(Items.GLASS_BOTTLE)));
        }
        return stack.typeHolder().getData(PCDataMaps.POT_LIQUIDS);
    }

    private boolean potAcceptsLiquid() {
        return isPot() && potServings == 0 && (potResult == null || potProgress < potCookTicks);
    }

    public boolean canPourIn(ItemStack stack) {
        CookwareType type = type();
        PotLiquidSource source = liquidSource(stack);
        // One liquid at a time, and one milk: cow's and goat's don't mix
        return source != null && type != null && potAcceptsLiquid()
                && (potLiquid == null || (potLiquid.equals(source.liquid()) && java.util.Objects.equals(potLiquidMilk, com.mowmaster.projectcookbook.Food.DishMilk.ofLiquid(stack))))
                && potLiquidUnits + source.units() <= type.liquidUnits(material());
    }

    /** Pours the item's liquid in; returns what's left in hand (empty bucket, glass bottle). */
    public ItemStack pourIn(ItemStack stack) {
        PotLiquidSource source = liquidSource(stack);
        if (source == null) return ItemStack.EMPTY;
        if (potLiquid == null) potLiquidMilk = com.mowmaster.projectcookbook.Food.DishMilk.ofLiquid(stack);
        potLiquid = source.liquid();
        potLiquidUnits += source.units();
        rematchPot();
        return source.remainder().map(ItemStackTemplate::create).orElse(ItemStack.EMPTY);
    }

    /**
     * Scoops liquid back out before cooking starts, any liquid: an empty container takes what a full one of it pours in (an
     * empty bucket a bucket of water, milk, broth or blood; a glass bottle a bottle of water or blood: PotLiquidSource.scoop).
     */
    public ItemStack scoopOut(ItemStack container) {
        if (!potAcceptsLiquid() || potLiquid == null || potLiquidUnits <= 0 || (potResult != null && potProgress > 0)) return ItemStack.EMPTY;
        PotLiquidSource.Scooped scooped = PotLiquidSource.scoop(potLiquid, container);
        if (scooped == null || potLiquidUnits < scooped.units()) return ItemStack.EMPTY;
        potLiquidUnits -= scooped.units();
        ItemStack filled = com.mowmaster.projectcookbook.Food.DishMilk.withMilk(scooped.filled(), potLiquidMilk);
        if (potLiquidUnits == 0) {
            potLiquid = null;
            potLiquidMilk = null;
        }
        rematchPot();
        return filled;
    }

    /** Whether ingredients can still go in or come out: a pot whose dish isn't cooked yet. */
    public boolean potOpen() {
        return isPot() && potServings == 0 && (potResult == null || potProgress < potCookTicks);
    }

    /** The pot's ingredients were changed from outside (scooped back out): it looks again at what it's making. */
    public void ingredientsChanged() {
        rematchPot();
    }

    /** Ingredients can go in until the dish is done cooking, while there's room for them (fitsInPot). */
    public boolean canAddToPot(ItemStack stack) {
        CookwareType type = type();
        return type != null && type.isPot() && !stack.isEmpty() && !com.mowmaster.projectcookbook.Pantry.StationPantry.isKitchenware(stack)
                && potServings == 0 && (potResult == null || potProgress < potCookTicks)
                && (stack.has(DataComponents.FOOD) || isPotIngredient(stack)) && fitsInPot(stack);
    }

    /**
     * Room for one more of this: ingredients of a kind share a slot (up to the slot's units: IngredientUnits), and a new
     * kind needs a free slot.
     */
    public boolean fitsInPot(ItemStack stack) {
        CookwareType type = type();
        if (type == null) return false;
        int units = com.mowmaster.projectcookbook.Cookbook.IngredientUnits.of(stack);
        Map<Item, Integer> slots = potSlots();
        Integer used = slots.get(stack.getItem());
        if (used != null) return used + units <= type.slotUnits();
        return slots.size() < type.slots(material()) && units <= type.slotUnits();
    }

    /** The pot's slots: each kind of ingredient in it and the units it takes. */
    public Map<Item, Integer> potSlots() {
        Map<Item, Integer> slots = new java.util.LinkedHashMap<>();
        for (ItemStackTemplate ingredient : potIngredients) {
            ItemStack stack = ingredient.create();
            slots.merge(stack.getItem(), com.mowmaster.projectcookbook.Cookbook.IngredientUnits.of(stack), Integer::sum);
        }
        return slots;
    }

    /** The cookbook's pot recipes. */
    private static List<Map.Entry<ResourceKey<Item>, com.mowmaster.projectcookbook.Cookbook.CookbookRecipe>> potRecipes() {
        List<Map.Entry<ResourceKey<Item>, com.mowmaster.projectcookbook.Cookbook.CookbookRecipe>> recipes = new ArrayList<>();
        for (var entry : BuiltInRegistries.ITEM.getDataMap(PCDataMaps.COOKBOOK).entrySet()) {
            if (entry.getValue().inPot()) recipes.add(entry);
        }
        return recipes;
    }

    private static boolean isPotIngredient(ItemStack stack) {
        for (var entry : potRecipes()) if (entry.getValue().uses(stack)) return true;
        return false;
    }

    public void addToPot(ItemStack stack) {
        potIngredients.add(ItemStackTemplate.fromNonEmptyStack(stack, 1));
        rematchPot();
    }

    /** Takes the last ingredient back out, while the dish isn't done. */
    public ItemStack takeLastIngredient() {
        if (potIngredients.isEmpty() || potServings > 0 || (potResult != null && potProgress >= potCookTicks)) return ItemStack.EMPTY;
        ItemStack stack = potIngredients.removeLast().create();
        rematchPot();
        return stack;
    }

    // ---- Wort: hops and spices, by when they go in ----

    private boolean isWort() {
        return potResult != null && potResult.item().value() instanceof WortBucketItem;
    }

    public List<BrewAddition> brewAdditions() {
        return brewAdditions;
    }

    /**
     * When hops or a spice would go into this pot of wort now, or null if they can't: hops at the start of the boil
     * (before 40% of it) bitter it, later in the boil give it flavour, and once it's done (while it cools, before it's
     * served) aroma; spices go in any time during the boil.
     */
    public BrewAddition.@Nullable Timing additionTiming(ItemStack stack) {
        if (!isPot() || !isWort() || stack.isEmpty() || brewAdditions.size() >= BrewAddition.MAX * potBatch) return null;
        boolean hops = stack.is(PCBrewing.HOP_CONES.get());
        boolean spice = !hops && stack.typeHolder().getData(PCDataMaps.BREW_SPICES) != null;
        if (!hops && !spice) return null;
        boolean boiling = potServings == 0 && potProgress < potCookTicks;
        if (boiling) {
            if (spice) return BrewAddition.Timing.SPICE;
            return potProgress / potCookTicks < BrewAddition.BITTER_UNTIL ? BrewAddition.Timing.BITTER : BrewAddition.Timing.FLAVOUR;
        }
        return hops && isPotReady() && potDoneness() != Doneness.BURNT ? BrewAddition.Timing.AROMA : null;
    }

    public void addBrewAddition(ItemStack stack, BrewAddition.Timing timing) {
        Identifier id = stack.typeHolder().unwrapKey().map(key -> key.identifier()).orElse(null);
        if (id != null) brewAdditions.add(new BrewAddition(id, timing));
    }

    /**
     * Finds what the pot is cooking now.
     * Following a cookbook recipe (guide): only that dish, if the pot holds it (as below); anything else in it cooks into
     * food goo (isGoo), and the goo's timer starts over whenever the pot's contents change, so it only comes out of a pot
     * left alone that way.
     * Otherwise the cookbook recipe the pot holds: everything in it is one of the recipe's ingredients, it has at least as
     * many of each key ingredient as the recipe asks, and enough of the recipe's liquid (and no other). Of those that fit,
     * the one with the most key ingredients, then the one asking for the most of them (12 apple slices: jelly, not the 8
     * of apples in syrup). A stock pot recipe needs a stock pot; a pot recipe cooks in either.
     */
    private void rematchPot() {
        CookwareType type = type();
        List<ItemStack> items = potIngredients.stream().map(ItemStackTemplate::create).toList();
        ItemStackTemplate result = null;
        com.mowmaster.projectcookbook.Cookbook.CookbookRecipe best = null;
        var guided = guide != null ? com.mowmaster.projectcookbook.Cookbook.CookbookRecipe.of(guide) : null;
        if (guided != null && guided.inPot() && type != null && type.isPot()) {
            if (!items.isEmpty()) {
                best = guided;
                boolean fits = guided.station() != com.mowmaster.projectcookbook.Cookbook.CookbookRecipe.Station.STOCK_POT || type == CookwareType.STOCK_POT;
                result = fits && potMatches(guided, items, false) ? new ItemStackTemplate(BuiltInRegistries.ITEM.getValue(guide)) : new ItemStackTemplate(PCCooking.FOOD_GOO.get());
            }
        } else if (type != null && type.isPot() && !items.isEmpty()) {
            int bestKeys = -1;
            int bestAmount = -1;
            for (var entry : potRecipes()) {
                var recipe = entry.getValue();
                if (recipe.station() == com.mowmaster.projectcookbook.Cookbook.CookbookRecipe.Station.STOCK_POT && type != CookwareType.STOCK_POT) continue;
                // Unlocked recipes (regional dishes) only come from following them
                if (!recipe.known() || !potMatches(recipe, items, true)) continue;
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
                    best = recipe;
                    result = new ItemStackTemplate(BuiltInRegistries.ITEM.getValueOrThrow(entry.getKey()));
                }
            }
        }
        if (result == null) {
            potResult = null;
            potCookTicks = 0;
            potProgress = 0;
            potBatch = 1;
            return;
        }
        if (potResult == null || !potResult.equals(result) || isGoo(result)) potProgress = 0;
        potResult = result;
        potCookTicks = Math.max(1, Math.round(best.ticks() * CookTime.average(items)));
        potBatch = isGoo(result) ? 1 : Math.max(1, (int) Math.floor(potScale(best, items)));
        potServings = 0;
    }

    private static boolean isGoo(@Nullable ItemStackTemplate result) {
        return result != null && result.item().value() == PCCooking.FOOD_GOO.get();
    }

    /**
     * Food goo, served: the poorest quality, and only what its ingredients would have fed, shared out between the
     * servings, with none of their effects.
     */
    private ItemStack goo(int servings) {
        int nutrition = 0;
        float saturation = 0;
        for (ItemStackTemplate ingredient : potIngredients) {
            var food = ingredient.create().get(DataComponents.FOOD);
            if (food == null) continue;
            nutrition += food.nutrition();
            saturation += food.saturation();
        }
        int share = Math.max(1, servings);
        ItemStack goo = new ItemStack(PCCooking.FOOD_GOO.get());
        goo.set(DataComponents.FOOD, new net.minecraft.world.food.FoodProperties(Math.max(1, Math.round((float) nutrition / share)), saturation / share, false));
        return QualityHelper.withLevel(goo, 0);
    }

    /**
     * Whether the pot holds the recipe: at least as many of each key ingredient as it asks (a tagged step counts every
     * item in the tag: two "any fruit" filled by three different fruits), and enough of its liquid (and no other). strict:
     * nothing else may be in it (how a pot not following a recipe tells dishes apart); following a recipe, extras are
     * the cook's own touch and go into the dish (potStrength).
     */
    private boolean potMatches(com.mowmaster.projectcookbook.Cookbook.CookbookRecipe recipe, List<ItemStack> items, boolean strict) {
        if (strict) for (ItemStack item : items) if (!recipe.uses(item)) return false;
        for (var step : recipe.steps()) {
            if (step.key() && count(step, items) < step.count()) return false;
        }
        if (recipe.liquid().isPresent()) {
            var liquid = recipe.liquid().get();
            return liquid.id().equals(potLiquid) && potLiquidUnits >= liquid.units();
        }
        return potLiquidUnits == 0;
    }

    private static int count(com.mowmaster.projectcookbook.Cookbook.CookbookRecipe.Step step, List<ItemStack> items) {
        int count = 0;
        for (ItemStack item : items) if (step.ingredient().test(item)) count++;
        return count;
    }

    /**
     * How many times the recipe the pot holds: by its liquid (twice the broth, twice the servings), or without one by
     * its key ingredients (whole copies of the recipe).
     */
    private float potScale(com.mowmaster.projectcookbook.Cookbook.CookbookRecipe recipe, List<ItemStack> items) {
        if (recipe.liquid().isPresent()) return Math.max(1.0F, (float) potLiquidUnits / recipe.liquid().get().units());
        int copies = Integer.MAX_VALUE;
        for (var step : recipe.steps()) {
            if (step.key()) copies = Math.min(copies, count(step, items) / step.count());
        }
        return copies == Integer.MAX_VALUE ? 1.0F : Math.max(1, copies);
    }

    private com.mowmaster.projectcookbook.Cookbook.@Nullable CookbookRecipe potRecipe() {
        return potResult == null ? null : com.mowmaster.projectcookbook.Cookbook.CookbookRecipe.of(potResult.item());
    }

    /** The servings the pot makes: the recipe's, times how many times the recipe it holds. */
    private int recipeServings() {
        // Goo: the followed recipe's servings
        if (isGoo(potResult)) {
            var guided = guide != null ? com.mowmaster.projectcookbook.Cookbook.CookbookRecipe.of(guide) : null;
            return guided != null ? guided.servings() : 1;
        }
        var recipe = potRecipe();
        if (recipe == null) return 1;
        List<ItemStack> items = potIngredients.stream().map(ItemStackTemplate::create).toList();
        return Math.max(1, Math.min(64, Math.round(recipe.servings() * potScale(recipe, items))));
    }

    /**
     * How strong each serving is in each key ingredient: what went in against what the recipe asks, for each time the
     * recipe the pot holds (twice the chicken in one batch: 2; twice the broth: everything 0.5).
     */
    private Map<Identifier, Float> potStrength() {
        var recipe = potRecipe();
        Map<Identifier, Float> strength = new java.util.LinkedHashMap<>();
        if (recipe == null) return strength;
        List<ItemStack> items = potIngredients.stream().map(ItemStackTemplate::create).toList();
        float scale = potScale(recipe, items);
        // Each item in the pot, by kind: a key step's items against what the step asks (tagged steps by each item they
        // were filled with: three fruits for two, each a share); extras (optional steps and the cook's own touches)
        // against one apiece
        for (ItemStack item : items) {
            // Herbs and spices go by the batch, not the serving (potSeasonings)
            if (com.mowmaster.projectcookbook.Food.FoodEffects.isSeasoning(item.getItem())) continue;
            float asked = 1.0F;
            for (var step : recipe.steps()) {
                if (step.key() && step.ingredient().test(item)) {
                    asked = step.count();
                    break;
                }
            }
            strength.merge(BuiltInRegistries.ITEM.getKey(item.getItem()), 1.0F / asked / scale, Float::sum);
        }
        return strength;
    }

    /**
     * The herbs and spices in the pot, in units, for the whole batch (Food/FoodEffects): a pinch flavours every serving, so
     * a bigger batch doesn't thin them out.
     */
    private Map<Identifier, Integer> potSeasonings() {
        Map<Identifier, Integer> seasonings = new java.util.LinkedHashMap<>();
        for (ItemStackTemplate ingredient : potIngredients) {
            ItemStack item = ingredient.create();
            if (!com.mowmaster.projectcookbook.Food.FoodEffects.isSeasoning(item.getItem())) continue;
            seasonings.merge(BuiltInRegistries.ITEM.getKey(item.getItem()), com.mowmaster.projectcookbook.Cookbook.IngredientUnits.of(item), Integer::sum);
        }
        return seasonings;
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
    public ItemStack servePot(Level level) {
        if (!isPotReady() || potResult == null) return ItemStack.EMPTY;
        Doneness doneness = potDoneness();
        lastTaken = doneness;
        ItemStack served;
        if (doneness == Doneness.BURNT) {
            served = new ItemStack(PCCooking.BURNT_FOOD.get());
            potServings = 0;
        } else if (isWort()) {
            // Wort: a bucket each, with its share of the sugar, hops and spices (no warmth or freshness: it's for brewing)
            int sum = 0;
            for (ItemStackTemplate ingredient : potIngredients) sum += QualityHelper.getLevel(ingredient.create());
            int average = potIngredients.isEmpty() ? 0 : Math.round((float) sum / potIngredients.size());
            served = WortBucketItem.of(Wort.brew(potIngredients, brewAdditions, potBatch), Math.max(0, average + doneness.qualityChange()));
            potServings--;
        } else {
            int sum = 0;
            for (ItemStackTemplate ingredient : potIngredients) sum += QualityHelper.getLevel(ingredient.create());
            int average = potIngredients.isEmpty() ? 0 : Math.round((float) sum / potIngredients.size());
            if (isGoo(potResult)) {
                // Goo: no doneness bonus, no strength, the poorest quality (but still warm from the pot)
                served = goo(recipeServings());
                com.mowmaster.projectcookbook.Food.Prepared.mark(served);
                Freshness.markCooked(served);
                Freshness.update(served, level);
                Freshness.scaleWarmth(served, level, warmth());
            } else {
                served = cooked(potResult.create(), average, doneness, level, warmth());
                com.mowmaster.projectcookbook.Cookbook.DishStrength.apply(served, potStrength());
                Map<Identifier, Integer> seasonings = potSeasonings();
                if (!seasonings.isEmpty()) served.set(PCDataComponents.DISH_SEASONINGS.get(), Map.copyOf(seasonings));
                // Whose milk it was made with, and its liquid, for its food effects
                com.mowmaster.projectcookbook.Food.DishMilk.mark(served,
                        com.mowmaster.projectcookbook.Food.DishMilk.of(potLiquidMilk, potIngredients.stream().map(ItemStackTemplate::create).toList()), potLiquid);
            }
            potServings--;
        }
        if (potServings <= 0) clearContents();
        return served;
    }

    // ---- What players see ----

    /** Changes when anything a player would notice changes, so clients are told. */
    public int stage() {
        CookwareType type = type();
        int stage = type == null ? 0 : type.ordinal() + 1;
        stage = stage * 31 + Math.min(10, (int) (heat * 2));
        for (CookingSlot slot : pan) stage = stage * 31 + slot.doneness().ordinal() + 1;
        Doneness pot = potDoneness();
        stage = stage * 31 + potIngredients.size();
        stage = stage * 31 + brewAdditions.size();
        stage = stage * 31 + (pot == null ? 0 : pot.ordinal() + 1);
        return stage * 31 + potServings;
    }

    public Component status() {
        String key = "stove." + PCReferences.MODID + ".";
        MutableComponent line = Component.empty();
        CookwareType type = type();
        if (type == null) return line.append(Component.translatable(key + "no_cookware").withStyle(ChatFormatting.GRAY));
        // The cookbook recipe followed here
        if (guide != null) {
            BuiltInRegistries.ITEM.get(guide).ifPresent(item -> line.append(Component.translatable(key + "guide_status", new ItemStack(item).getHoverName()).withStyle(ChatFormatting.GOLD)).append("  "));
        }
        line.append(heatText()).append("  ");
        if (type == CookwareType.PAN) {
            line.append(seasoningText(material(), seasoning())).append("  ");
            if (pan.isEmpty()) line.append(Component.translatable(key + "pan_empty").withStyle(ChatFormatting.GRAY));
            for (int i = 0; i < pan.size(); i++) {
                CookingSlot slot = pan.get(i);
                if (i > 0) line.append(Component.literal("  "));
                line.append(slot.progressBar());
            }
        } else {
            line.append(liquidStatus(type)).append("  ");
            if (potResult == null) {
                line.append(Component.translatable(key + "pot_slots", potSlots().size(), type.slots(material())).withStyle(ChatFormatting.GRAY));
            } else {
                line.append(potResult.create().getHoverName());
                if (potBatch > 1) line.append(Component.literal(" x" + potBatch).withStyle(ChatFormatting.GRAY));
                line.append(" ").append(progressBar(potProgress / potCookTicks, potDoneness()));
                if (potServings > 0) line.append(Component.translatable(key + "servings", potServings).withStyle(ChatFormatting.WHITE));
                if (isWort() && !brewAdditions.isEmpty()) line.append(Component.translatable(key + "hops", brewAdditions.size()).withStyle(ChatFormatting.GREEN));
            }
        }
        return line;
    }

    /** How hot the cookware is: "Cold", "Warming 40%", "Hot", "Searing x2.5". */
    public Component heatText() {
        return heatText(heat);
    }

    public static Component heatText(float heat) {
        String key = "cookware." + PCReferences.MODID + ".";
        if (heat <= 0.0F) return Component.translatable(key + "cold").withStyle(ChatFormatting.DARK_GRAY);
        if (heat < 1.0F) return Component.translatable(key + "warming", Math.round(heat * 100)).withStyle(heat < COOKING_HEAT ? ChatFormatting.GRAY : ChatFormatting.YELLOW);
        if (heat <= 1.05F) return Component.translatable(key + "hot").withStyle(ChatFormatting.GOLD);
        return Component.translatable(key + "searing", String.format("%.1f", heat)).withStyle(ChatFormatting.RED);
    }

    /** "Water 16/32" (units) or "No liquid". */
    private Component liquidStatus(CookwareType type) {
        if (potLiquid == null || potLiquidUnits <= 0) {
            return Component.translatable("stove." + PCReferences.MODID + ".no_liquid").withStyle(ChatFormatting.GRAY);
        }
        return Component.empty()
                .append(Component.translatable(potLiquid.toLanguageKey("liquid")).withStyle(ChatFormatting.AQUA))
                .append(Component.literal(" " + potLiquidUnits + "/" + type.liquidUnits(material())).withStyle(ChatFormatting.AQUA));
    }

    public static Component progressBar(float ratio, @Nullable Doneness doneness) {
        MutableComponent bar = Component.empty().append(Doneness.progressNodes(ratio));
        if (doneness != null && doneness != Doneness.COOKING) bar.append(" ").append(doneness.displayName());
        return bar;
    }
}
