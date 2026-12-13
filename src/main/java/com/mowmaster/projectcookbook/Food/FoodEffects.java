package com.mowmaster.projectcookbook.Food;

import com.mowmaster.projectcookbook.Cookbook.CookbookRecipe;
import com.mowmaster.projectcookbook.Dairy.MilkKind;
import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Quality.QualityHelper;
import com.mowmaster.projectcookbook.Quality.QualityTier;
import com.mowmaster.projectcookbook.Registry.PCDataComponents;
import com.mowmaster.projectcookbook.Registry.PCDataMaps;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * What eating a food does: the effects of what went into it (projectcookbook:food_effects).
 * <ul>
 * <li>Each ingredient brings its effect, as much as its potency; a dish is its cookbook recipe's ingredients (a sub-dish
 *     in it, such as tomato sauce in a lasagna, its own ingredients at three quarters), or for a pot dish what actually
 *     went in, as strong as it went in (DishStrength), the cook's own extras included. The same effect from several
 *     ingredients adds up.</li>
 * <li>Potency sets the level: over 1.75 II, over 3 III. Better quality is more potent, and masterwork a level higher.</li>
 * <li>Herbs and spices go in by the unit, for the whole batch: every serving gets all of them, however many servings it
 *     made. Their level is by units, each level four times as much as the last (1 unit I, 4 II, 16 III, 64 IV).</li>
 * <li>Quality sets how many effects it gives (poor 1, common 2, fine 3, exquisite 4, masterwork all), the strongest
 *     first. Exquisite and masterwork dishes evolve them too: each brings its companion effect (EffectProfile).</li>
 * <li>Quality sets how long they last, between a least and a most; a dish of many different ingredients, or of aged
 *     ones (cured meats, aged cheese), lasts towards the most. Poor food may do nothing at all.</li>
 * <li>Anything poisonous in it turns every effect into its opposite.</li>
 * <li>Raw ingredients (meat, fish, eggs, milk, farmed produce) eaten as they are do nothing; foraged foods do.</li>
 * <li>Eating an effect you already have keeps the better level and adds to its time, up to the most this food could
 *     give; a weaker one adds less: half its time a level below, a quarter two below, none three or more below
 *     (FoodEffects.stack).</li>
 * </ul>
 */
public final class FoodEffects {
    private FoodEffects() {}

    /** How much of a sub-dish's ingredients a dish made with it gets. */
    public static final float SUB_DISH = 0.75F;
    /** How much an optional step brings, against a key one. */
    public static final float OPTIONAL_STEP = 0.5F;
    /** How deep sub-dishes are followed. */
    private static final int MAX_DEPTH = 4;
    /** Different ingredients for a dish to last as long as its quality allows. */
    public static final int FULL_COMPLEXITY = 12;
    /** The highest level food gives (IV). */
    public static final int MAX_AMPLIFIER = 3;
    /** The highest level a drink can push an effect to (V). */
    public static final int MAX_ENHANCED = 4;
    /** The least any effect lasts, in ticks. */
    private static final int MIN_TICKS = 200;

    // Seconds each tier's effects last, least and most (between tiers, a third of the way per star). Masterwork's most
    // is 20 minutes at 1 star, 40 at 2 and an hour at 3, where the most complex dishes last for good.
    private static final int[] LEAST = {0, 60, 120, 240, 480};
    private static final int[] MOST = {60, 240, 480, 900, 1200};
    private static final int[] MASTERWORK_MOST = {1200, 2400, 3600};

    /** Herb and spice units in a pot dish's whole batch (projectcookbook:dish_seasonings). */
    public static final com.mojang.serialization.Codec<Map<Identifier, Integer>> SEASONINGS_CODEC =
            com.mojang.serialization.Codec.unboundedMap(Identifier.CODEC, com.mojang.serialization.Codec.intRange(0, 65536));

    /** Seasoning units for each level above I: 4 for II, 16 for III, 64 for IV. */
    public static final float SEASONING_STEP = 4.0F;

