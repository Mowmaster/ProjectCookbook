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
 * one. Bees are the bee smoker's to read (Apiarist/SmokerItem).
 */
public class GuideToAnimalHusbandryItem extends Item implements IReadableItem, com.mowmaster.projectcookbook.Hud.IToolHud {
    private static final String KEY = "husbandry." + PCReferences.MODID + ".";

    public GuideToAnimalHusbandryItem(Properties properties) {
        super(properties);
    }

    /** Whether a player holds the guide in either hand (MowLib's ReadingSight condition). */
    public static boolean isHeld(Player player) {
        return player.getMainHandItem().is(PCHusbandry.GUIDE_TO_ANIMAL_HUSBANDRY.get()) || player.getOffhandItem().is(PCHusbandry.GUIDE_TO_ANIMAL_HUSBANDRY.get());
    }

    @Override
    public boolean readWhenHeld(ItemStack stack) {
        // Not in compact mode: then nothing of it on the left (not even its tooltip)
        return com.mowmaster.projectcookbook.Hud.ToolHud.paperShown(HUD_KEY);
    }

    @Override
    public @Nullable ReadingPaper read(ItemStack stack, Level level, Player player) {
        if (com.mowmaster.projectcookbook.Hud.ToolHud.compact(player, HUD_KEY)) return null;
        // Bees are read with a bee smoker (each skill has its own tool), not the guide
        // (and turtles with the landing net: Aquaculture)
        Animal animal = lookedAtLivestock(level, player, found -> !(found instanceof net.minecraft.world.entity.animal.bee.Bee)
                && !com.mowmaster.projectcookbook.Aquaculture.AquacultureEvents.isAquaticAnimal(found));
        // Not looking at a farm animal: nothing (how husbandry works is in the cookbook's Tools)
        if (animal == null) return null;
        return ReadingPaper.of(describe(animal));
    }

    /** Everything the paper shows about a farm animal: its care if it's tagged, or how to tag it. */
    public static List<Component> describe(Animal animal) {
        AnimalCare care = HusbandryEvents.care(animal);
        return care == null ? untagged(animal) : animalLines(animal, care);
    }

    /** The farm animal (of those wanted) under the crosshair, within reach and not behind a block (works on both sides). */
    public static @Nullable Animal lookedAtLivestock(Level level, Player player, java.util.function.Predicate<Animal> wanted) {
        double reach = player.entityInteractionRange();
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getViewVector(1.0F).scale(reach));
        HitResult block = level.clip(new ClipContext(eye, end, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
        if (block.getType() != HitResult.Type.MISS) end = block.getLocation();
        AABB area = player.getBoundingBox().expandTowards(end.subtract(eye)).inflate(1.0);
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(player, eye, end, area,
                entity -> entity instanceof Animal found && !entity.isSpectator() && HusbandryEvents.livestock(entity) != null && wanted.test(found), eye.distanceToSqr(end));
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
            boolean bee = animal instanceof net.minecraft.world.entity.animal.bee.Bee;
            boolean freeRange = care.freeRange(bee);
            boolean cramped = care.cramped(bee);
            lines.add(line(freeRange ? "free_range" : cramped ? "guide.cramped" : "roamed", care.roam())
                    .withStyle(freeRange ? ChatFormatting.DARK_GREEN : cramped ? ChatFormatting.GOLD : ChatFormatting.GRAY));
        }

        // Fattening (grown animals that a feed fattens; not bees)
        boolean fattens = FatteningFeed.anyFor(animal.getType());
        if (fattens) lines.add(Component.empty());
        if (!fattens) {
            // Nothing to show
        } else if (animal.isBaby()) {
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
    public static List<Component> howTo() {
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable("item." + PCReferences.MODID + ".guide_to_animal_husbandry").withStyle(ChatFormatting.BOLD));
        lines.add(line("guide.look").withStyle(ChatFormatting.GRAY));
        for (String topic : new String[] {"tag", "daily", "stress", "pasture", "fatten", "genes", "breeds", "kill"}) {
            lines.add(line("guide.how." + topic));
        }
        return lines;
    }

    // ---- Compact HUD (Hud/ToolHud: MowLib's activate key flips this kind of tool between the paper and the top HUD) ----

    public static final String HUD_KEY = "husbandry";

    @Override
    public String hudKey() {
        return HUD_KEY;
    }

    @Override
    public @Nullable List<com.mowmaster.projectcookbook.Hud.HudLine> compact(ItemStack stack, Level level, Player player) {
        Animal animal = lookedAtLivestock(level, player, found -> !(found instanceof net.minecraft.world.entity.animal.bee.Bee)
                && !com.mowmaster.projectcookbook.Aquaculture.AquacultureEvents.isAquaticAnimal(found));
        return animal == null ? null : compactCreature(animal, false);
    }

    /**
     * A farm animal (or fish) in the top HUD: its care, then today's care as icons, faded until done: wheat fed, a brush
     * brushed (seagrass for a fish with plants enough around it), a bed calm, boots roamed far enough; and its fat, an apple
     * a level (golden for 2, enchanted golden for 3; none when lean).
     */
    public static List<com.mowmaster.projectcookbook.Hud.HudLine> compactCreature(Entity creature, boolean fish) {
        AnimalCare care = HusbandryEvents.care(creature);
        if (care == null) return List.of(com.mowmaster.projectcookbook.Hud.HudLine.of(line("guide.untagged").withStyle(ChatFormatting.DARK_GRAY)));
        var icons = com.mowmaster.projectcookbook.Hud.HudLine.builder()
                .text(Component.translatable(KEY + "compact.care", care.care()).withStyle(ChatFormatting.DARK_GREEN))
                .icon(new ItemStack(net.minecraft.world.item.Items.WHEAT), care.fedToday())
                .icon(new ItemStack(fish ? net.minecraft.world.item.Items.SEAGRASS : net.minecraft.world.item.Items.BRUSH), care.brushedToday())
                .icon(new ItemStack(net.minecraft.world.item.Items.BED.red()), care.stress() < AnimalCare.STRESS_UNEASY);
        boolean bee = creature instanceof net.minecraft.world.entity.animal.bee.Bee;
        if (care.hasAnchor()) icons.icon(new ItemStack(net.minecraft.world.item.Items.LEATHER_BOOTS), care.freeRange(bee));
        if (care.fatness() >= 3) icons.icon(new ItemStack(net.minecraft.world.item.Items.ENCHANTED_GOLDEN_APPLE), true);
        else if (care.fatness() == 2) icons.icon(new ItemStack(net.minecraft.world.item.Items.GOLDEN_APPLE), true);
        else if (care.fatness() == 1) icons.icon(new ItemStack(net.minecraft.world.item.Items.APPLE), true);
        return List.of(icons.build());
    }
}
