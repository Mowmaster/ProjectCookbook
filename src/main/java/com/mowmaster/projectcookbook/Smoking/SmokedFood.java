package com.mowmaster.projectcookbook.Smoking;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.mowmaster.projectcookbook.Arborist.WoodTypes;
import com.mowmaster.projectcookbook.Dairy.CheeseWheelItem;
import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Quality.QualityHelper;
import com.mowmaster.projectcookbook.Quality.QualityTier;
import com.mowmaster.projectcookbook.Registry.PCDataComponents;
import com.mowmaster.projectcookbook.Registry.PCDataMaps;
import io.netty.buffer.ByteBuf;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.Consumable;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Something being smoked, or smoked (projectcookbook:smoked): how far it has cooked through (meat), how much smoke it
 * has taken on, how dried out (meat) or melted (cheese) it is, and the smoke it took on (wood chips from a smoker box,
 * or plain smoke). Its quality before smoking is kept, so the smoke's effect on quality is worked out fresh each time.
 * <p>
 * Meat (on a smoking hook or curing rack in smoke) cooks through in its recipe's days of low smoke; medium smoke is 1.5
 * times as fast and hot smoke twice, but once cooked, medium and hot smoke dry it out. Cold smoke barely cooks it and
 * gives too much smoke. Cooked through, it becomes its result (the same as fried), and if it isn't dried it is tender:
 * eaten twice as fast.
 * <p>
 * Cheese (a cheese wheel set down in smoke) takes on a full smoke in its days of cold smoke (longer for older wheels);
 * warmer smoke gives less, and medium and hot smoke melt it (ruining it if it stays too long).
 * <p>
 * Quality: a good smoke (enough, not too much) with mostly wood-chip smoke is a star better; too much smoke, drying out
 * and melting cost stars.
 */
