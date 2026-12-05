package com.mowmaster.projectcookbook.Apiarist;

import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Quality.QualityHelper;
import com.mowmaster.projectcookbook.Skills.Skill;
import com.mowmaster.projectcookbook.Skills.Skills;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.bee.Bee;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BeehiveBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BeehiveBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * Bees and hives (any hive, vanilla too):
 * <ul>
 * <li>A bee coming home with nectar: the hive remembers the flower (HiveRecords: its honey becomes that flower's
 *     honey once one kind makes up most trips). Sometimes it brings back extra pollen (the hive's honey goes up a level
 *     more: likelier with sky over the hive and open sides), and now and then the flower spreads: a copy springs up
 *     near it.</li>
 * <li>Harvesting a full hive with a glass bottle or shears: the honey (or combs) take the hive's quality
 *     (HiveConditions), capped by your Apiarist skill. A calm harvest (smoked, no storm, no monsters) gives an
 *     Apiarist extra: a chance per 3 levels of another bottle of honey (if you hold the bottles) or comb. The bees come
 *     out angry unless it's smoked, and always in a storm.</li>
 * <li>Drinking flower honey gives its flower's effect (FlowerHoney).</li>
 * </ul>
 */
@EventBusSubscriber(modid = PCReferences.MODID)
public final class ApiaristEvents {
    private ApiaristEvents() {}

    /** Chance a bee brings back extra pollen (and more with sky over the hive, and with 4 or more open sides). */
    public static final float POLLEN_CHANCE = 0.10F;
    public static final float POLLEN_BONUS = 0.05F;
    /** Chance a bee's trip spreads its flower. */
    public static final float SPREAD_CHANCE = 0.04F;
    public static final int SPREAD_RADIUS = 2;
    /** Combs a vanilla harvest with shears gives. */
    public static final int COMBS = 3;

    // ---- Bees coming home ----

    @SubscribeEvent
    public static void onBeeEntersHive(EntityLeaveLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !(event.getEntity() instanceof Bee bee)) return;
        if (bee.getRemovalReason() != Entity.RemovalReason.DISCARDED || !bee.hasNectar() || !bee.hasHive()) return;
        BlockPos hivePos = bee.getHivePos();
        if (hivePos == null || bee.blockPosition().distManhattan(hivePos) > 3) return;
        BlockState hive = level.getBlockState(hivePos);
        if (!(hive.getBlock() instanceof BeehiveBlock)) return;
        RandomSource random = level.getRandom();

        BlockPos flowerPos = bee.getSavedFlowerPos();
        BlockState flower = flowerPos != null ? level.getBlockState(flowerPos) : null;
        if (flower != null && flower.is(BlockTags.FLOWERS)) {
            HiveRecords.addTrip(level, hivePos, BuiltInRegistries.BLOCK.getKey(flower.getBlock()));
            if (random.nextFloat() < SPREAD_CHANCE) spread(level, flowerPos, flower, random);
        }

        // A tagged bee's care counts towards the hive's honey
        com.mowmaster.projectcookbook.Husbandry.AnimalCare care = com.mowmaster.projectcookbook.Husbandry.HusbandryEvents.care(bee);
        if (care != null) HiveRecords.addCare(level, hivePos, care.qualityLevel());

        // Apiaries under the hive fill with extra honey
        ApiaryBlock.onNectar(level, hivePos, hive, random);
        hive = level.getBlockState(hivePos);

