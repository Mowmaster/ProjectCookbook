package com.mowmaster.projectcookbook.Husbandry;

import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Quality.QualityHelper;
import com.mowmaster.projectcookbook.Registry.PCAttachments;
import com.mowmaster.projectcookbook.Registry.PCDataMaps;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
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
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import org.jspecify.annotations.Nullable;

import java.util.HashSet;
import java.util.Set;

/**
 * Husbandry: tracks farm animals' care (feeding, brushing, crowding, checked daily) and gives their products a quality
 * from it: milk from cows and goats, eggs, and (ButcheryEvents) carcasses. Also honey, whose quality comes from the
 * variety of flowers around the hive.
 */
@EventBusSubscriber(modid = PCReferences.MODID)
public class HusbandryEvents {
    private static final long TICKS_PER_DAY = 24000L;
    private static final int CHECK_INTERVAL = 100;
    private static final int FLOWER_RADIUS = 5;

    public static @Nullable LivestockData livestock(Entity entity) {
        return entity.getType().builtInRegistryHolder().getData(PCDataMaps.LIVESTOCK);
    }

    /** The quality an animal's products have now (0 for animals whose care isn't tracked). */
    public static int productQuality(Entity animal) {
        if (livestock(animal) == null) return 0;
        return animal.getData(PCAttachments.ANIMAL_CARE).qualityLevel();
    }

    // ---- The daily check ----

    @SubscribeEvent
    public static void onEntityTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof Animal animal) || animal.level().isClientSide()) return;
        // Spread the checks out over the interval rather than all on one tick
        if ((animal.tickCount + animal.getId()) % CHECK_INTERVAL != 0) return;
        LivestockData data = livestock(animal);
        if (data == null) return;

        AnimalCare care = animal.getData(PCAttachments.ANIMAL_CARE);
        long day = animal.level().getOverworldClockTime() / TICKS_PER_DAY;
        boolean crowded = animal.level().getEntitiesOfClass(Animal.class, animal.getBoundingBox().inflate(data.crowdRadius()),
                other -> other.getType() == animal.getType()).size() > data.crowdLimit();
        boolean changed = false;
        if (crowded != care.crowded()) {
            care.setCrowded(crowded);
            changed = true;
        }
        if (care.day() < 0) {
            care.setDay(day);
            changed = true;
        } else if (day > care.day()) {
            care.endDay(day);
            changed = true;
        }
        if (changed) animal.syncData(PCAttachments.ANIMAL_CARE);
    }

    // ---- Feeding, brushing, milking ----

    @SubscribeEvent
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getTarget() instanceof Animal animal) || livestock(animal) == null) return;
        Player player = event.getEntity();
        ItemStack stack = event.getItemStack();
        Level level = event.getLevel();
        AnimalCare care = animal.getData(PCAttachments.ANIMAL_CARE);

        // Brushing: once a day
        if (stack.is(Items.BRUSH)) {
            if (care.brushedToday()) return;
            if (level instanceof ServerLevel serverLevel) {
                care.brush();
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
                ItemStack milk = QualityHelper.withLevel(new ItemStack(Items.MILK_BUCKET), care.qualityLevel());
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

    /** A baby starts halfway between the default and its parents' average care. */
    @SubscribeEvent
    public static void onBabySpawn(BabyEntitySpawnEvent event) {
        if (event.getChild() == null || livestock(event.getChild()) == null) return;
        int parents = (event.getParentA().getData(PCAttachments.ANIMAL_CARE).care() + event.getParentB().getData(PCAttachments.ANIMAL_CARE).care()) / 2;
        event.getChild().getData(PCAttachments.ANIMAL_CARE).setCare((AnimalCare.START + parents) / 2);
    }

    // ---- Eggs ----

    /** A freshly laid egg takes the quality of the chicken that laid it (the chicken standing where it appears). */
    @SubscribeEvent
    public static void onEntityJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || event.loadedFromDisk() || !(event.getEntity() instanceof ItemEntity item)) return;
        ItemStack stack = item.getItem();
        if (!stack.is(Tags.Items.EGGS) || stack.has(com.mowmaster.projectcookbook.Registry.PCDataComponents.QUALITY.get())) return;
        for (Animal hen : event.getLevel().getEntitiesOfClass(Animal.class, item.getBoundingBox().inflate(0.6), a -> livestock(a) != null && !a.isBaby())) {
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
            ItemStack honey = QualityHelper.withLevel(new ItemStack(Items.HONEY_BOTTLE), honeyQuality(serverLevel, pos));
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
