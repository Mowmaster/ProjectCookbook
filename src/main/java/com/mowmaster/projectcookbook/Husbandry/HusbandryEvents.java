package com.mowmaster.projectcookbook.Husbandry;

import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Quality.QualityHelper;
import com.mowmaster.projectcookbook.Registry.PCAttachments;
import com.mowmaster.projectcookbook.Registry.PCDataComponents;
import com.mowmaster.projectcookbook.Registry.PCDataMaps;
import com.mowmaster.projectcookbook.Registry.PCHusbandry;
import com.mowmaster.projectcookbook.Skills.Skill;
import com.mowmaster.projectcookbook.Skills.Skills;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.animal.cow.MushroomCow;
import net.minecraft.world.entity.animal.fox.Fox;
import net.minecraft.world.entity.animal.rabbit.Rabbit;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.BeehiveBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.entity.BeehiveBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.BabyEntitySpawnEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import org.jspecify.annotations.Nullable;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;

/**
 * Husbandry: tracks farm animals' care (AnimalCare: feeding, brushing, stress, pasture, fattening, genetics, checked
 * daily) and gives their products a quality from it: milk from cows and goats, eggs, and (ButcheryEvents) carcasses.
 * Also honey, whose quality comes from the variety of flowers around the hive.
 *
 * Only tagged animals (an Animal Tag used on them, or born to two tagged parents) are looked after; the rest are
 * left as vanilla has them.
 */
@EventBusSubscriber(modid = PCReferences.MODID)
public class HusbandryEvents {
    private static final long TICKS_PER_DAY = 24000L;
    private static final int CHECK_INTERVAL = 100;
    private static final int FLOWER_RADIUS = 5;
    /** Monsters and predators this close stress an animal; within CLOSE_THREAT they do even out of sight. */
    private static final double THREAT_RADIUS = 12.0;
    private static final double CLOSE_THREAT = 5.0;
    private static final int EXPOSED_STRESS = 1;
    private static final int STORM_STRESS = 2;
    private static final int THREAT_STRESS = 2;
    private static final int HURT_STRESS = 5;
    /** Hits more than this far apart (ticks) aren't the same fight. */
    private static final int HIT_MEMORY = 600;

    // Genetics at birth
    private static final int CLOSE_INBRED = -20;
    private static final int DISTANT_INBRED = -8;
    private static final int UNRELATED = 2;
    private static final int CROSSBRED = 8;
    private static final int GENE_DRIFT = 3;

    /** Hits a mob has taken in its current fight, and when the last one was (server only; not saved). */
    private static final Map<LivingEntity, int[]> HITS = new WeakHashMap<>();

    public static @Nullable LivestockData livestock(Entity entity) {
        return entity.getType().builtInRegistryHolder().getData(PCDataMaps.LIVESTOCK);
    }

    /**
     * An animal's breed, for crossbreeding and traits: its vanilla variant (cows, pigs, chickens: temperate, warm or
     * cold; rabbits; mooshrooms) or a sheep's colour. Null for animals without one.
     */
    public static @Nullable String variant(Entity animal) {
        Holder<?> holder = animal.get(DataComponents.COW_VARIANT);
        if (holder == null) holder = animal.get(DataComponents.PIG_VARIANT);
        if (holder == null) holder = animal.get(DataComponents.CHICKEN_VARIANT);
        if (holder != null) return holder.getRegisteredName();
        Rabbit.Variant rabbit = animal.get(DataComponents.RABBIT_VARIANT);
        if (rabbit != null) return rabbit.getSerializedName();
        MushroomCow.Variant mooshroom = animal.get(DataComponents.MOOSHROOM_VARIANT);
        if (mooshroom != null) return mooshroom.getSerializedName();
        DyeColor sheep = animal.get(DataComponents.SHEEP_COLOR);
        if (sheep != null) return sheep.getName();
        return null;
    }

    public static AnimalTrait trait(Entity animal) {
        return AnimalTrait.of(variant(animal));
    }

    /** A tagged farm animal's care, or null (not livestock, or not tagged). Doesn't add care to animals without it. */
    public static @Nullable AnimalCare care(Entity animal) {
        if (livestock(animal) == null) return null;
        AnimalCare care = animal.getExistingDataOrNull(PCAttachments.ANIMAL_CARE);
        return care != null && care.tagged() ? care : null;
    }

