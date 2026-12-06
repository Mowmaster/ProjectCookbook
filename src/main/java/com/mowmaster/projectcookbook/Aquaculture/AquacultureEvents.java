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
 * Aquaculture: tagged fish (cod, salmon, tropical fish, pufferfish: projectcookbook:livestock) are looked after like
 * farm animals (AnimalCare), checked through the day:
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

    public static final TagKey<Block> AQUATIC_PLANTS = TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath(PCReferences.MODID, "aquatic_plants"));
    public static final TagKey<EntityType<?>> FISH_PREDATORS = TagKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(PCReferences.MODID, "fish_predators"));

    /** A fish whose care can be tracked (projectcookbook:livestock). */
    public static boolean isFarmFish(Entity entity) {
        return entity instanceof AbstractFish && HusbandryEvents.livestock(entity) != null;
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
        if (!(event.getEntity() instanceof AbstractFish fish) || fish.level().isClientSide()) return;
        if ((fish.tickCount + fish.getId()) % CHECK_INTERVAL != 0) return;
        LivestockData data = HusbandryEvents.livestock(fish);
        AnimalCare care = HusbandryEvents.care(fish);
        if (data == null || care == null) return;

        Level level = fish.level();
        AnimalTrait trait = AnimalTrait.NONE;
        long day = level.getOverworldClockTime() / TICKS_PER_DAY;
        boolean changed = care.rollGenetics(fish.getRandom());
        int stressBefore = care.stress();

        int now = 0;
        if (level.getEntitiesOfClass(AbstractFish.class, fish.getBoundingBox().inflate(data.crowdRadius()), other -> other.getType() == fish.getType()).size() > data.crowdLimit()) {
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
            care.addStress(THREAT_STRESS);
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
        if (!(event.getTarget() instanceof AbstractFish fish) || !isFarmFish(fish)) return;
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

        // Fish food: once a day
        if (stack.is(PCAquaculture.FISH_FOOD.get())) {
            event.setCanceled(true);
            if (care.fedToday()) {
                if (!level.isClientSide()) player.sendOverlayMessage(Component.translatable(key + "already_fed"));
                event.setCancellationResult(InteractionResult.FAIL);
                return;
            }
            if (level instanceof ServerLevel server) {
                care.feed(QualityHelper.getLevel(stack));
                fish.syncData(PCAttachments.ANIMAL_CARE);
                Skills.award(player, Skill.AQUACULTURIST, 2);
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
            String problem = care.care() < AnimalCare.FATTEN_MIN_CARE ? "too_unhappy" : care.fattenedToday() ? "already_fattened" : null;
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
        if (stack.is(Items.WATER_BUCKET) && fish.isAlive()) {
            event.setCanceled(true);
            if (level instanceof ServerLevel server) {
                ItemStack bucket = bucketOf(fish);
                stack.consume(1, player);
                if (!player.getInventory().add(bucket)) player.spawnAtLocation(server, bucket);
                server.playSound(null, fish.getX(), fish.getY(), fish.getZ(), fish.getPickupSound(), SoundSource.NEUTRAL, 1.0F, 1.0F);
                fish.discard();
            }
            event.setCancellationResult(InteractionResult.SUCCESS);
        }
    }

    /** A bucket of this fish (as vanilla makes it), keeping its care if it's tagged. */
    public static ItemStack bucketOf(AbstractFish fish) {
        ItemStack bucket = fish.getBucketItemStack();
        fish.saveToBucketTag(bucket);
        AnimalCare care = HusbandryEvents.care(fish);
        if (care != null) {
            AnimalCare.CODEC.codec().encodeStart(NbtOps.INSTANCE, care).result()
                    .ifPresent(tag -> bucket.set(PCDataComponents.FISH_CARE.get(), (CompoundTag) tag));
        }
        return bucket;
    }

    /** A care saved on a bucket, back to a fish. */
    public static void restoreCare(Entity fish, CompoundTag saved) {
        Optional<AnimalCare> care = AnimalCare.CODEC.codec().parse(NbtOps.INSTANCE, saved).result();
        care.ifPresent(found -> {
            fish.setData(PCAttachments.ANIMAL_CARE, found);
            fish.syncData(PCAttachments.ANIMAL_CARE);
            if (fish instanceof AbstractFish farmed) farmed.setPersistenceRequired();
        });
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
        if (event.getLevel().isClientSide() || event.loadedFromDisk() || !(event.getEntity() instanceof AbstractFish fish) || PENDING.isEmpty()) return;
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

    /** The farm fish (tagged or not) a player's looking at, for the landing net. */
    public static @Nullable AbstractFish lookedAtFish(Level level, Player player) {
        double reach = player.entityInteractionRange();
        var eye = player.getEyePosition();
        var end = eye.add(player.getViewVector(1.0F).scale(reach));
        var area = player.getBoundingBox().expandTowards(end.subtract(eye)).inflate(1.0);
        var hit = net.minecraft.world.entity.projectile.ProjectileUtil.getEntityHitResult(player, eye, end, area, entity -> isFarmFish(entity), reach * reach);
        return hit != null && hit.getEntity() instanceof AbstractFish fish ? fish : null;
    }
}
