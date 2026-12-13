package com.mowmaster.projectcookbook.Fermenting;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.mowmaster.projectcookbook.Items.FirstDraftItemRegistry;
import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Quality.QualityHelper;
import com.mowmaster.projectcookbook.Quality.QualityTier;
import com.mowmaster.projectcookbook.Registry.PCBrewing;
import com.mowmaster.projectcookbook.Registry.PCFermenting;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Grain fermenting in a fermenting or clay jar (stage GRAIN):
 * <ul>
 * <li>Kvass (Russia): bread in a jar of plain water (BREAD_PER_BUCKET a bucket) and sugar or honey (one a bucket).
 *     Bottles of it once it's done.</li>
 * <li>Boza (the Balkans, Turkey): crushed grain in plain water (GRAIN_PER_BUCKET a bucket) and sugar or honey. Thick:
 *     bowls of it.</li>
 * <li>Tarhana (Turkey): flour in an empty jar (up to MAX_FLOUR) and a bowl of yogurt for every FLOUR_PER_YOGURT. Taken
 *     out by hand as dough (one for every two flour), to dry on a curing rack and cook into soup.</li>
 * </ul>
 * It starts once it has all it needs. A sourdough starter added before then makes it quicker and a star better.
 */
public final class GrainBatch {
    public static final int SERVING = 250;
    public static final int BUCKET = 1000;
    public static final int BREAD_PER_BUCKET = 2;
    public static final int GRAIN_PER_BUCKET = 3;
    public static final int MAX_FLOUR = 16;
    public static final int FLOUR_PER_YOGURT = 4;
    public static final float DAYS = 3.0F;
    public static final float STARTER_DAYS = 2.0F;
    private static final float TICKS_PER_DAY = 24000.0F;

    public enum Kind implements StringRepresentable {
        KVASS("kvass", 0x8A5A2A), BOZA("boza", 0xD9C08A), TARHANA("tarhana", 0xE6C27A);

        public static final Codec<Kind> CODEC = StringRepresentable.fromEnum(Kind::values);
        private final String name;
        private final int color;

        Kind(String name, int color) {
            this.name = name;
            this.color = color;
        }

        @Override
        public String getSerializedName() {
            return name;
        }

        public Component displayName() {
            return Component.translatable("grain." + PCReferences.MODID + "." + name);
        }
    }

