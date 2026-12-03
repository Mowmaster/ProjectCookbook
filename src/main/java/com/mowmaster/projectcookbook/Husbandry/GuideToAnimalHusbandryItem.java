package com.mowmaster.projectcookbook.Husbandry;

import com.mowmaster.mowlib.reading.IReadableItem;
import com.mowmaster.mowlib.reading.ReadingPaper;
import com.mowmaster.projectcookbook.Butchery.HangingCarcassEntity;
import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Quality.QualityTier;
import com.mowmaster.projectcookbook.Registry.PCHusbandry;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Guide to Animal Husbandry. Held (either hand), it shows MowLib's reading HUD (holding it counts as being able to
 * read, see ProjectCookbook): the paper on the left lists everything about the farm animal being looked at (care,
 * quality, today's feeding, fattening, genetics, breed, stress, pasture), or how husbandry works when not looking at
 * one.
 */
public class GuideToAnimalHusbandryItem extends Item implements IReadableItem {
    private static final String KEY = "husbandry." + PCReferences.MODID + ".";

    public GuideToAnimalHusbandryItem(Properties properties) {
        super(properties);
    }

    /** Whether a player holds the guide in either hand (MowLib's ReadingSight condition). */
    public static boolean isHeld(Player player) {
        return player.getMainHandItem().is(PCHusbandry.GUIDE_TO_ANIMAL_HUSBANDRY.get()) || player.getOffhandItem().is(PCHusbandry.GUIDE_TO_ANIMAL_HUSBANDRY.get());
    }

    @Override
    public @Nullable ReadingPaper read(ItemStack stack, Level level, Player player) {
        Animal animal = lookedAtLivestock(level, player);
        if (animal == null) return ReadingPaper.of(howTo());
        AnimalCare care = HusbandryEvents.care(animal);
        return ReadingPaper.of(care == null ? untagged(animal) : animalLines(animal, care));
    }

    /** The farm animal under the crosshair, within reach and not behind a block (works on both sides). */
    private static @Nullable Animal lookedAtLivestock(Level level, Player player) {
        double reach = player.entityInteractionRange();
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getViewVector(1.0F).scale(reach));
        HitResult block = level.clip(new ClipContext(eye, end, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
        if (block.getType() != HitResult.Type.MISS) end = block.getLocation();
        AABB area = player.getBoundingBox().expandTowards(end.subtract(eye)).inflate(1.0);
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(player, eye, end, area,
                entity -> entity instanceof Animal && !entity.isSpectator() && HusbandryEvents.livestock(entity) != null, eye.distanceToSqr(end));
        Entity entity = hit != null ? hit.getEntity() : null;
        return entity instanceof Animal animal ? animal : null;
    }

    private static MutableComponent line(String key, Object... args) {
        return Component.translatable(KEY + key, args);
    }

    private static List<Component> untagged(Animal animal) {
        return List.of(
                animal.getName().copy().withStyle(ChatFormatting.BOLD),
                line("guide.untagged").withStyle(ChatFormatting.DARK_GRAY),
                line("guide.untagged_how").withStyle(ChatFormatting.GRAY));
    }

    /** Everything about a tagged animal, a topic per line. */
    private static List<Component> animalLines(Animal animal, AnimalCare care) {
        AnimalTrait trait = HusbandryEvents.trait(animal);
        List<Component> lines = new ArrayList<>();
        lines.add(animal.getName().copy().withStyle(ChatFormatting.BOLD));

        // Care and quality
        lines.add(line("guide.care", care.care()).append("  ").append(QualityTier.describe(care.qualityLevel())));
        if (care.lastChange() != 0) {
            lines.add(line("yesterday", (care.lastChange() > 0 ? "+" : "") + care.lastChange())
                    .withStyle(care.lastChange() > 0 ? ChatFormatting.DARK_GREEN : ChatFormatting.RED));
        }

        // Perfect days and free passes
        lines.add(line("guide.perfect_days", care.perfectDays(), AnimalCare.DAYS_PER_PASS - care.perfectDays() % AnimalCare.DAYS_PER_PASS).withStyle(ChatFormatting.GRAY));
        if (care.passes() > 0) lines.add(line("guide.passes", care.passes()).withStyle(ChatFormatting.DARK_AQUA));
        if (care.passUsed()) lines.add(line("guide.pass_used").withStyle(ChatFormatting.DARK_AQUA));

        // Today
        lines.add(Component.empty());
        lines.add(line("guide.today").withStyle(ChatFormatting.UNDERLINE));
        lines.add(line(care.fedToday() ? "fed" : "hungry").withStyle(care.fedToday() ? ChatFormatting.DARK_GREEN : ChatFormatting.RED));
        lines.add(line(care.brushedToday() ? "brushed" : "not_brushed").withStyle(care.brushedToday() ? ChatFormatting.DARK_GREEN : ChatFormatting.GRAY));
        lines.add(stressLine(care));
        if (care.hurtToday()) lines.add(line("guide.hurt", AnimalCare.HURT).withStyle(ChatFormatting.RED));
        if (animal.isBaby() && care.care() >= AnimalCare.MAX && care.growthBoostLeft() > 0) {
            int seconds = care.growthBoostLeft() / 20;
            lines.add(line("guide.growing_fast", String.format("%d:%02d", seconds / 60, seconds % 60)).withStyle(ChatFormatting.DARK_GREEN));
        }
        if (care.crowded()) lines.add(line("crowded").withStyle(ChatFormatting.GOLD));
        if (care.exposed() && trait != AnimalTrait.HARDY) lines.add(line("exposed").withStyle(ChatFormatting.GOLD));
        if (care.threatened()) lines.add(line("threatened").withStyle(ChatFormatting.GOLD));
        if (care.hasAnchor()) {
            boolean freeRange = care.roam() >= AnimalCare.FREE_RANGE_ROAM;
            boolean cramped = care.roam() < AnimalCare.CRAMPED_ROAM;
            lines.add(line(freeRange ? "free_range" : cramped ? "guide.cramped" : "roamed", care.roam())
                    .withStyle(freeRange ? ChatFormatting.DARK_GREEN : cramped ? ChatFormatting.GOLD : ChatFormatting.GRAY));
        }

        // Fattening (grown animals)
        lines.add(Component.empty());
        if (animal.isBaby()) {
            lines.add(line("guide.too_young").withStyle(ChatFormatting.GRAY));
        } else {
            lines.add(line("fatness", HangingCarcassEntity.fatnessDots(care.fatness())).withStyle(ChatFormatting.GOLD));
            if (care.fatness() >= AnimalCare.MAX_FATNESS) {
                lines.add(line("guide.fully_fattened").withStyle(ChatFormatting.GRAY));
            } else if (care.care() < AnimalCare.FATTEN_MIN_CARE) {
                lines.add(line("guide.fatten_needs_care", AnimalCare.FATTEN_MIN_CARE).withStyle(ChatFormatting.GRAY));
            } else {
                int days = care.fatteningStreak() + (care.fattenedToday() ? 1 : 0);
                lines.add(line("guide.fattening_days", days, AnimalCare.fattenDays(trait))
                        .withStyle(care.fattenedToday() ? ChatFormatting.DARK_GREEN : ChatFormatting.GRAY));
            }
        }

        // Breeding
        lines.add(Component.empty());
        if (care.genetics() != AnimalCare.GENES_UNSET) {
            int bonus = care.geneticsBonus();
            MutableComponent genes = line("genes", care.genetics());
            if (bonus != 0) genes.append(" (" + (bonus > 0 ? "+" : "") + bonus + "★)");
            lines.add(genes.withStyle(bonus > 0 ? ChatFormatting.DARK_AQUA : bonus < 0 ? ChatFormatting.RED : ChatFormatting.GRAY));
        }
        lines.add(line(care.lineage().isEmpty() ? "guide.wild_born" : "guide.farm_bred").withStyle(ChatFormatting.GRAY));
        if (trait != AnimalTrait.NONE) {
            lines.add(trait.displayName().copy().withStyle(ChatFormatting.DARK_PURPLE)
                    .append(Component.literal(": ").append(line("guide.trait." + trait.name().toLowerCase())).withStyle(ChatFormatting.GRAY)));
        }
        return lines;
    }

    private static Component stressLine(AnimalCare care) {
        if (care.stress() >= AnimalCare.STRESS_HIGH) return line("stressed").withStyle(ChatFormatting.RED);
        if (care.stress() >= AnimalCare.STRESS_UNEASY) return line("uneasy").withStyle(ChatFormatting.GOLD);
        if (care.stress() > 0) return line("guide.a_little_stressed").withStyle(ChatFormatting.GRAY);
        return line("guide.calm").withStyle(ChatFormatting.DARK_GREEN);
    }

    /** Not looking at a farm animal: how husbandry works. */
    private static List<Component> howTo() {
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable("item." + PCReferences.MODID + ".guide_to_animal_husbandry").withStyle(ChatFormatting.BOLD));
        lines.add(line("guide.look").withStyle(ChatFormatting.GRAY));
        for (String topic : new String[] {"tag", "daily", "stress", "pasture", "fatten", "genes", "breeds", "kill"}) {
            lines.add(line("guide.how." + topic));
        }
        return lines;
    }
}