    /**
     * What went into a food: each main ingredient effect and how much of it, each herb and spice effect and how many units
     * of it (for the whole batch), the different ingredients, how aged, and whether poisoned.
     */
    public static final class Mix {
        public final Map<Holder<MobEffect>, Float> potency = new LinkedHashMap<>();
        public final Map<Holder<MobEffect>, Float> seasoning = new LinkedHashMap<>();
        public final Set<Item> parts = new HashSet<>();
        public float aged = 1.0F;
        public boolean poisoned;

        public boolean isEmpty() {
            return potency.isEmpty() && seasoning.isEmpty();
        }
    }

    /** What eating this food would do: its effects, the chance of them, and the most it lets them stack to (ticks; -1: for good). */
    public record Result(List<MobEffectInstance> effects, float chance, int most, boolean poisoned) {
        public static final Result NONE = new Result(List.of(), 0.0F, 0, false);

        public boolean isEmpty() {
            return effects.isEmpty();
        }
    }

    // ---- What went in ----

    public static @Nullable FoodEffect entry(Item item) {
        return item.builtInRegistryHolder().getData(PCDataMaps.FOOD_EFFECTS);
    }

    /** Whether this goes into a dish by the unit, for the whole batch (an herb, spice or blend of them). */
    public static boolean isSeasoning(Item item) {
        FoodEffect entry = entry(item);
        return entry != null && entry.seasoning();
    }

    public static Mix gather(ItemStack stack) {
        Mix mix = new Mix();
        Map<Identifier, Float> strength = stack.get(PCDataComponents.DISH_STRENGTH.get());
        Map<Identifier, Integer> seasonings = stack.get(PCDataComponents.DISH_SEASONINGS.get());
        boolean potDish = (strength != null && !strength.isEmpty()) || (seasonings != null && !seasonings.isEmpty());
        // Whose milk its dairy is (goat's milk keeps goat's effect through the pot: DishMilk)
        MilkKind milk = DishMilk.of(stack);
        boolean ownEntry = entry(stack.getItem()) != null;
        if (potDish && !ownEntry) {
            // A pot dish: what went into the pot, as strong as it went into each serving; herbs and spices by the batch
            if (strength != null) {
                for (Map.Entry<Identifier, Float> part : strength.entrySet()) {
                    Item item = BuiltInRegistries.ITEM.getValue(part.getKey());
                    add(mix, item, milk, part.getValue(), part.getValue(), 1);
                }
            }
            if (seasonings != null) {
                for (Map.Entry<Identifier, Integer> part : seasonings.entrySet()) {
                    Item item = BuiltInRegistries.ITEM.getValue(part.getKey());
                    add(mix, item, milk, 1.0F, part.getValue(), 1);
                }
            }
        } else {
            add(mix, stack.getItem(), milk, 1.0F, 1.0F, 0);
        }
        // The liquid it was cooked or mixed in, when that has an effect (milk, broth: projectcookbook:dish_liquid)
        Identifier liquid = stack.get(PCDataComponents.DISH_LIQUID.get());
        if (liquid != null && !ownEntry) add(mix, BuiltInRegistries.ITEM.getValue(liquid), milk, 1.0F, 1.0F, 1);
        return mix;
    }

