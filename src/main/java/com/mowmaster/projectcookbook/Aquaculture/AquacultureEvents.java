package com.mowmaster.projectcookbook.Aquaculture;

import com.mowmaster.projectcookbook.Husbandry.AnimalCare;
import com.mowmaster.projectcookbook.Husbandry.AnimalTrait;
import com.mowmaster.projectcookbook.Husbandry.FatteningFeed;
import com.mowmaster.projectcookbook.Husbandry.HusbandryEvents;
import com.mowmaster.projectcookbook.Husbandry.LivestockData;
import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Quality.QualityHelper;
import com.mowmaster.projectcookbook.Registry.PCAquaculture;
import com.mowmaster.projectcookbook.Registry.PCAttachments;
import com.mowmaster.projectcookbook.Registry.PCDataComponents;
import com.mowmaster.projectcookbook.Registry.PCDataMaps;
import com.mowmaster.projectcookbook.Registry.PCHusbandry;
import com.mowmaster.projectcookbook.Skills.Skill;
import com.mowmaster.projectcookbook.Skills.Skills;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.AgeableWaterCreature;
import net.minecraft.world.entity.animal.fish.AbstractFish;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.gameevent.GameEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Aquaculture: tagged fish (cod, salmon, tropical fish, pufferfish, tadpoles), squid, glow squid and dolphins
 * (projectcookbook:livestock) are looked after like farm animals (AnimalCare), checked through the day:
 * <ul>
 * <li>Fed once a day with fish food (fattening on fish pellets, alongside it, as other animals).</li>
 * <li>Water plants around them (corals, seagrass, kelp, sea pickles: projectcookbook:aquatic_plants) are what brushing
 *     is to a cow: PLANTS_HAPPY of them within PLANT_RADIUS make their day.</li>
 * <li>Stress: crowding, predators (projectcookbook:fish_predators, and monsters) close by or in sight, and being out
 *     of the water.</li>
 * <li>Pasture: how far they swim in a day; nets (FishNetBlock) pen them in.</li>
 * </ul>
 * Turtles are farm animals as they are (Husbandry), trained under Aquaculturist. Fish keep their care in a bucket
 * (scooped with a water bucket or a landing net) and when they're let out again.
 */
@EventBusSubscriber(modid = PCReferences.MODID)
public final class AquacultureEvents {
    private AquacultureEvents() {}

    private static final long TICKS_PER_DAY = 24000L;
    private static final int CHECK_INTERVAL = 100;
    private static final double THREAT_RADIUS = 10.0;
    private static final double CLOSE_THREAT = 4.0;
    private static final int THREAT_STRESS = 2;
    private static final int DRY_STRESS = 6;
    public static final int PLANT_RADIUS = 4;
    public static final int PLANTS_HAPPY = 4;
    /** Chance a check (every 5 seconds) that a fed fish feeds a plant near it, as bone meal would (aquaponics). */
    public static final float APONICS_CHANCE = 0.05F;

