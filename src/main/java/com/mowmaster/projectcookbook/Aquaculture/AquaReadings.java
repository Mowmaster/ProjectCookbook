package com.mowmaster.projectcookbook.Aquaculture;

import com.mowmaster.projectcookbook.Butchery.HangingCarcassEntity;
import com.mowmaster.projectcookbook.Husbandry.AnimalCare;
import com.mowmaster.projectcookbook.Husbandry.HusbandryEvents;
import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Quality.QualityTier;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.animal.fish.AbstractFish;

import java.util.ArrayList;
import java.util.List;

/** What the landing net shows about a fish (its care, today, fattening, genes), or how aquaculture works. */
public final class AquaReadings {
    private AquaReadings() {}

    private static final String KEY = "aquaculture." + PCReferences.MODID + ".";
    private static final String HKEY = "husbandry." + PCReferences.MODID + ".";

    private static MutableComponent line(String key, Object... args) {
        return Component.translatable(KEY + key, args);
    }

    private static MutableComponent hline(String key, Object... args) {
        return Component.translatable(HKEY + key, args);
    }

    public static List<Component> fish(net.minecraft.world.entity.Mob fish) {
        List<Component> lines = new ArrayList<>();
        lines.add(fish.getName().copy().withStyle(ChatFormatting.BOLD));
        AnimalCare care = HusbandryEvents.care(fish);
        if (care == null) {
            lines.add(hline("guide.untagged").withStyle(ChatFormatting.DARK_GRAY));
            lines.add(line("untagged_how").withStyle(ChatFormatting.GRAY));
            return lines;
        }
        lines.add(hline("guide.care", care.care()).append("  ").append(QualityTier.describe(care.qualityLevel())));
        if (care.lastChange() != 0) {
            lines.add(hline("yesterday", (care.lastChange() > 0 ? "+" : "") + care.lastChange())
                    .withStyle(care.lastChange() > 0 ? ChatFormatting.DARK_GREEN : ChatFormatting.RED));
        }
        lines.add(hline("guide.perfect_days", care.perfectDays(), AnimalCare.DAYS_PER_PASS - care.perfectDays() % AnimalCare.DAYS_PER_PASS).withStyle(ChatFormatting.GRAY));
        if (care.passes() > 0) lines.add(hline("guide.passes", care.passes()).withStyle(ChatFormatting.DARK_AQUA));

        lines.add(Component.empty());
        lines.add(hline("guide.today").withStyle(ChatFormatting.UNDERLINE));
        lines.add(line(care.fedToday() ? "fed" : "hungry").withStyle(care.fedToday() ? ChatFormatting.DARK_GREEN : ChatFormatting.RED));
        int plants = AquacultureEvents.plantsAround(fish.level(), fish.blockPosition());
        lines.add(line(care.brushedToday() ? "plants_happy" : "plants", plants, AquacultureEvents.PLANTS_HAPPY)
                .withStyle(care.brushedToday() ? ChatFormatting.DARK_GREEN : ChatFormatting.GRAY));
        if (care.stress() >= AnimalCare.STRESS_HIGH) lines.add(hline("stressed").withStyle(ChatFormatting.RED));
        else if (care.stress() >= AnimalCare.STRESS_UNEASY) lines.add(hline("uneasy").withStyle(ChatFormatting.GOLD));
        else lines.add(hline("guide.calm").withStyle(ChatFormatting.DARK_GREEN));
        if (care.hurtToday()) lines.add(hline("guide.hurt", AnimalCare.HURT).withStyle(ChatFormatting.RED));
        if (care.crowded()) lines.add(hline("crowded").withStyle(ChatFormatting.GOLD));
        if (care.exposed()) lines.add(line("out_of_water").withStyle(ChatFormatting.RED));
        if (care.threatened()) lines.add(line("threatened").withStyle(ChatFormatting.GOLD));
        if (care.hasAnchor()) {
            boolean freeRange = care.freeRange(false), cramped = care.cramped(false);
            lines.add(line(freeRange ? "swam_far" : cramped ? "cramped" : "swam", care.roam())
                    .withStyle(freeRange ? ChatFormatting.DARK_GREEN : cramped ? ChatFormatting.GOLD : ChatFormatting.GRAY));
        }

        // Growing up, or fattening
        FishLife life = AquacultureEvents.life(fish);
        lines.add(Component.empty());
        if (AquacultureEvents.isYoung(fish)) {
            int seconds = fish instanceof net.minecraft.world.entity.AgeableMob ageable ? -ageable.getAge() / 20 : life.growLeft() / 20;
            lines.add(line("young", String.format("%d:%02d", seconds / 60, seconds % 60)).withStyle(ChatFormatting.DARK_GREEN));
        } else {
            lines.add(hline("fatness", HangingCarcassEntity.fatnessDots(care.fatness())).withStyle(ChatFormatting.GOLD));
            if (care.fatness() >= AnimalCare.MAX_FATNESS) lines.add(hline("guide.fully_fattened").withStyle(ChatFormatting.GRAY));
            else if (care.care() < AnimalCare.FATTEN_MIN_CARE) lines.add(hline("guide.fatten_needs_care", AnimalCare.FATTEN_MIN_CARE).withStyle(ChatFormatting.GRAY));
            else lines.add(hline("guide.fattening_days", care.fatteningStreak() + (care.fattenedToday() ? 1 : 0), AnimalCare.FATTEN_DAYS)
                    .withStyle(care.fattenedToday() ? ChatFormatting.DARK_GREEN : ChatFormatting.GRAY));
        }

        // Breeding
        lines.add(Component.empty());
        if (life.inLove()) lines.add(line("ready_to_spawn").withStyle(ChatFormatting.LIGHT_PURPLE));
        else if (life.cooldownLeft() > 0) lines.add(line("spawned", life.cooldownLeft() / 20).withStyle(ChatFormatting.GRAY));
        else if (!AquacultureEvents.isYoung(fish)) lines.add(care.care() >= AquacultureEvents.BREED_MIN_CARE
                ? line("can_spawn").withStyle(ChatFormatting.GRAY)
                : line("spawn_needs_care", AquacultureEvents.BREED_MIN_CARE).withStyle(ChatFormatting.GRAY));
        var pattern = fish.get(net.minecraft.core.component.DataComponents.TROPICAL_FISH_PATTERN);
        var base = fish.get(net.minecraft.core.component.DataComponents.TROPICAL_FISH_BASE_COLOR);
        var color = fish.get(net.minecraft.core.component.DataComponents.TROPICAL_FISH_PATTERN_COLOR);
        if (pattern != null && base != null && color != null) {
            lines.add(line("pattern", Component.translatable("entity.minecraft.tropical_fish.type." + pattern.getSerializedName()),
                    Component.translatable("color.minecraft." + base.getName()), Component.translatable("color.minecraft." + color.getName())).withStyle(ChatFormatting.DARK_AQUA));
        }
        var trait = HusbandryEvents.trait(fish);
        if (trait != com.mowmaster.projectcookbook.Husbandry.AnimalTrait.NONE) {
            lines.add(trait.displayName().copy().withStyle(ChatFormatting.DARK_PURPLE)
                    .append(Component.literal(": ").append(line("trait." + trait.name().toLowerCase())).withStyle(ChatFormatting.GRAY)));
        }
        lines.add(hline(care.lineage().isEmpty() ? "guide.wild_born" : "guide.farm_bred").withStyle(ChatFormatting.GRAY));

        if (care.genetics() != AnimalCare.GENES_UNSET) {
            int bonus = care.geneticsBonus();
            MutableComponent genes = hline("genes", care.genetics());
            if (bonus != 0) genes.append(" (" + (bonus > 0 ? "+" : "") + bonus + "★)");
            lines.add(genes.withStyle(bonus > 0 ? ChatFormatting.DARK_AQUA : bonus < 0 ? ChatFormatting.RED : ChatFormatting.GRAY));
        }
        return lines;
    }

    public static List<Component> howTo() {
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable("item." + PCReferences.MODID + ".landing_net").withStyle(ChatFormatting.BOLD));
        lines.add(line("look").withStyle(ChatFormatting.GRAY));
        for (String topic : new String[] {"tag", "feed", "plants", "aquaponics", "stress", "nets", "breed", "tropical", "net", "butcher", "turtles", "creatures", "sharks", "fishing"}) {
            lines.add(line("how." + topic));
        }
        return lines;
    }
}