        // Extra pollen: honey a level faster
        float chance = POLLEN_CHANCE;
        if (level.canSeeSky(hivePos.above())) chance += POLLEN_BONUS;
        int honey = hive.getValue(BeehiveBlock.HONEY_LEVEL);
        if (honey < BeehiveBlock.MAX_HONEY_LEVELS && random.nextFloat() < chance + (openSides(level, hivePos) >= 4 ? POLLEN_BONUS : 0.0F)) {
            level.setBlock(hivePos, hive.setValue(BeehiveBlock.HONEY_LEVEL, honey + 1), Block.UPDATE_ALL);
        }
    }

    private static int openSides(Level level, BlockPos pos) {
        int open = 0;
        for (net.minecraft.core.Direction direction : new net.minecraft.core.Direction[]{net.minecraft.core.Direction.NORTH, net.minecraft.core.Direction.SOUTH,
                net.minecraft.core.Direction.EAST, net.minecraft.core.Direction.WEST, net.minecraft.core.Direction.UP}) {
            if (level.getBlockState(pos.relative(direction)).isAir()) open++;
        }
        return open;
    }

    /** A small flower springs up somewhere near: on grass or dirt, where it can grow. */
    private static void spread(ServerLevel level, BlockPos flowerPos, BlockState flower, RandomSource random) {
        if (!flower.is(BlockTags.SMALL_FLOWERS)) return;
        BlockPos at = flowerPos.offset(random.nextInt(SPREAD_RADIUS * 2 + 1) - SPREAD_RADIUS, random.nextInt(3) - 1, random.nextInt(SPREAD_RADIUS * 2 + 1) - SPREAD_RADIUS);
        BlockState copy = flower.getBlock().defaultBlockState();
        if (level.getBlockState(at).isAir() && level.getBlockState(at.below()).is(BlockTags.DIRT) && copy.canSurvive(level, at)) {
            level.setBlock(at, copy, Block.UPDATE_ALL);
        }
    }

    // ---- Pollen falling from a tagged bee ----

    /** How often (ticks) a tagged bee carrying nectar drops pollen on what's below it. */
    public static final int POLLEN_DROP_TICKS = 60;
    /** How far below a bee its pollen can land. */
    public static final int POLLEN_DROP_REACH = 4;

    /**
     * A tagged bee carrying nectar drops pollen now and then: its happiness (care %) is the chance it bone-meals the
     * block it lands on (a crop, grass, a sapling... anything bone meal works on).
     */
    @SubscribeEvent
    public static void onBeeTick(net.neoforged.neoforge.event.tick.EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof Bee bee) || !(bee.level() instanceof ServerLevel level)) return;
        if ((bee.tickCount + bee.getId()) % POLLEN_DROP_TICKS != 0 || !bee.hasNectar()) return;
        com.mowmaster.projectcookbook.Husbandry.AnimalCare care = com.mowmaster.projectcookbook.Husbandry.HusbandryEvents.care(bee);
        if (care == null || level.getRandom().nextInt(100) >= care.care()) return;
        BlockPos at = bee.blockPosition();
        for (int i = 0; i <= POLLEN_DROP_REACH; i++, at = at.below()) {
            BlockState state = level.getBlockState(at);
            if (state.isAir()) continue;
            if (state.getBlock() instanceof net.minecraft.world.level.block.BonemealableBlock
                    && net.minecraft.world.item.BoneMealItem.growCrop(new ItemStack(Items.BONE_MEAL), level, at)) {
                level.levelEvent(net.minecraft.world.level.block.LevelEvent.PARTICLES_AND_SOUND_PLANT_GROWTH, at, 15);
            }
            return;
        }
    }

    // ---- Harvesting ----

    @SubscribeEvent
    public static void onHarvest(PlayerInteractEvent.RightClickBlock event) {
        ItemStack stack = event.getItemStack();
        boolean bottle = stack.is(Items.GLASS_BOTTLE);
        boolean shears = stack.is(Items.SHEARS);
        if (!bottle && !shears) return;
        Level level = event.getLevel();
        BlockPos pos = event.getPos();
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof BeehiveBlock hive) || state.getValue(BeehiveBlock.HONEY_LEVEL) < BeehiveBlock.MAX_HONEY_LEVELS) return;

        if (level instanceof ServerLevel server) {
            Player player = event.getEntity();
            HiveConditions conditions = HiveConditions.of(level, pos);
            int quality = conditions.quality();
            int extra = 0;
            if (conditions.calm()) {
                int chances = Skills.level(player, Skill.APIARIST) / 3;
                for (int i = 0; i < chances; i++) if (server.getRandom().nextBoolean()) extra++;
            }
            if (bottle) {
                int bottles = Math.min(1 + extra, player.getAbilities().instabuild ? 1 + extra : stack.getCount());
                ItemStack honey = honey(conditions, quality, player, bottles);
                stack.consume(bottles, player);
                if (!player.getInventory().add(honey)) Block.popResource(level, pos.above(), honey);
                level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 1.0F, 1.0F);
                level.gameEvent(player, GameEvent.FLUID_PICKUP, pos);
            } else {
                ItemStack combs = Skills.cap(QualityHelper.withLevel(new ItemStack(Items.HONEYCOMB, COMBS + extra), quality), player, Skill.APIARIST);
                Block.popResource(level, pos, combs);
                stack.hurtAndBreak(1, player, event.getHand());
                level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BEEHIVE_SHEAR, SoundSource.BLOCKS, 1.0F, 1.0F);
                level.gameEvent(player, GameEvent.SHEAR, pos);
            }
            Skills.award(player, Skill.APIARIST, 2 + (conditions.calm() ? 1 : 0) + (conditions.flower() != null ? 1 : 0));
            if (conditions.angry()) {
                hive.releaseBeesAndResetHoneyLevel(level, state, pos, player, BeehiveBlockEntity.BeeReleaseStatus.EMERGENCY);
            } else {
                hive.resetHoneyLevel(level, state, pos);
            }
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
    }

    /** Honey from a hive: its flower's (if one kind), at its quality capped by the harvester's skill. */
    private static ItemStack honey(HiveConditions conditions, int quality, Player player, int count) {
        ItemStack honey = new ItemStack(Items.HONEY_BOTTLE, count);
        Identifier flower = conditions.flower();
        if (flower != null) FlowerHoney.withFlower(honey, flower);
        return Skills.cap(QualityHelper.withLevel(honey, quality), player, Skill.APIARIST);
    }

    /** A hive broken: forget it. */
    @SubscribeEvent
    public static void onHiveBroken(net.neoforged.neoforge.event.level.BlockDropsEvent event) {
        if (event.getState().getBlock() instanceof BeehiveBlock) HiveRecords.remove(event.getLevel(), event.getPos());
    }

    // ---- Drinking flower honey ----

    @SubscribeEvent
    public static void onDrink(LivingEntityUseItemEvent.Finish event) {
        if (event.getEntity().level().isClientSide() || !event.getItem().is(Items.HONEY_BOTTLE)) return;
        FlowerHoney.drink(event.getEntity(), event.getItem());
    }
}