    public static final TagKey<Block> AQUATIC_PLANTS = TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath(PCReferences.MODID, "aquatic_plants"));
    public static final TagKey<EntityType<?>> FISH_PREDATORS = TagKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(PCReferences.MODID, "fish_predators"));

    /**
     * A water creature whose care is tracked here (projectcookbook:livestock): fish, and squid, glow squid and dolphins
     * (which vanilla doesn't breed: they breed here, their young growing up as vanilla babies do).
     */
    public static boolean isFarmFish(Entity entity) {
        return (entity instanceof AbstractFish || entity instanceof AgeableWaterCreature) && HusbandryEvents.livestock(entity) != null;
    }

    /** Farm animals from the water, looked after by husbandry but trained (and read) under Aquaculturist. */
    public static boolean isAquaticAnimal(Entity animal) {
        return animal instanceof net.minecraft.world.entity.animal.turtle.Turtle || animal instanceof net.minecraft.world.entity.animal.frog.Frog
                || animal instanceof net.minecraft.world.entity.animal.axolotl.Axolotl || animal instanceof net.minecraft.world.entity.animal.nautilus.AbstractNautilus;
    }

    /** Still growing: a young fish (FishLife), or a baby squid or dolphin. */
    public static boolean isYoung(Entity creature) {
        if (creature instanceof AgeableMob ageable) return ageable.isBaby();
        return life(creature).young();
    }

    /** Water plants within PLANT_RADIUS of a spot. */
    public static int plantsAround(Level level, BlockPos pos) {
        int count = 0;
        for (BlockPos at : BlockPos.betweenClosed(pos.offset(-PLANT_RADIUS, -PLANT_RADIUS, -PLANT_RADIUS), pos.offset(PLANT_RADIUS, PLANT_RADIUS, PLANT_RADIUS))) {
            if (level.getBlockState(at).is(AQUATIC_PLANTS) && ++count >= 64) break;
        }
        return count;
    }

    public static boolean isThreat(Entity entity) {
        return entity.isAlive() && (entity.getType().builtInRegistryHolder().is(FISH_PREDATORS) || entity instanceof Enemy);
    }

    // ---- The daily check ----

    @SubscribeEvent
    public static void onEntityTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof Mob fish) || fish.level().isClientSide() || !isFarmFish(fish)) return;
        if ((fish.tickCount + fish.getId()) % CHECK_INTERVAL != 0) return;
        LivestockData data = HusbandryEvents.livestock(fish);
        AnimalCare care = HusbandryEvents.care(fish);
        if (data == null || care == null) return;

        Level level = fish.level();
        AnimalTrait trait = HusbandryEvents.trait(fish);
        FishLife life = fish.getData(PCAttachments.FISH_LIFE);
        // Growing up (twice as fast for a while each day at full care, as other animals), and breeding
        int ticks = CHECK_INTERVAL;
        if (isYoung(fish) && care.useGrowthBoost(CHECK_INTERVAL)) {
            // (a squid or dolphin baby grows as vanilla's do: a boost ages it up)
            if (fish instanceof AgeableMob ageable) ageable.ageUp(CHECK_INTERVAL / 20);
            else ticks *= 2;
            if (level instanceof ServerLevel serverLevel) serverLevel.sendParticles(ParticleTypes.HAPPY_VILLAGER, fish.getX(), fish.getY() + fish.getBbHeight(), fish.getZ(), 2, 0.1, 0.1, 0.1, 0.0);
        }
        boolean wasYoung = life.young(), wasInLove = life.inLove(), wasCooling = life.cooldownLeft() > 0;
        life.age(ticks);
        if (wasYoung && fish instanceof AbstractFish young) setScale(young, life.scale());
        if (wasYoung || wasInLove != life.inLove() || wasCooling != life.cooldownLeft() > 0) fish.syncData(PCAttachments.FISH_LIFE);
        if (life.inLove() && level instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.HEART, fish.getX(), fish.getY() + fish.getBbHeight(), fish.getZ(), 1, 0.1, 0.1, 0.1, 0.0);
            tryMate(serverLevel, fish, care, life);
        }
        long day = level.getOverworldClockTime() / TICKS_PER_DAY;
        boolean changed = care.rollGenetics(fish.getRandom());
        int stressBefore = care.stress();

        int now = 0;
        // Hardy (large-bodied) breeds take half as many again before they feel crowded
        int crowdLimit = trait == AnimalTrait.HARDY ? data.crowdLimit() * 3 / 2 : data.crowdLimit();
        if (level.getEntitiesOfClass(Mob.class, fish.getBoundingBox().inflate(data.crowdRadius()), other -> other.getType() == fish.getType()).size() > crowdLimit) {
            now |= AnimalCare.NOW_CROWDED;
        }
        // Out of the water: frightening
        if (!fish.isInWater()) {
            now |= AnimalCare.NOW_EXPOSED;
            care.addStress(DRY_STRESS);
        }
        boolean threat = !level.getEntities(fish, fish.getBoundingBox().inflate(THREAT_RADIUS),
                other -> isThreat(other) && (other.distanceToSqr(fish) < CLOSE_THREAT * CLOSE_THREAT || fish.hasLineOfSight(other))).isEmpty();
        if (threat) {
            now |= AnimalCare.NOW_THREATENED;
            care.addStress(trait == AnimalTrait.CALM ? THREAT_STRESS / 2 : THREAT_STRESS);
        }
        // Aquaponics: a fed fish feeds the plants around it now and then
        if (care.fedToday() && fish.isInWater() && level instanceof ServerLevel serverLevel && fish.getRandom().nextFloat() < APONICS_CHANCE) {
            BlockPos at = fish.blockPosition().offset(fish.getRandom().nextInt(PLANT_RADIUS * 2 + 1) - PLANT_RADIUS,
                    fish.getRandom().nextInt(PLANT_RADIUS * 2 + 1) - PLANT_RADIUS, fish.getRandom().nextInt(PLANT_RADIUS * 2 + 1) - PLANT_RADIUS);
            if (level.getBlockState(at).is(AQUATIC_PLANTS) && net.minecraft.world.item.BoneMealItem.growCrop(new ItemStack(Items.BONE_MEAL), level, at)) {
                serverLevel.sendParticles(ParticleTypes.HAPPY_VILLAGER, at.getX() + 0.5, at.getY() + 0.5, at.getZ() + 0.5, 4, 0.3, 0.3, 0.3, 0.0);
            }
        }
        // Plants about make its day (as brushing does a cow's)
        if (!care.brushedToday() && fish.isInWater() && plantsAround(level, fish.blockPosition()) >= PLANTS_HAPPY) {
            care.brush();
            changed = true;
        }
        if (care.stress() != stressBefore) changed = true;
        if (care.setNow(now)) changed = true;
        if (care.wander(fish.blockPosition())) changed = true;

        if (care.day() < 0) {
            care.setDay(day);
            changed = true;
        } else if (day > care.day()) {
            care.endDay(day, trait, fish.blockPosition());
            changed = true;
        }
        if (changed) fish.syncData(PCAttachments.ANIMAL_CARE);
    }

    // ---- Tagging, feeding, fattening, bucketing ----

    @SubscribeEvent
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getTarget() instanceof Mob fish) || !isFarmFish(fish)) return;
        Player player = event.getEntity();
        ItemStack stack = event.getItemStack();
        Level level = event.getLevel();
        String key = "aquaculture." + PCReferences.MODID + ".";
        AnimalCare care = HusbandryEvents.care(fish);

        // Tagging
        if (stack.is(PCHusbandry.ANIMAL_TAG.get())) {
            event.setCanceled(true);
            if (care != null) {
                if (!level.isClientSide()) player.sendOverlayMessage(Component.translatable("husbandry." + PCReferences.MODID + ".already_tagged"));
                event.setCancellationResult(InteractionResult.FAIL);
                return;
            }
            if (level instanceof ServerLevel server) {
                AnimalCare tagged = fish.getData(PCAttachments.ANIMAL_CARE);
                tagged.tag();
                tagged.rollGenetics(fish.getRandom());
                fish.setPersistenceRequired();
                fish.syncData(PCAttachments.ANIMAL_CARE);
                Skills.award(player, Skill.AQUACULTURIST, 5);
                stack.consume(1, player);
                server.playSound(null, fish.getX(), fish.getY(), fish.getZ(), SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.NEUTRAL, 1.0F, 1.4F);
                server.sendParticles(ParticleTypes.HAPPY_VILLAGER, fish.getX(), fish.getY() + fish.getBbHeight(), fish.getZ(), 4, 0.2, 0.2, 0.2, 0.0);
                player.sendOverlayMessage(Component.translatable("husbandry." + PCReferences.MODID + ".tagged", fish.getName()));
            }
            event.setCancellationResult(InteractionResult.SUCCESS);
            return;
        }
        if (care == null) return;

        // Fish food: its daily feed; a grown, happy fish that's fed is ready to spawn (BREED_MIN_CARE), as other animals
        if (stack.is(PCAquaculture.FISH_FOOD.get())) {
            event.setCanceled(true);
            FishLife life = fish.getData(PCAttachments.FISH_LIFE);
            // (tadpoles don't spawn: they grow into frogs, which breed as vanilla's do)
            boolean breeds = life.canBreed() && !isYoung(fish) && !(fish instanceof net.minecraft.world.entity.animal.frog.Tadpole) && care.care() >= BREED_MIN_CARE;
            if (care.fedToday() && !breeds) {
                if (!level.isClientSide()) player.sendOverlayMessage(Component.translatable(key + (life.inLove() ? "in_love" : "already_fed")));
                event.setCancellationResult(InteractionResult.FAIL);
                return;
            }
            if (level instanceof ServerLevel server) {
                if (!care.fedToday()) {
                    care.feed(QualityHelper.getLevel(stack));
                    Skills.award(player, Skill.AQUACULTURIST, 2);
                }
                if (breeds) {
                    life.fallInLove();
                    fish.syncData(PCAttachments.FISH_LIFE);
                    BREEDER.put(fish.getUUID(), player.getUUID());
                    server.sendParticles(ParticleTypes.HEART, fish.getX(), fish.getY() + fish.getBbHeight(), fish.getZ(), 3, 0.2, 0.2, 0.2, 0.0);
                }
                fish.syncData(PCAttachments.ANIMAL_CARE);
                stack.consume(1, player);
                server.playSound(null, fish.getX(), fish.getY(), fish.getZ(), SoundEvents.FISH_SWIM, SoundSource.NEUTRAL, 1.0F, 1.2F);
                server.sendParticles(ParticleTypes.HAPPY_VILLAGER, fish.getX(), fish.getY() + fish.getBbHeight(), fish.getZ(), 4, 0.2, 0.2, 0.2, 0.0);
                fish.gameEvent(GameEvent.EAT);
            }
            event.setCancellationResult(InteractionResult.SUCCESS);
            return;
        }

        // Fattening feed (fish pellets): once a day, happy fish only
        FatteningFeed fattening = stack.typeHolder().getData(PCDataMaps.FATTENING_FEEDS);
        if (fattening != null && fattening.feeds(fish.getType())) {
            event.setCanceled(true);
            String hkey = "husbandry." + PCReferences.MODID + ".";
            String problem = isYoung(fish) ? "too_young" : care.care() < AnimalCare.FATTEN_MIN_CARE ? "too_unhappy" : care.fattenedToday() ? "already_fattened" : null;
            if (problem != null) {
                if (!level.isClientSide()) player.sendOverlayMessage(Component.translatable(hkey + problem, AnimalCare.FATTEN_MIN_CARE));
                event.setCancellationResult(InteractionResult.FAIL);
                return;
            }
            if (level instanceof ServerLevel server) {
                boolean overfed = care.fatness() >= AnimalCare.MAX_FATNESS;
                if (overfed) {
                    care.overfeed();
                    player.sendOverlayMessage(Component.translatable(hkey + "overfed"));
                } else {
                    care.fatten();
                    Skills.award(player, Skill.AQUACULTURIST, 1);
                }
                fish.syncData(PCAttachments.ANIMAL_CARE);
                stack.consume(1, player);
                server.sendParticles(overfed ? ParticleTypes.ANGRY_VILLAGER : ParticleTypes.HAPPY_VILLAGER, fish.getX(), fish.getY() + fish.getBbHeight(), fish.getZ(), 4, 0.2, 0.2, 0.2, 0.0);
            }
            event.setCancellationResult(InteractionResult.SUCCESS);
            return;
        }

        // A water bucket: as vanilla, but the bucket keeps its care
        if (stack.is(Items.WATER_BUCKET) && fish.isAlive() && fish instanceof AbstractFish bucketable) {
            event.setCanceled(true);
            if (level instanceof ServerLevel server) {
                ItemStack bucket = bucketOf(bucketable);
                stack.consume(1, player);
                if (!player.getInventory().add(bucket)) player.spawnAtLocation(server, bucket);
                server.playSound(null, fish.getX(), fish.getY(), fish.getZ(), bucketable.getPickupSound(), SoundSource.NEUTRAL, 1.0F, 1.0F);
                fish.discard();
            }
            event.setCancellationResult(InteractionResult.SUCCESS);
        }
    }

    // ---- Breeding and growing ----

    /** Care a fish needs to spawn when fed. */
    public static final int BREED_MIN_CARE = 40;
    /** How close two fish ready to spawn have to be. */
    private static final double MATE_RANGE = 4.0;
    /** Chance a baby tropical fish's colour comes out as neither parent's (a mutation). */
    private static final float COLOR_MUTATION = 0.05F;
    /** Who fed a fish ready to spawn (for the skill), by fish (server only; not saved). */
    private static final Map<UUID, UUID> BREEDER = new HashMap<>();

    public static FishLife life(Entity fish) {
        return fish.getData(PCAttachments.FISH_LIFE);
    }

    /** Young fish swim small (the scale attribute), growing to full size. */
    public static void setScale(AbstractFish fish, float scale) {
        var attribute = fish.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.SCALE);
        if (attribute != null) attribute.setBaseValue(scale);
    }

    /** A fish ready to spawn finds another of its kind that's ready too, close by: they have a young fish. */
    private static void tryMate(ServerLevel level, Mob fish, AnimalCare care, FishLife life) {
        for (Mob mate : level.getEntitiesOfClass(Mob.class, fish.getBoundingBox().inflate(MATE_RANGE),
                other -> other != fish && other.getType() == fish.getType() && other.isAlive() && life(other).inLove())) {
            AnimalCare mateCare = HusbandryEvents.care(mate);
            if (mateCare == null) continue;
            spawnYoung(level, fish, care, mate, mateCare);
            life.bred();
            life(mate).bred();
            fish.syncData(PCAttachments.FISH_LIFE);
            mate.syncData(PCAttachments.FISH_LIFE);
            return;
        }
    }

    private static void spawnYoung(ServerLevel level, Mob parentA, AnimalCare careA, Mob parentB, AnimalCare careB) {
        Entity made = parentA.getType().create(level, net.minecraft.world.entity.EntitySpawnReason.BREEDING);
        if (!(made instanceof Mob young)) return;
        var random = level.getRandom();
        young.snapTo((parentA.getX() + parentB.getX()) / 2, (parentA.getY() + parentB.getY()) / 2, (parentA.getZ() + parentB.getZ()) / 2, random.nextFloat() * 360.0F, 0.0F);
        // A tropical fish takes one parent's pattern, and a colour from each (now and then swapped, or new)
        if (young instanceof net.minecraft.world.entity.animal.fish.TropicalFish) {
            var pattern = (random.nextBoolean() ? parentA : parentB).get(net.minecraft.core.component.DataComponents.TROPICAL_FISH_PATTERN);
            var baseA = parentA.get(net.minecraft.core.component.DataComponents.TROPICAL_FISH_BASE_COLOR);
            var colorB = parentB.get(net.minecraft.core.component.DataComponents.TROPICAL_FISH_PATTERN_COLOR);
            var base = random.nextFloat() < 0.15F ? colorB : baseA;
            var color = random.nextFloat() < 0.15F ? baseA : colorB;
            if (random.nextFloat() < COLOR_MUTATION) base = net.minecraft.world.item.DyeColor.byId(random.nextInt(16));
            if (random.nextFloat() < COLOR_MUTATION) color = net.minecraft.world.item.DyeColor.byId(random.nextInt(16));
            if (pattern != null) young.setComponent(net.minecraft.core.component.DataComponents.TROPICAL_FISH_PATTERN, pattern);
            if (base != null) young.setComponent(net.minecraft.core.component.DataComponents.TROPICAL_FISH_BASE_COLOR, base);
            if (color != null) young.setComponent(net.minecraft.core.component.DataComponents.TROPICAL_FISH_PATTERN_COLOR, color);
        }
        // A salmon takes a parent's size
        var size = (random.nextBoolean() ? parentA : parentB).get(net.minecraft.core.component.DataComponents.SALMON_SIZE);
        if (size != null) young.setComponent(net.minecraft.core.component.DataComponents.SALMON_SIZE, size);
        HusbandryEvents.inherit(young, parentA, careA, parentB, careB);
        if (young instanceof AgeableMob ageable) {
            // A squid or dolphin: a vanilla baby
            ageable.setBaby(true);
        } else if (young instanceof AbstractFish fishYoung) {
            life(young).hatch();
            setScale(fishYoung, life(young).scale());
        }
        young.setPersistenceRequired();
        level.addFreshEntity(young);
        young.syncData(PCAttachments.ANIMAL_CARE);
        young.syncData(PCAttachments.FISH_LIFE);
        level.sendParticles(ParticleTypes.HEART, young.getX(), young.getY(), young.getZ(), 5, 0.3, 0.3, 0.3, 0.0);
        level.playSound(null, young.getX(), young.getY(), young.getZ(), SoundEvents.FISH_SWIM, SoundSource.NEUTRAL, 1.0F, 1.5F);
        UUID breeder = BREEDER.remove(parentA.getUUID());
        if (breeder == null) breeder = BREEDER.remove(parentB.getUUID());
        else BREEDER.remove(parentB.getUUID());
        Player player = breeder != null ? level.getPlayerByUUID(breeder) : null;
        if (player != null) Skills.award(player, Skill.AQUACULTURIST, 5);
    }

    /** A bucket of this fish (as vanilla makes it), keeping its care (and, if it's young, its growing) if it's tagged. */
    public static ItemStack bucketOf(Mob fish) {
        net.minecraft.world.entity.Bucketable bucketable = (net.minecraft.world.entity.Bucketable) fish;
        ItemStack bucket = bucketable.getBucketItemStack();
        bucketable.saveToBucketTag(bucket);
        AnimalCare care = HusbandryEvents.care(fish);
        if (care != null) {
            CompoundTag saved = new CompoundTag();
            AnimalCare.CODEC.codec().encodeStart(NbtOps.INSTANCE, care).result().ifPresent(tag -> saved.put("care", tag));
            if (fish instanceof AbstractFish) FishLife.CODEC.encodeStart(NbtOps.INSTANCE, life(fish)).result().ifPresent(tag -> saved.put("life", tag));
            bucket.set(PCDataComponents.FISH_CARE.get(), saved);
        }
        return bucket;
    }

    /** A care (and growing) saved on a bucket, back to a fish. */
    public static void restoreCare(Entity fish, CompoundTag saved) {
        // (buckets from before growing was saved hold the care alone)
        var careTag = saved.contains("care") ? saved.get("care") : saved;
        Optional<AnimalCare> care = AnimalCare.CODEC.codec().parse(NbtOps.INSTANCE, careTag).result();
        care.ifPresent(found -> {
            fish.setData(PCAttachments.ANIMAL_CARE, found);
            fish.syncData(PCAttachments.ANIMAL_CARE);
            if (fish instanceof Mob farmed) farmed.setPersistenceRequired();
        });
        if (saved.contains("life")) {
            FishLife.CODEC.parse(NbtOps.INSTANCE, saved.get("life")).result().ifPresent(found -> {
                fish.setData(PCAttachments.FISH_LIFE, found);
                fish.syncData(PCAttachments.FISH_LIFE);
                if (fish instanceof AbstractFish farmed) setScale(farmed, found.scale());
            });
        }
    }

    // ---- Letting a tagged fish out of a bucket: its care comes with it ----

    private record Pending(CompoundTag care, long tick, BlockPos at) {}

    /** A bucket of a tagged fish being emptied this tick, by player (server only). */
    private static final Map<UUID, Pending> PENDING = new HashMap<>();

    @SubscribeEvent
    public static void onUseBucket(PlayerInteractEvent.RightClickItem event) {
        CompoundTag care = event.getItemStack().get(PCDataComponents.FISH_CARE.get());
        if (care == null || event.getLevel().isClientSide()) return;
        PENDING.put(event.getEntity().getUUID(), new Pending(care, event.getLevel().getGameTime(), event.getEntity().blockPosition()));
    }

    @SubscribeEvent
    public static void onFishJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || event.loadedFromDisk() || !(event.getEntity() instanceof Mob fish)
                || !(fish instanceof net.minecraft.world.entity.Bucketable) || PENDING.isEmpty()) return;
        long tick = event.getLevel().getGameTime();
        var it = PENDING.entrySet().iterator();
        while (it.hasNext()) {
            Pending pending = it.next().getValue();
            if (pending.tick() != tick) {
                it.remove();
                continue;
            }
            if (pending.at().distSqr(fish.blockPosition()) <= 64) {
                restoreCare(fish, pending.care());
                it.remove();
                return;
            }
        }
    }

    // ---- A tagged axolotl in a water bucket keeps its care (as fish do) ----

    @SubscribeEvent
    public static void onAxolotlBucket(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getTarget() instanceof net.minecraft.world.entity.animal.axolotl.Axolotl axolotl) || !axolotl.isAlive()) return;
        if (!event.getItemStack().is(Items.WATER_BUCKET) || HusbandryEvents.care(axolotl) == null) return;
        event.setCanceled(true);
        if (event.getLevel() instanceof ServerLevel server) {
            Player player = event.getEntity();
            ItemStack bucket = bucketOf(axolotl);
            event.getItemStack().consume(1, player);
            if (!player.getInventory().add(bucket)) player.spawnAtLocation(server, bucket);
            server.playSound(null, axolotl.getX(), axolotl.getY(), axolotl.getZ(), axolotl.getPickupSound(), SoundSource.NEUTRAL, 1.0F, 1.0F);
            axolotl.discard();
        }
        event.setCancellationResult(InteractionResult.SUCCESS);
    }

    // ---- A tagged frog's frogspawn hatches tagged tadpoles ----

    /** Frogspawn laid by a tagged frog: where, when, and the mother's care (server only; not saved). */
    private record Spawn(net.minecraft.resources.ResourceKey<Level> level, BlockPos at, long tick, UUID mother, AnimalCare care) {}

    private static final java.util.List<Spawn> SPAWNS = new java.util.ArrayList<>();
    private static final Map<UUID, Boolean> PREGNANT = new HashMap<>();
    /** How long a laying stays remembered (frogspawn hatches within 10 minutes). */
    private static final long SPAWN_MEMORY = 24000L;

    @SubscribeEvent
    public static void onFrogTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof net.minecraft.world.entity.animal.frog.Frog frog) || frog.level().isClientSide() || frog.tickCount % 20 != 0) return;
        AnimalCare care = HusbandryEvents.care(frog);
        if (care == null) return;
        boolean pregnant = frog.getBrain().hasMemoryValue(net.minecraft.world.entity.ai.memory.MemoryModuleType.IS_PREGNANT);
        Boolean was = PREGNANT.put(frog.getUUID(), pregnant);
        if (Boolean.TRUE.equals(was) && !pregnant) {
            // Just laid its frogspawn, close by
            SPAWNS.add(new Spawn(frog.level().dimension(), frog.blockPosition(), frog.level().getGameTime(), frog.getUUID(), care));
        }
    }

    @SubscribeEvent
    public static void onTadpoleHatch(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || event.loadedFromDisk() || !(event.getEntity() instanceof net.minecraft.world.entity.animal.frog.Tadpole tadpole) || SPAWNS.isEmpty()) return;
        long now = event.getLevel().getGameTime();
        SPAWNS.removeIf(spawn -> now - spawn.tick() > SPAWN_MEMORY);
        for (Spawn spawn : SPAWNS) {
            if (spawn.level() != event.getLevel().dimension() || spawn.at().distSqr(tadpole.blockPosition()) > 64) continue;
            AnimalCare young = tadpole.getData(PCAttachments.ANIMAL_CARE);
            young.tag();
            young.setCare((AnimalCare.START + spawn.care().care()) / 2);
            int genes = spawn.care().genetics() == AnimalCare.GENES_UNSET ? 50 : spawn.care().genetics();
            young.setGenetics(genes + tadpole.getRandom().nextInt(7) - 3);
            java.util.List<UUID> lineage = new java.util.ArrayList<>(java.util.List.of(spawn.mother(), spawn.mother()));
            lineage.addAll(spawn.care().parents());
            young.setLineage(lineage);
            tadpole.setPersistenceRequired();
            tadpole.syncData(PCAttachments.ANIMAL_CARE);
            return;
        }
    }

    // ---- A tagged tadpole grows into a frog: its care comes with it ----

    @SubscribeEvent
    public static void onConvert(net.neoforged.neoforge.event.entity.living.LivingConversionEvent.Post event) {
        if (!(event.getEntity() instanceof net.minecraft.world.entity.animal.frog.Tadpole tadpole) || tadpole.level().isClientSide()) return;
        AnimalCare care = HusbandryEvents.care(tadpole);
        if (care == null) return;
        Entity frog = event.getOutcome();
        AnimalCare.CODEC.codec().encodeStart(NbtOps.INSTANCE, care).result()
                .flatMap(tag -> AnimalCare.CODEC.codec().parse(NbtOps.INSTANCE, tag).result())
                .ifPresent(copy -> {
                    frog.setData(PCAttachments.ANIMAL_CARE, copy);
                    frog.syncData(PCAttachments.ANIMAL_CARE);
                });
    }

    /** The farm fish, squid or dolphin (tagged or not) a player's looking at, for the landing net. */
    public static @Nullable Mob lookedAtFish(Level level, Player player) {
        double reach = player.entityInteractionRange();
        var eye = player.getEyePosition();
        var end = eye.add(player.getViewVector(1.0F).scale(reach));
        var area = player.getBoundingBox().expandTowards(end.subtract(eye)).inflate(1.0);
        var hit = net.minecraft.world.entity.projectile.ProjectileUtil.getEntityHitResult(player, eye, end, area, entity -> isFarmFish(entity), reach * reach);
        return hit != null && hit.getEntity() instanceof Mob fish ? fish : null;
    }
}