    /**
     * Adds an ingredient: weight is how much of a serving it is (main ingredients), units how many units of it went into
     * the batch (herbs and spices).
     */
    private static void add(Mix mix, Item item, MilkKind milk, float weight, float units, int depth) {
        if (depth > MAX_DEPTH || weight <= 0.0F || units <= 0.0F) return;
        FoodEffect entry = entry(item);
        if (entry != null) {
            if (entry.poisonous()) {
                mix.poisoned = true;
                mix.parts.add(item);
            }
            Holder<MobEffect> effect = entry.milk() ? milk.foodEffect() : entry.effect().orElse(null);
            if (effect != null && entry.potency() > 0.0F) {
                if (entry.seasoning()) mix.seasoning.merge(registered(effect), units * entry.potency(), Float::sum);
                else mix.potency.merge(registered(effect), weight * entry.potency(), Float::sum);
                mix.parts.add(item);
                mix.aged = Math.max(mix.aged, entry.duration());
            }
            for (Holder<Item> part : entry.ingredients()) add(mix, part.value(), milk, weight * SUB_DISH, units * SUB_DISH, depth + 1);
            return;
        }
        CookbookRecipe recipe = item.builtInRegistryHolder().getData(PCDataMaps.COOKBOOK);
        if (recipe == null) return;
        float share = depth == 0 ? 1.0F : SUB_DISH;
        for (CookbookRecipe.Step step : recipe.steps()) {
            ItemStack icon = step.icon();
            if (icon.isEmpty() || icon.getItem() == item) continue;
            float stepShare = share * (step.key() ? 1.0F : OPTIONAL_STEP);
            // A step's count is its units: what an herb or spice step asks for is what the batch gets
            add(mix, icon.getItem(), milk, weight * stepShare, step.count() * stepShare, depth + 1);
        }
    }

    // ---- What it does ----

    /** The quality its effects go by: its own, a star better eaten fresh (Freshness). */
    public static int quality(ItemStack stack, @Nullable Level level) {
        int bonus = level != null ? Freshness.qualityBonus(stack, level) : 0;
        return QualityTier.clampLevel(QualityHelper.getLevel(stack) + bonus);
    }

    /** An herb or spice's level from its units: any amount I, then four times as much for each level more. */
    public static int seasoningLevel(float units) {
        int level = 0;
        for (float needed = SEASONING_STEP; units >= needed && level < MAX_AMPLIFIER; needed *= SEASONING_STEP) level++;
        return level;
    }

    public static Result compute(ItemStack stack, @Nullable Level level) {
        if (stack.isEmpty()) return Result.NONE;
        // Only food made at one of our workstations or machines does anything (Food/Prepared): not food from a vanilla
        // furnace, smoker or campfire, crafted, foraged or harvested
        if (!Prepared.is(stack)) return Result.NONE;
        // A raw ingredient eaten as it is does nothing: only what's made from it does
        FoodEffect own = entry(stack.getItem());
        if (own != null && own.raw()) return Result.NONE;
        Mix mix = gather(stack);
        if (mix.isEmpty()) return Result.NONE;
        int quality = quality(stack, level);
        QualityTier tier = QualityTier.fromLevel(quality);

        // How rich it is: many different ingredients, and aged ones, make it last towards the most its quality allows
        float richness = Mth.clamp((mix.parts.size() - 1) / (float) (FULL_COMPLEXITY - 1) + (mix.aged - 1.0F) * 0.5F, 0.0F, 1.0F);
        int least = least(quality) * 20;
        int most = most(quality) * 20;
        boolean forGood = quality == QualityTier.MAX_LEVEL && richness >= 1.0F;
        int ticks = forGood ? MobEffectInstance.INFINITE_DURATION : Math.max(MIN_TICKS, Math.round(least + (most - least) * richness));

        // Each effect's level and how it ranks: main ingredients by potency (better quality more potent); herbs and spices
        // by their units (a level for each fourfold); both kinds of the same effect take the better. Masterwork adds a level.
        float potencyScale = 0.75F + 0.05F * quality;
        Map<Holder<MobEffect>, float[]> candidates = new LinkedHashMap<>();
        for (Map.Entry<Holder<MobEffect>, Float> main : mix.potency.entrySet()) {
            float potency = main.getValue() * potencyScale;
            int amplifier = potency >= 3.0F ? 2 : potency >= 1.75F ? 1 : 0;
            candidates.merge(main.getKey(), new float[] {amplifier, potency}, FoodEffects::better);
        }
        for (Map.Entry<Holder<MobEffect>, Float> herb : mix.seasoning.entrySet()) {
            int amplifier = seasoningLevel(herb.getValue());
            candidates.merge(herb.getKey(), new float[] {amplifier, 1.0F + amplifier}, FoodEffects::better);
        }
        List<Map.Entry<Holder<MobEffect>, float[]>> ranked = new ArrayList<>(candidates.entrySet());
        ranked.sort((a, b) -> Float.compare(b.getValue()[1], a.getValue()[1]));
        int count = tier == QualityTier.MASTERWORK ? ranked.size() : Math.min(ranked.size(), tier.ordinal() + 1);

        List<MobEffectInstance> out = new ArrayList<>();
        Set<Holder<MobEffect>> given = new HashSet<>();
        for (int i = 0; i < count; i++) {
            Holder<MobEffect> effect = ranked.get(i).getKey();
            int amplifier = Math.min(MAX_AMPLIFIER, (int) ranked.get(i).getValue()[0] + QualityTier.amplifierBonus(quality));
            if (mix.poisoned) effect = registered(opposite(effect));
            if (!given.add(effect)) continue;
            out.add(new MobEffectInstance(effect, ticks, amplifier));
        }
        // Exquisite and masterwork dishes evolve their effects: each brings its companion (half as long at exquisite)
        if (!mix.poisoned && tier.ordinal() >= QualityTier.EXQUISITE.ordinal()) {
            int companionTicks = forGood || tier == QualityTier.MASTERWORK ? ticks : Math.max(MIN_TICKS, ticks / 2);
            for (int i = 0; i < count; i++) {
                Holder<MobEffect> evolved = profile(ranked.get(i).getKey()).flatMap(EffectProfile::evolved).orElse(null);
                if (evolved != null) evolved = registered(evolved);
                if (evolved != null && given.add(evolved)) out.add(new MobEffectInstance(evolved, companionTicks, 0));
            }
        }
        // Poison always takes; poor food may do nothing
        float chance = mix.poisoned ? 1.0F : Math.min(1.0F, QualityTier.chanceMultiplier(quality));
        return new Result(out, chance, forGood ? MobEffectInstance.INFINITE_DURATION : Math.max(MIN_TICKS, most), mix.poisoned);
    }

