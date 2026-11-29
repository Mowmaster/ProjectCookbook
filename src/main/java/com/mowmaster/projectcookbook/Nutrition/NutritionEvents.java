package com.mowmaster.projectcookbook.Nutrition;

import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Registry.PCAttachments;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Server side of nutrition: counts what players eat, ends days, and applies bonus health and perks. */
@EventBusSubscriber(modid = PCReferences.MODID)
public class NutritionEvents {
    private static final long TICKS_PER_DAY = 24000L;

    /** Anything eaten or drunk with a use animation. getItem() is the stack as it was before eating. */
    @SubscribeEvent
    public static void onFinishUsingItem(LivingEntityUseItemEvent.Finish event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        ItemStack eaten = event.getItem();
        recordMeal(player, eaten, NutritionRules.pointsFor(eaten));
    }

    /** Counts a meal toward the player's diet. Also used for meals eaten off plates, which give their own points. */
    public static void recordMeal(ServerPlayer player, ItemStack eaten, float points) {
        FoodGroups groups = NutritionRules.groupsFor(eaten);
        if (groups == null || points <= 0) return;

        NutritionData data = player.getData(PCAttachments.NUTRITION);
        data.eat(groups, points);
        player.syncData(PCAttachments.NUTRITION);
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;

        NutritionData data = player.getData(PCAttachments.NUTRITION);
        if (player.tickCount % 20 == 0) {
            long day = player.level().getOverworldClockTime() / TICKS_PER_DAY;
            if (data.day() < 0) {
                data.setDay(day);
                player.syncData(PCAttachments.NUTRITION);
            } else if (day > data.day()) {
                // Several days at once (slept, was away): only the day the player was last eating in is judged.
                data.endDay(day);
                player.syncData(PCAttachments.NUTRITION);
            }
            applyModifiers(player, data);
        }

        if (data.perk() == FoodGroup.VEGETABLE && player.tickCount % NutritionRules.GREEN_THUMB_INTERVAL == 0) {
            greenThumb(player);
        }
    }

    /** Keeps the health and perk modifiers matching the data. Transient, so they're re-added after respawn or login. */
    private static void applyModifiers(ServerPlayer player, NutritionData data) {
        double bonusHealth = data.bonusHearts() * 2.0;
        AttributeInstance maxHealth = player.getAttribute(Attributes.MAX_HEALTH);
        if (maxHealth != null) {
            AttributeModifier current = maxHealth.getModifier(NutritionRules.HEALTH_MODIFIER_ID);
            if (bonusHealth <= 0) {
                if (current != null) maxHealth.removeModifier(NutritionRules.HEALTH_MODIFIER_ID);
            } else if (current == null || current.amount() != bonusHealth) {
                maxHealth.addOrUpdateTransientModifier(new AttributeModifier(NutritionRules.HEALTH_MODIFIER_ID, bonusHealth, AttributeModifier.Operation.ADD_VALUE));
            }
            if (player.getHealth() > player.getMaxHealth()) player.setHealth(player.getMaxHealth());
        }

        FoodGroup perk = data.perk();
        for (FoodGroup group : FoodGroup.values()) {
            Holder<Attribute> attribute = NutritionRules.perkAttribute(group);
            if (attribute == null) continue;
            AttributeInstance instance = player.getAttribute(attribute);
            if (instance == null) continue;
            AttributeModifier wanted = group == perk ? NutritionRules.perkModifier(group) : null;
            AttributeModifier current = instance.getModifier(NutritionRules.PERK_MODIFIER_ID);
            if (wanted == null) {
                if (current != null) instance.removeModifier(NutritionRules.PERK_MODIFIER_ID);
            } else if (current == null || current.amount() != wanted.amount()) {
                instance.addOrUpdateTransientModifier(wanted);
            }
        }
    }

    /** Vegetable perk: one random crop near the player gets an extra growth tick. */
    private static void greenThumb(ServerPlayer player) {
        ServerLevel level = (ServerLevel) player.level();
        RandomSource random = player.getRandom();
        int r = NutritionRules.GREEN_THUMB_RADIUS;
        BlockPos center = player.blockPosition();
        // A few tries to land on a crop
        for (int attempt = 0; attempt < 8; attempt++) {
            BlockPos pos = center.offset(random.nextInt(r * 2 + 1) - r, random.nextInt(5) - 2, random.nextInt(r * 2 + 1) - r);
            BlockState state = level.getBlockState(pos);
            if (state.is(BlockTags.CROPS) && state.isRandomlyTicking()) {
                state.randomTick(level, pos, random);
                return;
            }
        }
    }
}