    /** The quality a tagged animal's products have now (0 for animals whose care isn't tracked). */
    public static int productQuality(Entity animal) {
        AnimalCare care = care(animal);
        return care == null ? 0 : care.qualityLevel();
    }

    // ---- The daily check ----

    @SubscribeEvent
    public static void onEntityTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof Animal animal) || animal.level().isClientSide()) return;
        // Spread the checks out over the interval rather than all on one tick
        if ((animal.tickCount + animal.getId()) % CHECK_INTERVAL != 0) return;
        LivestockData data = livestock(animal);
        AnimalCare care = care(animal);
        if (data == null || care == null) return;

        Level level = animal.level();
        AnimalTrait trait = trait(animal);
        long day = level.getOverworldClockTime() / TICKS_PER_DAY;
        boolean changed = care.rollGenetics(animal.getRandom());
        int stressBefore = stressLevel(care.stress());

        // What's bothering it right now
        int now = 0;
        boolean crowded = level.getEntitiesOfClass(Animal.class, animal.getBoundingBox().inflate(data.crowdRadius()),
                other -> other.getType() == animal.getType()).size() > data.crowdLimit();
        if (crowded) now |= AnimalCare.NOW_CROWDED;
        // Out in the rain, snow or a storm with no roof over it
        if (level.precipitationAt(animal.blockPosition()) != Biome.Precipitation.NONE) {
            now |= AnimalCare.NOW_EXPOSED;
            if (trait != AnimalTrait.HARDY) care.addStress(level.isThundering() ? STORM_STRESS : EXPOSED_STRESS);
        }
        // Monsters or predators close by, or in sight
        boolean threat = !level.getEntities(animal, animal.getBoundingBox().inflate(THREAT_RADIUS),
                other -> isThreat(other) && (other.distanceToSqr(animal) < CLOSE_THREAT * CLOSE_THREAT || animal.hasLineOfSight(other))).isEmpty();
        if (threat) {
            now |= AnimalCare.NOW_THREATENED;
            care.addStress(trait == AnimalTrait.CALM ? THREAT_STRESS / 2 : THREAT_STRESS);
        }
        // Players see how stressed it is: tell them when that changes
        if (stressLevel(care.stress()) != stressBefore) changed = true;
        if (care.setNow(now)) changed = true;
        // How far it's wandered today
        if (care.wander(animal.blockPosition())) changed = true;
        // A baby at full care grows twice as fast for a while each day
        if (animal.isBaby() && care.useGrowthBoost(CHECK_INTERVAL)) {
            animal.ageUp(CHECK_INTERVAL / 20);
            if (level instanceof ServerLevel serverLevel) serverLevel.sendParticles(ParticleTypes.HAPPY_VILLAGER, animal.getX(), animal.getY() + animal.getBbHeight(), animal.getZ(), 2, 0.2, 0.1, 0.2, 0.0);
        }

        if (care.day() < 0) {
            care.setDay(day);
            changed = true;
        } else if (day > care.day()) {
            care.endDay(day, trait, animal.blockPosition());
            changed = true;
        }
        if (changed) animal.syncData(PCAttachments.ANIMAL_CARE);
    }

    private static int stressLevel(int stress) {
        return stress >= AnimalCare.STRESS_HIGH ? 2 : stress >= AnimalCare.STRESS_UNEASY ? 1 : 0;
    }

    /** Monsters, and predators that hunt farm animals (wild wolves, foxes). */
    private static boolean isThreat(Entity entity) {
        if (!entity.isAlive()) return false;
        if (entity instanceof Enemy) return true;
        if (entity instanceof Wolf wolf) return !wolf.isTame();
        return entity instanceof Fox;
    }

    // ---- Stress from being hurt, and how many hits it took to kill ----

    @SubscribeEvent
    public static void onLivingDamage(LivingDamageEvent.Post event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide()) return;
        AnimalCare care = care(entity);
        if (care == null) return;
        int tick = entity.tickCount;
        int[] hits = HITS.computeIfAbsent(entity, e -> new int[] {0, tick});
        if (tick - hits[1] > HIT_MEMORY) hits[0] = 0;
        hits[0]++;
        hits[1] = tick;
        care.addStress(HURT_STRESS);
        care.hurt();
    }

    /** How many hits it took to kill a tagged animal that just died (1 for a one-hit kill or an untracked mob). */
    public static int hitsToKill(LivingEntity mob) {
        int[] hits = HITS.remove(mob);
        return hits == null ? 1 : Math.max(1, hits[0]);
    }

    // ---- Tagging, feeding, brushing, milking ----

    @SubscribeEvent
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getTarget() instanceof Animal animal) || livestock(animal) == null) return;
        Player player = event.getEntity();
        ItemStack stack = event.getItemStack();
        Level level = event.getLevel();
        String key = "husbandry." + PCReferences.MODID + ".";

        // Tagging: from now on it's looked after
        if (stack.is(PCHusbandry.ANIMAL_TAG.get())) {
            event.setCanceled(true);
            AnimalCare existing = care(animal);
            if (existing != null) {
                if (!level.isClientSide()) player.sendOverlayMessage(Component.translatable(key + "already_tagged"));
                event.setCancellationResult(InteractionResult.FAIL);
                return;
            }
            if (level instanceof ServerLevel serverLevel) {
                AnimalCare care = animal.getData(PCAttachments.ANIMAL_CARE);
                care.tag();
                Skills.award(player, Skill.RANCHING, 5);
                care.rollGenetics(animal.getRandom());
                animal.syncData(PCAttachments.ANIMAL_CARE);
                stack.consume(1, player);
                serverLevel.playSound(null, animal.getX(), animal.getY(), animal.getZ(), SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.NEUTRAL, 1.0F, 1.2F);
                serverLevel.sendParticles(ParticleTypes.HAPPY_VILLAGER, animal.getX(), animal.getY() + animal.getBbHeight(), animal.getZ(), 4, 0.3, 0.2, 0.3, 0.0);
                player.sendOverlayMessage(Component.translatable(key + "tagged", animal.getName()));
            }
            event.setCancellationResult(InteractionResult.SUCCESS);
            return;
        }

        FatteningFeed fattening = stack.typeHolder().getData(PCDataMaps.FATTENING_FEEDS);
        AnimalCare care = care(animal);
        if (care == null) {
            // Untagged: vanilla, apart from fattening feed, which only works on tagged animals
            if (fattening != null && fattening.feeds(animal.getType())) {
                if (!level.isClientSide()) player.sendOverlayMessage(Component.translatable(key + "not_tagged"));
                event.setCanceled(true);
                event.setCancellationResult(InteractionResult.FAIL);
            }
            return;
        }

        // Fattening feed: once a day, grown and happy animals only
        if (fattening != null && fattening.feeds(animal.getType())) {
            event.setCanceled(true);
            String problem = animal.isBaby() ? "too_young" : care.care() < AnimalCare.FATTEN_MIN_CARE ? "too_unhappy" : care.fattenedToday() ? "already_fattened" : null;
            if (problem != null) {
                if (!level.isClientSide()) player.sendOverlayMessage(Component.translatable(key + problem, AnimalCare.FATTEN_MIN_CARE));
                event.setCancellationResult(InteractionResult.FAIL);
                return;
            }
            if (level instanceof ServerLevel serverLevel) {
                boolean overfed = care.fatness() >= AnimalCare.MAX_FATNESS;
                if (overfed) {
                    care.overfeed();
                    player.sendOverlayMessage(Component.translatable(key + "overfed"));
                } else {
                    care.fatten();
                    Skills.award(player, Skill.RANCHING, 1);
                }
                animal.syncData(PCAttachments.ANIMAL_CARE);
                stack.consume(1, player);
                serverLevel.playSound(null, animal.getX(), animal.getY(), animal.getZ(), SoundEvents.GENERIC_EAT.value(), SoundSource.NEUTRAL, 1.0F, 0.8F);
                serverLevel.sendParticles(overfed ? ParticleTypes.ANGRY_VILLAGER : ParticleTypes.HAPPY_VILLAGER, animal.getX(), animal.getY() + animal.getBbHeight(), animal.getZ(), 4, 0.3, 0.2, 0.3, 0.0);
                animal.gameEvent(GameEvent.EAT);
            }
            event.setCancellationResult(InteractionResult.SUCCESS);
            return;
        }

        // Brushing: once a day
        if (stack.is(Items.BRUSH)) {
            if (care.brushedToday()) return;
            if (level instanceof ServerLevel serverLevel) {
                care.brush();
                Skills.award(player, Skill.RANCHING, 2);
                animal.syncData(PCAttachments.ANIMAL_CARE);
                serverLevel.playSound(null, animal.getX(), animal.getY(), animal.getZ(), SoundEvents.BRUSH_GENERIC, SoundSource.NEUTRAL, 1.0F, 1.0F);
                serverLevel.sendParticles(ParticleTypes.HEART, animal.getX(), animal.getY() + animal.getBbHeight(), animal.getZ(), 2, 0.2, 0.1, 0.2, 0.0);
                stack.hurtAndBreak(1, player, event.getHand());
            }
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
            return;
        }

        // Milking: the milk takes the animal's quality
        if (stack.is(Items.BUCKET) && !animal.isBaby() && (animal instanceof Cow || animal instanceof Goat)) {
            if (level instanceof ServerLevel serverLevel) {
                ItemStack milk = Skills.cap(QualityHelper.withLevel(new ItemStack(Items.MILK_BUCKET), care.qualityLevel()), player, Skill.RANCHING);
                Skills.award(player, Skill.RANCHING, 1);
                stack.consume(1, player);
                if (!player.getInventory().add(milk)) player.spawnAtLocation(serverLevel, milk);
                serverLevel.playSound(null, animal.getX(), animal.getY(), animal.getZ(), animal instanceof Goat ? SoundEvents.GOAT_MILK : SoundEvents.COW_MILK, SoundSource.NEUTRAL, 1.0F, 1.0F);
            }
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
            return;
        }

        // Feeding: the first feed each day counts (better feed counts for more). Vanilla still breeds and grows them;
        // an animal that can't breed right now eats it anyway.
        if (animal.isFood(stack) && !care.fedToday()) {
            if (level instanceof ServerLevel serverLevel) {
                care.feed(QualityHelper.getLevel(stack));
                Skills.award(player, Skill.RANCHING, 2);
                animal.syncData(PCAttachments.ANIMAL_CARE);
                if (!animal.isBaby() && !animal.canFallInLove()) {
                    stack.consume(1, player);
                    serverLevel.playSound(null, animal.getX(), animal.getY(), animal.getZ(), SoundEvents.GENERIC_EAT.value(), SoundSource.NEUTRAL, 1.0F, 1.0F);
                    serverLevel.sendParticles(ParticleTypes.HAPPY_VILLAGER, animal.getX(), animal.getY() + animal.getBbHeight(), animal.getZ(), 4, 0.3, 0.2, 0.3, 0.0);
                    animal.gameEvent(GameEvent.EAT);
                }
            }
            if (!animal.isBaby() && !animal.canFallInLove()) {
                event.setCanceled(true);
                event.setCancellationResult(InteractionResult.SUCCESS);
            }
        }
    }

    // ---- Babies ----

    /**
     * Two tagged parents have a tagged baby (untagged or mixed pairs have an ordinary one). It starts halfway between the default and its parents' average care. Its genetics are its parents' average,
     * give or take, lowered by inbreeding (parents that share a parent, or are parent and child; less for shared
     * grandparents) and raised by crossbreeding two different breeds.
     */
    @SubscribeEvent
    public static void onBabySpawn(BabyEntitySpawnEvent event) {
        AgeableMob child = event.getChild();
        if (child == null || livestock(child) == null) return;
        Mob parentA = event.getParentA(), parentB = event.getParentB();
        // Only a tagged pair has a tagged baby
        AnimalCare careA = care(parentA), careB = care(parentB);
        if (careA == null || careB == null) return;
        AnimalCare baby = child.getData(PCAttachments.ANIMAL_CARE);
        baby.tag();
        if (event.getCausedByPlayer() != null) Skills.award(event.getCausedByPlayer(), Skill.RANCHING, 5);
        baby.setCare((AnimalCare.START + (careA.care() + careB.care()) / 2) / 2);

        careA.rollGenetics(parentA.getRandom());
        careB.rollGenetics(parentB.getRandom());
        int genes = (careA.genetics() + careB.genetics()) / 2 + child.getRandom().nextInt(GENE_DRIFT * 2 + 1) - GENE_DRIFT;
        boolean inbred = false, crossbred = false;
        if (closelyRelated(parentA.getUUID(), careA, parentB.getUUID(), careB)) {
            genes += CLOSE_INBRED;
            inbred = true;
        } else if (distantlyRelated(parentA.getUUID(), careA, parentB.getUUID(), careB)) {
            genes += DISTANT_INBRED;
            inbred = true;
        } else {
            String variantA = variant(parentA), variantB = variant(parentB);
            crossbred = variantA != null && variantB != null && !variantA.equals(variantB);
            genes += crossbred ? CROSSBRED : UNRELATED;
        }
        baby.setGenetics(genes);
        baby.setLineage(AnimalCare.lineageOf(parentA.getUUID(), careA, parentB.getUUID(), careB));

        if (child.level() instanceof ServerLevel serverLevel && (inbred || crossbred)) {
            serverLevel.sendParticles(inbred ? ParticleTypes.SMOKE : ParticleTypes.HAPPY_VILLAGER, parentA.getX(), parentA.getY() + parentA.getBbHeight(), parentA.getZ(), 6, 0.4, 0.3, 0.4, 0.0);
        }
    }

    private static boolean closelyRelated(UUID a, AnimalCare careA, UUID b, AnimalCare careB) {
        if (careA.parents().contains(b) || careB.parents().contains(a)) return true;
        for (UUID parent : careA.parents()) {
            if (careB.parents().contains(parent)) return true;
        }
        return false;
    }

    private static boolean distantlyRelated(UUID a, AnimalCare careA, UUID b, AnimalCare careB) {
        List<UUID> lineageA = careA.lineage(), lineageB = careB.lineage();
        if (lineageA.contains(b) || lineageB.contains(a)) return true;
        for (UUID ancestor : lineageA) {
            if (lineageB.contains(ancestor)) return true;
        }
        return false;
    }

    // ---- Eggs ----

    /** A freshly laid egg takes the quality of the tagged chicken that laid it (the chicken standing where it appears). */
    @SubscribeEvent
    public static void onEntityJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || event.loadedFromDisk() || !(event.getEntity() instanceof ItemEntity item)) return;
        ItemStack stack = item.getItem();
        if (!stack.is(Tags.Items.EGGS) || stack.has(PCDataComponents.QUALITY.get())) return;
        for (Animal hen : event.getLevel().getEntitiesOfClass(Animal.class, item.getBoundingBox().inflate(0.6), a -> care(a) != null && !a.isBaby())) {
            ItemStack stamped = stack.copy();
            QualityHelper.withLevel(stamped, productQuality(hen));
            item.setItem(stamped);
            return;
        }
    }

    // ---- Honey ----

    /**
     * Bottling honey from a full hive, as vanilla does it, but the honey's quality comes from how many kinds of flower
     * grow around the hive.
     */
    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        ItemStack stack = event.getItemStack();
        if (!stack.is(Items.GLASS_BOTTLE)) return;
        Level level = event.getLevel();
        BlockPos pos = event.getPos();
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof BeehiveBlock hive) || state.getValue(BeehiveBlock.HONEY_LEVEL) < BeehiveBlock.MAX_HONEY_LEVELS) return;

        if (level instanceof ServerLevel serverLevel) {
            Player player = event.getEntity();
            ItemStack honey = Skills.cap(QualityHelper.withLevel(new ItemStack(Items.HONEY_BOTTLE), honeyQuality(serverLevel, pos)), player, Skill.RANCHING);
            Skills.award(player, Skill.RANCHING, 2);
            stack.consume(1, player);
            if (!player.getInventory().add(honey)) Block.popResource(level, pos.above(), honey);
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 1.0F, 1.0F);
            level.gameEvent(player, GameEvent.FLUID_PICKUP, pos);
            // Like vanilla: smoke from a campfire below keeps the bees calm
            if (CampfireBlock.isSmokeyPos(level, pos)) {
                hive.resetHoneyLevel(level, state, pos);
            } else {
                hive.releaseBeesAndResetHoneyLevel(level, state, pos, player, BeehiveBlockEntity.BeeReleaseStatus.EMERGENCY);
            }
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
    }

    /** One quality level per kind of flower within FLOWER_RADIUS blocks, up to AnimalCare.MAX_QUALITY. */
    public static int honeyQuality(Level level, BlockPos hive) {
        Set<Block> kinds = new HashSet<>();
        for (BlockPos pos : BlockPos.betweenClosed(hive.offset(-FLOWER_RADIUS, -2, -FLOWER_RADIUS), hive.offset(FLOWER_RADIUS, 2, FLOWER_RADIUS))) {
            BlockState state = level.getBlockState(pos);
            if (state.is(BlockTags.FLOWERS)) kinds.add(state.getBlock());
        }
        return Math.min(Math.max(kinds.size() - 1, 0), AnimalCare.MAX_QUALITY);
    }
}