    /** Of two {level, rank} candidates for one effect, the better level and the better rank. */
    private static float[] better(float[] a, float[] b) {
        return new float[] {Math.max(a[0], b[0]), Math.max(a[1], b[1])};
    }

    /** Eating it (server): its effects, stacked onto what the eater already has. */
    public static void eat(LivingEntity eater, ItemStack stack) {
        Level level = eater.level();
        if (level.isClientSide()) return;
        Result result = compute(stack, level);
        if (result.isEmpty() || level.getRandom().nextFloat() >= result.chance()) return;
        for (MobEffectInstance effect : result.effects()) stack(eater, effect, result.most());
    }

    /**
     * Adds an effect from food: the better level of the two is kept, and the time is added to what's left, up to the most
     * this food could give (or what's left, if that's already longer).
     */
    public static void stack(LivingEntity eater, MobEffectInstance effect, int most) {
        MobEffectInstance existing = eater.getEffect(effect.getEffect());
        if (existing == null || effect.isInfiniteDuration()) {
            eater.addEffect(effect);
            return;
        }
        int amplifier = Math.max(existing.getAmplifier(), effect.getAmplifier());
        if (existing.isInfiniteDuration()) {
            if (amplifier > existing.getAmplifier()) eater.addEffect(new MobEffectInstance(effect.getEffect(), MobEffectInstance.INFINITE_DURATION, amplifier));
            return;
        }
        // A weaker one adds less of its time: half a level below, a quarter two below, none three or more below (so a
        // strong dish can't be stretched out with lots of weak ones)
        int below = existing.getAmplifier() - effect.getAmplifier();
        int added = below <= 0 ? effect.getDuration() : below == 1 ? effect.getDuration() / 2 : below == 2 ? effect.getDuration() / 4 : 0;
        if (added <= 0) return;
        int duration = existing.getDuration() + added;
        if (most != MobEffectInstance.INFINITE_DURATION) duration = Math.min(duration, Math.max(existing.getDuration(), most));
        eater.addEffect(new MobEffectInstance(effect.getEffect(), duration, amplifier, effect.isAmbient(), effect.isVisible(), effect.showIcon()));
    }