public record SmokedFood(SmokingRecipe.Kind kind, float days, float cook, float smoke, float dry, Map<Identifier, Float> woods, int baseQuality,
                         Optional<Item> result) {
    /** Plain smoke, from a firebox with no smoker box (or no chips in it). */
    public static final Identifier PLAIN = Identifier.fromNamespaceAndPath(PCReferences.MODID, "smoke");

    /** Smoke between these is a good smoke; over TOO_SMOKY is too much. */
    public static final float GOOD_SMOKE = 0.6F, TOO_SMOKY = 1.5F;
    /** Dried meat (a star off) and dried out (two); melted cheese (ruined). */
    public static final float DRY = 0.5F, DRIED_OUT = 1.0F, MELTED = 1.0F;
    /** Not dried past this, cooked meat is tender. */
    public static final float TENDER_UNDER = 0.25F;

    public static final Codec<SmokedFood> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            SmokingRecipe.Kind.CODEC.optionalFieldOf("kind", SmokingRecipe.Kind.MEAT).forGetter(SmokedFood::kind),
            Codec.FLOAT.optionalFieldOf("days", 1.0F).forGetter(SmokedFood::days),
            Codec.FLOAT.optionalFieldOf("cook", 0.0F).forGetter(SmokedFood::cook),
            Codec.FLOAT.optionalFieldOf("smoke", 0.0F).forGetter(SmokedFood::smoke),
            Codec.FLOAT.optionalFieldOf("dry", 0.0F).forGetter(SmokedFood::dry),
            Codec.unboundedMap(Identifier.CODEC, Codec.FLOAT).optionalFieldOf("woods", Map.of()).forGetter(SmokedFood::woods),
            Codec.INT.optionalFieldOf("base_quality", 0).forGetter(SmokedFood::baseQuality),
            BuiltInRegistries.ITEM.byNameCodec().optionalFieldOf("result").forGetter(SmokedFood::result)
    ).apply(instance, SmokedFood::new));

    public static final StreamCodec<ByteBuf, SmokedFood> STREAM_CODEC = ByteBufCodecs.fromCodec(CODEC);

    public boolean isMeat() {
        return kind == SmokingRecipe.Kind.MEAT;
    }

    public boolean cooked() {
        return cook >= 1.0F;
    }

    public boolean melted() {
        return !isMeat() && dry >= MELTED;
    }

    public boolean tender() {
        return isMeat() && cooked() && dry < TENDER_UNDER;
    }

    /** How much of its smoke came from wood chips (not plain smoke), 0 to 1. */
    public float woodShare() {
        float total = 0, wood = 0;
        for (var entry : woods.entrySet()) {
            total += entry.getValue();
            if (!entry.getKey().equals(PLAIN)) wood += entry.getValue();
        }
        return total <= 0 ? 0 : wood / total;
    }

    /** Stars it gains or loses from smoking. */
    public int qualityChange() {
        if (melted()) return -3;
        int change = 0;
        if (smoke > TOO_SMOKY) change--;
        else if (smoke >= GOOD_SMOKE && woodShare() >= 0.5F && (!isMeat() || cooked())) change++;
        if (isMeat()) {
            if (dry >= DRIED_OUT) change -= 2;
            else if (dry >= DRY) change--;
        }
        return change;
    }

    /** How long it takes to eat, compared with normal: tender meat twice as fast, dried meat half again as long. */
    public float eatTimeFactor() {
        if (!isMeat() || !cooked()) return 1.0F;
        if (dry >= DRY) return 1.5F;
        return tender() ? 0.5F : 1.0F;
    }

    // ---- Smoking ----

    public static @Nullable SmokingRecipe recipe(ItemStack stack) {
        return stack.isEmpty() ? null : stack.typeHolder().getData(PCDataMaps.SMOKING);
    }

    public static @Nullable SmokedFood of(ItemStack stack) {
        return stack.get(PCDataComponents.SMOKED.get());
    }

    /** Whether it can be smoked: it has a smoking recipe, or is already being smoked. */
    public static boolean canSmoke(ItemStack stack, SmokingRecipe.Kind kind) {
        SmokedFood smoked = of(stack);
        if (smoked != null) return smoked.kind == kind;
        SmokingRecipe recipe = recipe(stack);
        return recipe != null && recipe.kind() == kind;
    }

    /** How cheese's smoking time grows with the wheel's age: fresh half, young normal, aged 1.5, mature twice. */
    private static float cheeseAgeFactor(ItemStack stack, long today) {
        var cheese = CheeseWheelItem.cheese(stack);
        if (cheese == null) return 1.0F;
        long age = cheese.age(today);
        return age < 3 ? 0.5F : age < 12 ? 1.0F : age < 30 ? 1.5F : 2.0F;
    }

    /**
     * Smokes something for some ticks in smoke of this heat and these woods (wood chip counts; empty for plain smoke).
     * Returns it, or what it became (meat cooked through turns into its result, carrying its smoking with it).
     */
    public static ItemStack smoke(ItemStack stack, SmokeHeat heat, Map<Identifier, Integer> woods, int ticks, long today) {
        SmokedFood food = of(stack);
        if (food == null) {
            SmokingRecipe recipe = recipe(stack);
            if (recipe == null) return stack;
            float days = recipe.days() * (recipe.kind() == SmokingRecipe.Kind.CHEESE ? cheeseAgeFactor(stack, today) : 1.0F);
            food = new SmokedFood(recipe.kind(), days, 0, 0, 0, Map.of(), QualityHelper.getLevel(stack), recipe.result());
        }
        float total = food.days * 24000.0F;
        float cook = food.cook, smoke = food.smoke, dry = food.dry;
        if (food.isMeat()) {
            float cookSpeed = switch (heat) { case COLD -> 0.25F; case LOW -> 1.0F; case MEDIUM -> 1.5F; case HIGH -> 2.0F; };
            float smokeSpeed = switch (heat) { case COLD -> 1.6F; case LOW -> 1.0F; case MEDIUM -> 0.8F; case HIGH -> 0.6F; };
            // Once cooked through, warm smoke dries it out (hot smoke in a quarter of its cooking time)
            float drySpeed = switch (heat) { case COLD -> 0.0F; case LOW -> 0.5F; case MEDIUM -> 2.0F; case HIGH -> 4.0F; };
            if (cook >= 1.0F) dry += drySpeed * ticks / total;
            cook = Math.min(1.0F, cook + cookSpeed * ticks / total);
            smoke += smokeSpeed * ticks / total;
        } else {
            float smokeSpeed = switch (heat) { case COLD -> 1.0F; case LOW -> 0.8F; case MEDIUM -> 0.6F; case HIGH -> 0.5F; };
            // Melting: medium smoke ruins it in about 2 minutes, hot in 1, low in 10
            float meltTicks = switch (heat) { case COLD -> 0.0F; case LOW -> 12000.0F; case MEDIUM -> 2400.0F; case HIGH -> 1200.0F; };
            if (meltTicks > 0) dry += ticks / meltTicks;
            smoke += smokeSpeed * ticks / total;
        }
        // The smoke's flavour: each wood by its share of the chips, or plain smoke
        float taken = Math.max(0.0F, smoke - food.smoke);
        Map<Identifier, Float> flavour = new HashMap<>(food.woods);
        int chips = woods.values().stream().mapToInt(Integer::intValue).sum();
        if (chips <= 0) flavour.merge(PLAIN, taken, Float::sum);
        else for (var entry : woods.entrySet()) flavour.merge(entry.getKey(), taken * entry.getValue() / chips, Float::sum);
        SmokedFood next = new SmokedFood(food.kind, food.days, cook, smoke, Math.min(dry, 2.0F), flavour, food.baseQuality, food.result);
        // Cooked through: it becomes its result
        ItemStack out = stack;
        if (next.isMeat() && next.cooked() && !food.cooked() && next.result.isPresent()) {
            out = new ItemStack(next.result.get(), stack.getCount());
        }
        out.set(PCDataComponents.SMOKED.get(), next);
        apply(out, today);
        return out;
    }

    /** Sets its quality and eating time from its smoking (cheese wheels: their age's quality and the smoke's). */
    public static void apply(ItemStack stack, long today) {
        SmokedFood food = of(stack);
        if (food == null) return;
        if (stack.getItem() instanceof CheeseWheelItem) CheeseWheelItem.refresh(stack, today);
        else QualityHelper.withLevel(stack, QualityTier.clampLevel(food.baseQuality + food.qualityChange()));
        com.mowmaster.projectcookbook.Food.Prepared.mark(stack);
        Consumable normal = stack.getItem().components().get(DataComponents.CONSUMABLE);
        if (normal != null) {
            float factor = food.eatTimeFactor();
            if (factor == 1.0F) stack.set(DataComponents.CONSUMABLE, normal);
            else stack.set(DataComponents.CONSUMABLE, new Consumable(normal.consumeSeconds() * factor, normal.animation(), normal.sound(),
                    normal.hasConsumeParticles(), normal.onConsumeEffects()));
        }
    }

    // ---- Tooltip ----

    public List<Component> describe() {
        String key = "smoked." + PCReferences.MODID + ".";
        List<Component> lines = new ArrayList<>();
        // Its smoke: the woods that make up most of it, or plain smoke
        List<Map.Entry<Identifier, Float>> top = new ArrayList<>(woods.entrySet());
        top.sort(Comparator.comparing((Map.Entry<Identifier, Float> entry) -> entry.getValue()).reversed());
        float total = (float) top.stream().mapToDouble(Map.Entry::getValue).sum();
        MutableComponent smokeOf = Component.empty();
        int shown = 0;
        for (var entry : top) {
            if (total <= 0 || entry.getValue() / total < 0.2F || shown >= 3) continue;
            if (shown++ > 0) smokeOf.append(", ");
            smokeOf.append(entry.getKey().equals(PLAIN) ? Component.translatable(key + "plain") : WoodTypes.name(entry.getKey()));
        }
        String amount = smoke > TOO_SMOKY ? "too_smoky" : smoke >= GOOD_SMOKE ? "smoked" : "lightly_smoked";
        lines.add(shown > 0 ? Component.translatable(key + amount + "_of", smokeOf).withStyle(smoke > TOO_SMOKY ? ChatFormatting.RED : ChatFormatting.GOLD)
                : Component.translatable(key + amount).withStyle(ChatFormatting.GOLD));
        // Wood chip flavours
        for (var entry : top) {
            if (entry.getKey().equals(PLAIN) || total <= 0 || entry.getValue() / total < 0.2F) continue;
            for (Component line : WoodTypes.describe(entry.getKey(), true, false)) lines.add(Component.literal("  ").append(line));
        }
        if (isMeat()) {
            if (!cooked()) lines.add(Component.translatable(key + "cooking", Math.round(cook * 100)).withStyle(ChatFormatting.YELLOW));
            else if (dry >= DRIED_OUT) lines.add(Component.translatable(key + "dried_out").withStyle(ChatFormatting.RED));
            else if (dry >= DRY) lines.add(Component.translatable(key + "dry").withStyle(ChatFormatting.YELLOW));
            else if (tender()) lines.add(Component.translatable(key + "tender").withStyle(ChatFormatting.GREEN));
        } else if (melted()) {
            lines.add(Component.translatable(key + "melted").withStyle(ChatFormatting.RED));
        } else if (dry > 0.2F) {
            lines.add(Component.translatable(key + "melting").withStyle(ChatFormatting.YELLOW));
        }
        return lines;
    }
}