    public static final Codec<GrainBatch> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Kind.CODEC.fieldOf("kind").forGetter(b -> b.kind),
            Codec.INT.optionalFieldOf("water", 0).forGetter(b -> b.water),
            Codec.INT.optionalFieldOf("grain", 0).forGetter(b -> b.grain),
            Codec.INT.optionalFieldOf("helper", 0).forGetter(b -> b.helper),
            Codec.INT.optionalFieldOf("quality_sum", 0).forGetter(b -> b.qualitySum),
            Codec.INT.optionalFieldOf("quality_count", 0).forGetter(b -> b.qualityCount),
            Codec.BOOL.optionalFieldOf("starter", false).forGetter(b -> b.starter),
            Codec.LONG.optionalFieldOf("started_at", -1L).forGetter(b -> b.startedAt),
            Codec.INT.optionalFieldOf("taken", 0).forGetter(b -> b.taken)
    ).apply(instance, GrainBatch::new));

    private final Kind kind;
    private final int water;
    /** Bread, crushed grain or flour in it. */
    private int grain;
    /** Sugar or honey (kvass, boza), or yogurt (tarhana). */
    private int helper;
    private int qualitySum;
    private int qualityCount;
    private boolean starter;
    private long startedAt;
    /** Servings, or dough, taken out. */
    private int taken;

    private GrainBatch(Kind kind, int water, int grain, int helper, int qualitySum, int qualityCount, boolean starter, long startedAt, int taken) {
        this.kind = kind;
        this.water = water;
        this.grain = grain;
        this.helper = helper;
        this.qualitySum = qualitySum;
        this.qualityCount = qualityCount;
        this.starter = starter;
        this.startedAt = startedAt;
        this.taken = taken;
    }

    public static GrainBatch start(Kind kind, int water) {
        return new GrainBatch(kind, water, 0, 0, 0, 0, false, -1L, 0);
    }

    // ---- What goes in ----

    /** What starts which: bread or crushed grain into plain water, flour into an empty jar (null if neither). */
    public static @Nullable Kind kindFor(ItemStack stack, boolean plainWater) {
        if (plainWater && (stack.is(Items.BREAD) || stack.is(FirstDraftItemRegistry.FIRSTDRAFT_BREAD_SOURDOUGH.get()))) return Kind.KVASS;
        if (plainWater && stack.is(PCBrewing.CRUSHED_GRAIN.get())) return Kind.BOZA;
        if (!plainWater && stack.is(FirstDraftItemRegistry.FIRSTDRAFT_FLOUR_WHEAT_WHOLE.get())) return Kind.TARHANA;
        return null;
    }

    public static boolean isSugar(ItemStack stack) {
        return stack.is(Items.SUGAR) || stack.is(Items.HONEY_BOTTLE);
    }

    public static boolean isYogurt(ItemStack stack) {
        return stack.is(com.mowmaster.projectcookbook.Registry.PCDairy.YOGURT.get());
    }

    public static boolean isStarter(ItemStack stack) {
        return stack.is(FirstDraftItemRegistry.FIRSTDRAFT_YEAST_PRIMITIVE.get()) || stack.is(FirstDraftItemRegistry.FIRSTDRAFT_TOOL_YEAST_PRIMITIVE.get());
    }

    public Kind kind() {
        return kind;
    }

    public boolean started() {
        return startedAt >= 0;
    }

    /** Bread, crushed grain or flour it takes in all. */
    public int grainNeeded() {
        return switch (kind) {
            case KVASS -> water / BUCKET * BREAD_PER_BUCKET;
            case BOZA -> water / BUCKET * GRAIN_PER_BUCKET;
            case TARHANA -> MAX_FLOUR;
        };
    }

    /** Sugar (or yogurt) it takes: one a bucket (a yogurt for every 4 flour). */
    public int helperNeeded() {
        return kind == Kind.TARHANA ? (grain + FLOUR_PER_YOGURT - 1) / FLOUR_PER_YOGURT : water / BUCKET;
    }

    public boolean canAddGrain(ItemStack stack) {
        return !started() && kindFor(stack, kind != Kind.TARHANA) == kind && grain < grainNeeded();
    }

    public void addGrain(int quality, long now) {
        grain++;
        qualitySum += quality;
        qualityCount++;
        tryStart(now);
    }

    public boolean canAddHelper(ItemStack stack) {
        if (started() || grain <= 0) return false;
        return kind == Kind.TARHANA ? isYogurt(stack) : isSugar(stack);
    }

    /** Sugar or yogurt: once there's grain and enough of it, it starts. (Kvass and boza need their full grain first.) */
    public void addHelper(int quality, long now) {
        helper++;
        qualitySum += quality;
        qualityCount++;
        tryStart(now);
    }

    /** Starts it once it has what it needs: kvass and boza their full grain and sugar; tarhana some flour and its yogurt. */
    private void tryStart(long now) {
        if (started() || helper <= 0) return;
        boolean enoughGrain = kind == Kind.TARHANA ? grain >= 2 : grain >= grainNeeded();
        if (enoughGrain && helper >= helperNeeded()) startedAt = now;
    }

    public boolean canAddStarter() {
        return !started() && !starter;
    }

    public void addStarter() {
        starter = true;
    }

    // ---- How it's going ----

    public float days() {
        return starter ? STARTER_DAYS : DAYS;
    }

    public float daysFermenting(long now) {
        return started() ? Math.max(0.0F, (now - startedAt) / TICKS_PER_DAY) : 0.0F;
    }

    public boolean isDone(long now) {
        return started() && daysFermenting(now) >= days();
    }

    public int quality() {
        int base = qualityCount > 0 ? Math.round((float) qualitySum / qualityCount) : 0;
        return QualityTier.clampLevel(base + (starter ? 1 : 0));
    }

    /** Servings (kvass, boza) or dough (tarhana) it makes in all. */
    public int servings() {
        return kind == Kind.TARHANA ? grain / 2 : water / SERVING;
    }

    public int volume() {
        if (kind == Kind.TARHANA) return Math.max(0, grain - taken * 2) * 125;
        return Math.max(0, water - taken * SERVING);
    }

    public int color() {
        return kind.color;
    }

    // ---- Taking from it ----

    /** What it's taken out with: a glass bottle (kvass), a bowl (boza), or a left-click (tarhana dough). */
    public boolean canTake(ItemStack container, long now) {
        if (!isDone(now) || taken >= servings()) return false;
        return switch (kind) {
            case KVASS -> container.is(Items.GLASS_BOTTLE);
            case BOZA -> container.is(Items.BOWL);
            case TARHANA -> container.isEmpty();
        };
    }

    public ItemStack take() {
        taken++;
        ItemStack out = new ItemStack(switch (kind) {
            case KVASS -> PCFermenting.KVASS.get();
            case BOZA -> PCFermenting.BOZA.get();
            case TARHANA -> PCFermenting.TARHANA_DOUGH.get();
        });
        return com.mowmaster.projectcookbook.Food.Prepared.mark(QualityHelper.withLevel(out, quality()));
    }

    public boolean finished() {
        return started() && taken >= servings();
    }

    // ---- The hydrometer's reading ----

    public List<Component> readings(long now) {
        String key = "grain." + PCReferences.MODID + ".";
        List<Component> lines = new ArrayList<>();
        lines.add(kind.displayName().copy().withStyle(ChatFormatting.GOLD));
        if (!started()) {
            if (kind == Kind.TARHANA) {
                lines.add(Component.translatable(key + "flour", grain, MAX_FLOUR).withStyle(ChatFormatting.GRAY));
                lines.add(Component.translatable(key + "needs_yogurt", Math.max(0, helperNeeded() - helper)).withStyle(ChatFormatting.YELLOW));
            } else {
                lines.add(Component.translatable(key + (kind == Kind.KVASS ? "bread" : "grain"), grain, grainNeeded()).withStyle(ChatFormatting.GRAY));
                lines.add(Component.translatable(key + "needs_sugar", Math.max(0, helperNeeded() - helper)).withStyle(ChatFormatting.YELLOW));
            }
            if (!starter) lines.add(Component.translatable(key + "starter_hint").withStyle(ChatFormatting.DARK_GRAY));
        } else if (!isDone(now)) {
            lines.add(Component.translatable(key + "fermenting", String.format("%.1f", daysFermenting(now)), String.format("%.0f", days())).withStyle(ChatFormatting.YELLOW));
        } else {
            lines.add(Component.translatable(key + "ready_" + kind.getSerializedName(), servings() - taken).withStyle(ChatFormatting.GREEN));
        }
        lines.add(QualityTier.describe(quality()));
        return lines;
    }
}