    /**
     * A fruit or grain drink's effect (BrewKind.enhancesFood): onto an effect you already have it adds its level and its
     * time; otherwise it's twice as strong and twice as long.
     */
    public static void enhance(LivingEntity drinker, MobEffectInstance effect) {
        MobEffectInstance existing = drinker.getEffect(effect.getEffect());
        if (existing == null) {
            int amplifier = Math.min(MAX_ENHANCED, (effect.getAmplifier() + 1) * 2 - 1);
            int duration = effect.isInfiniteDuration() ? effect.getDuration() : effect.getDuration() * 2;
            drinker.addEffect(new MobEffectInstance(effect.getEffect(), duration, amplifier, effect.isAmbient(), effect.isVisible(), effect.showIcon()));
            return;
        }
        int amplifier = Math.min(MAX_ENHANCED, Math.max(existing.getAmplifier(), existing.getAmplifier() + effect.getAmplifier() + 1));
        int duration = existing.isInfiniteDuration() || effect.isInfiniteDuration() ? MobEffectInstance.INFINITE_DURATION
                : existing.getDuration() + effect.getDuration();
        drinker.addEffect(new MobEffectInstance(effect.getEffect(), duration, amplifier, effect.isAmbient(), effect.isVisible(), effect.showIcon()));
    }

    // ---- Effect profiles ----

    /** The registry's own holder for an effect (a registered DeferredHolder and a data-loaded one compare the same). */
    public static Holder<MobEffect> registered(Holder<MobEffect> effect) {
        return BuiltInRegistries.MOB_EFFECT.wrapAsHolder(effect.value());
    }

    public static java.util.Optional<EffectProfile> profile(Holder<MobEffect> effect) {
        return java.util.Optional.ofNullable(registered(effect).getData(PCDataMaps.EFFECT_PROFILES));
    }

    /** What an effect turns into in a poisoned dish (Nausea if it has no opposite of its own). */
    public static Holder<MobEffect> opposite(Holder<MobEffect> effect) {
        if (!effect.value().isBeneficial()) return effect;
        return profile(effect).flatMap(EffectProfile::opposite).orElse(MobEffects.NAUSEA);
    }

    // ---- Every effect food gives (the cookbook's Effects tab) ----

    /**
     * Every effect food can give: those of ingredients (and each milk's), what they grow into, and their opposites in
     * poisoned food, by id. The data maps are synced, so the client has them too.
     */
    public static List<Holder<MobEffect>> all() {
        Map<Identifier, Holder<MobEffect>> effects = new java.util.TreeMap<>();
        java.util.function.Consumer<Holder<MobEffect>> add = effect -> {
            Holder<MobEffect> registered = registered(effect);
            registered.unwrapKey().ifPresent(key -> effects.put(key.identifier(), registered));
        };
        for (FoodEffect entry : BuiltInRegistries.ITEM.getDataMap(PCDataMaps.FOOD_EFFECTS).values()) entry.effect().ifPresent(add);
        for (MilkKind milk : MilkKind.values()) add.accept(milk.foodEffect());
        for (Holder<MobEffect> base : List.copyOf(effects.values())) {
            profile(base).ifPresent(profile -> {
                profile.evolved().ifPresent(add);
                profile.opposite().ifPresent(add);
            });
        }
        return List.copyOf(effects.values());
    }

    /** Whether food can give this effect (all). */
    public static boolean isFoodEffect(Holder<MobEffect> effect) {
        Identifier id = registered(effect).unwrapKey().map(key -> key.identifier()).orElse(null);
        if (id == null) return false;
        for (Holder<MobEffect> food : all()) if (food.unwrapKey().map(key -> key.identifier().equals(id)).orElse(false)) return true;
        return false;
    }

