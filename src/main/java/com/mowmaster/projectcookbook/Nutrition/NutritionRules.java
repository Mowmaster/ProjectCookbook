package com.mowmaster.projectcookbook.Nutrition;

import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Registry.PCDataMaps;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * The numbers behind the nutrition system, shared by the server (scoring days) and the client (the nutrition screen).
 *
 * Every food adds nutrition points to its food groups for the current day. A diet is judged on the last
 * WINDOW_DAYS days (today included): each main group must make up at least half its target share, and sugar
 * must stay under its limit. Each balanced day adds bonus health; unbalanced days take it away twice as fast.
 * Eating a balanced diet that leans heavily on one group ("bulking") also gives that group's perk.
 */
public final class NutritionRules {
    private NutritionRules() {}

    /** Days the diet is judged over, today included. */
    public static final int WINDOW_DAYS = 3;
    /** Points a day needs before it's judged at all; days with less (asleep, away) leave the bonus alone. */
    public static final float MIN_POINTS_PER_DAY = 10.0F;
    /** A group counts as eaten enough at this fraction of its target share. */
    public static final float MIN_SHARE_OF_TARGET = 0.5F;
    /** Sugar may be up to this share of the diet. */
    public static final float MAX_SUGAR_SHARE = 0.15F;
    /** A group at this multiple of its target share, in a balanced diet, gives its perk. */
    public static final float BULK_SHARE_OF_TARGET = 1.5F;

    /** Balanced days needed per bonus heart. Unbalanced days remove it in half the time. */
    public static final int DAYS_PER_HEART = 3;
    public static final int MAX_BONUS_HEARTS = 10;
    /** Progress counts half-days, so losing a heart can take half as long as earning it. */
    public static final int PROGRESS_PER_BALANCED_DAY = 2;
    public static final int PROGRESS_PER_UNBALANCED_DAY = -4;
    public static final int PROGRESS_PER_HEART = DAYS_PER_HEART * PROGRESS_PER_BALANCED_DAY;
    public static final int MAX_PROGRESS = MAX_BONUS_HEARTS * PROGRESS_PER_HEART;

    /** Points for a food-group item with no food value (milk bucket). */
    public static final float DRINK_POINTS = 4.0F;

    public static final Identifier HEALTH_MODIFIER_ID = Identifier.fromNamespaceAndPath(PCReferences.MODID, "nutrition_health");
    public static final Identifier PERK_MODIFIER_ID = Identifier.fromNamespaceAndPath(PCReferences.MODID, "nutrition_perk");

    /** Target share of the diet for each group, in FoodGroup order. Sugar's is what the graph shows; its real rule is the limit. */
    public static float targetShare(FoodGroup group) {
        return switch (group) {
            case GRAIN -> 0.25F;
            case PROTEIN -> 0.25F;
            case VEGETABLE -> 0.20F;
            case FRUIT -> 0.15F;
            case DAIRY -> 0.10F;
            case SUGAR -> 0.05F;
        };
    }

    public static float minShare(FoodGroup group) {
        return group == FoodGroup.SUGAR ? 0.0F : targetShare(group) * MIN_SHARE_OF_TARGET;
    }

    public static boolean isLimitGroup(FoodGroup group) {
        return group == FoodGroup.SUGAR;
    }

    /** Nutrition points one item adds: its hunger value, or DRINK_POINTS for drinks like milk. Zero for non-food items. */
    public static float pointsFor(ItemStack stack) {
        FoodGroups groups = groupsFor(stack);
        if (groups == null || groups.values().isEmpty()) return 0.0F;
        FoodProperties food = stack.get(DataComponents.FOOD);
        return food != null ? food.nutrition() : DRINK_POINTS;
    }

    public static @Nullable FoodGroups groupsFor(ItemStack stack) {
        return stack.isEmpty() ? null : stack.typeHolder().getData(PCDataMaps.FOOD_GROUPS);
    }

    // ---- Judging a diet ----

    public static float total(float[] points) {
        float sum = 0;
        for (float p : points) sum += p;
        return sum;
    }

    public static float share(float[] points, FoodGroup group) {
        float total = total(points);
        return total <= 0 ? 0 : points[group.ordinal()] / total;
    }

    public static boolean isGroupOk(float[] points, FoodGroup group) {
        float share = share(points, group);
        return isLimitGroup(group) ? share <= MAX_SUGAR_SHARE : share >= minShare(group);
    }

    public static boolean isBalanced(float[] points) {
        if (total(points) <= 0) return false;
        for (FoodGroup group : FoodGroup.values()) {
            if (!isGroupOk(points, group)) return false;
        }
        return true;
    }

    /** The group being bulked in a balanced diet (the one furthest over its target), or null. Sugar never counts. */
    public static @Nullable FoodGroup bulkGroup(float[] points) {
        if (!isBalanced(points)) return null;
        FoodGroup best = null;
        float bestRatio = BULK_SHARE_OF_TARGET;
        for (FoodGroup group : FoodGroup.values()) {
            if (isLimitGroup(group)) continue;
            float ratio = share(points, group) / targetShare(group);
            if (ratio >= bestRatio) {
                best = group;
                bestRatio = ratio;
            }
        }
        return best;
    }

    // ---- Perks ----

    /** The attribute a group's perk raises, or null for perks that aren't attributes (vegetable: green thumb) and sugar. */
    public static @Nullable Holder<Attribute> perkAttribute(FoodGroup group) {
        return switch (group) {
            case GRAIN -> Attributes.BLOCK_BREAK_SPEED;
            case PROTEIN -> Attributes.ATTACK_DAMAGE;
            case FRUIT -> Attributes.MOVEMENT_SPEED;
            case DAIRY -> Attributes.ARMOR_TOUGHNESS;
            case VEGETABLE, SUGAR -> null;
        };
    }

    public static @Nullable AttributeModifier perkModifier(FoodGroup group) {
        return switch (group) {
            case GRAIN -> new AttributeModifier(PERK_MODIFIER_ID, 0.10, AttributeModifier.Operation.ADD_MULTIPLIED_BASE); // +10% mining speed
            case PROTEIN -> new AttributeModifier(PERK_MODIFIER_ID, 1.0, AttributeModifier.Operation.ADD_VALUE);         // +1 attack damage
            case FRUIT -> new AttributeModifier(PERK_MODIFIER_ID, 0.05, AttributeModifier.Operation.ADD_MULTIPLIED_BASE); // +5% speed
            case DAIRY -> new AttributeModifier(PERK_MODIFIER_ID, 2.0, AttributeModifier.Operation.ADD_VALUE);           // +2 armor toughness
            case VEGETABLE, SUGAR -> null;
        };
    }

    /** Green thumb: every this many ticks, one crop near the player gets an extra growth tick. */
    public static final int GREEN_THUMB_INTERVAL = 40;
    public static final int GREEN_THUMB_RADIUS = 6;

    public static Component perkName(FoodGroup group) {
        return Component.translatable("nutrition." + PCReferences.MODID + ".perk." + group.getSerializedName());
    }

    public static Component perkDescription(FoodGroup group) {
        return Component.translatable("nutrition." + PCReferences.MODID + ".perk." + group.getSerializedName() + ".desc");
    }
}