    /** The ingredients that bring this effect (projectcookbook:food_effects; dairy by its milk), by id. */
    public static List<Item> foundIn(Holder<MobEffect> effect) {
        MobEffect wanted = effect.value();
        List<Item> items = new ArrayList<>();
        for (var entry : BuiltInRegistries.ITEM.getDataMap(PCDataMaps.FOOD_EFFECTS).entrySet()) {
            FoodEffect food = entry.getValue();
            boolean gives = food.effect().map(holder -> holder.value() == wanted).orElse(false);
            if (!gives && food.milk()) for (MilkKind milk : MilkKind.values()) gives |= milk.foodEffect().value() == wanted;
            if (gives) items.add(BuiltInRegistries.ITEM.getValueOrThrow(entry.getKey()));
        }
        items.sort(java.util.Comparator.comparing(item -> BuiltInRegistries.ITEM.getKey(item).toString()));
        return items;
    }

    /** Remembers an effect a player has had, for the cookbook's Effects tab (server). */
    public static void discover(net.minecraft.server.level.ServerPlayer player, Holder<MobEffect> effect) {
        Identifier id = registered(effect).unwrapKey().map(key -> key.identifier()).orElse(null);
        if (id == null) return;
        List<Identifier> known = player.getData(com.mowmaster.projectcookbook.Registry.PCAttachments.KNOWN_EFFECTS);
        if (known.contains(id) || !isFoodEffect(effect)) return;
        List<Identifier> more = new ArrayList<>(known);
        more.add(id);
        player.setData(com.mowmaster.projectcookbook.Registry.PCAttachments.KNOWN_EFFECTS, List.copyOf(more));
        player.syncData(com.mowmaster.projectcookbook.Registry.PCAttachments.KNOWN_EFFECTS);
        player.sendOverlayMessage(Component.translatable("cookbook." + PCReferences.MODID + ".effect_discovered", effect.value().getDisplayName()).withStyle(ChatFormatting.DARK_AQUA));
    }

    // ---- Durations ----

    private static int interpolate(int level, int[] values) {
        level = QualityTier.clampLevel(level);
        int tier = level / QualityTier.GRADES;
        int next = Math.min(values.length - 1, tier + 1);
        float progress = (float) (level % QualityTier.GRADES) / QualityTier.GRADES;
        return Math.round(Mth.lerp(progress, values[tier], values[next]));
    }

    /** The least a food of this quality's effects last (seconds). */
    public static int least(int level) {
        return interpolate(level, LEAST);
    }

    /** The most a food of this quality's effects last (seconds). */
    public static int most(int level) {
        QualityTier tier = QualityTier.fromLevel(level);
        if (tier == QualityTier.MASTERWORK) return MASTERWORK_MOST[QualityTier.stars(level) - 1];
        return interpolate(level, MOST);
    }

    // ---- Tooltip ----

    /** "Effects: Strength II (4:00), Night Vision (4:00)", with the chance for poor food; null if it does nothing. */
    public static @Nullable Component describe(ItemStack stack, @Nullable Level level) {
        Result result = compute(stack, level);
        if (result.isEmpty()) return null;
        MutableComponent text = Component.translatable("tooltip." + PCReferences.MODID + ".food_effects", describe(result.effects()));
        if (result.chance() < 1.0F) text.append(" ").append(Component.translatable("tooltip." + PCReferences.MODID + ".food_effects_chance", Math.round(result.chance() * 100)));
        return text.withStyle(result.poisoned() ? ChatFormatting.DARK_RED : ChatFormatting.BLUE);
    }

    /** "Strength II (4:00), Absorption (2:00)"; effects that last for good say so. */
    public static MutableComponent describe(List<MobEffectInstance> effects) {
        MutableComponent text = Component.empty();
        for (int i = 0; i < effects.size(); i++) {
            MobEffectInstance effect = effects.get(i);
            if (i > 0) text.append(", ");
            text.append(effect.getEffect().value().getDisplayName());
            if (effect.getAmplifier() > 0) text.append(" ").append(Component.translatable("enchantment.level." + (effect.getAmplifier() + 1)));
            if (effect.isInfiniteDuration()) {
                text.append(" (").append(Component.translatable("effect.duration.infinite")).append(")");
            } else {
                int seconds = effect.getDuration() / 20;
                text.append(String.format(" (%d:%02d)", seconds / 60, seconds % 60));
            }
        }
        return text;
    }
}
