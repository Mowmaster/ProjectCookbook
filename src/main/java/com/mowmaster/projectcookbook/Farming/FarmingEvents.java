package com.mowmaster.projectcookbook.Farming;

import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Quality.QualityHelper;
import com.mowmaster.projectcookbook.Quality.QualityTool;
import com.mowmaster.projectcookbook.Registry.PCDataMaps;
import com.mowmaster.projectcookbook.Skills.Skill;
import com.mowmaster.projectcookbook.Skills.Skills;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.minecraft.tags.ItemTags;

import java.util.ArrayList;
import java.util.List;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.event.level.BlockEvent;

/**
 * Soil in play: tilling records the hoe's quality cap in the soil; harvesting a grown crop gives its produce a quality
 * from the soil (Soil) and takes nutrients out; fertilizers (projectcookbook:fertilizers) put them back.
 */
@EventBusSubscriber(modid = PCReferences.MODID)
public final class FarmingEvents {
    private FarmingEvents() {}

    /** Tilling: the soil remembers the best quality its hoe allows. */
    /** A hoe used on a block this tick: checked once the tick is over, in case it was tilled. */
    private record Tilling(ServerLevel level, BlockPos pos, int tilth) {}

    private static final List<Tilling> TILLING = new ArrayList<>();

    /**
     * Tilling (26.3 tills through the hoe's data-driven block transformer, with no tool event): a hoe used on a block
     * that isn't farmland yet is noted, and if it's farmland at the end of the tick, the soil remembers the best
     * quality its hoe allows (the hoe's quality cap).
     */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onUseHoe(PlayerInteractEvent.RightClickBlock event) {
        ItemStack stack = event.getItemStack();
        if (event.isCanceled() || !stack.is(ItemTags.HOES) || !(event.getLevel() instanceof ServerLevel level)) return;
        if (Soil.isFarmland(level.getBlockState(event.getPos()))) return;
        QualityTool hoe = QualityHelper.getTool(stack);
        TILLING.add(new Tilling(level, event.getPos().immutable(), hoe != null ? hoe.maxLevel() : SoilData.DEFAULT_TILTH));
    }

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (TILLING.isEmpty() || !(event.getLevel() instanceof ServerLevel level)) return;
        TILLING.removeIf(tilling -> {
            if (tilling.level() != level) return false;
            if (Soil.isFarmland(level.getBlockState(tilling.pos()))) Soil.update(level, tilling.pos(), soil -> soil.withTilth(tilling.tilth()));
            return true;
        });
    }

    /** Harvest: grown crops' produce (not their seeds) gets a quality from the soil, which gives up nutrients. */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onHarvest(BlockDropsEvent event) {
        if (event.isCanceled()) return;
        BlockState state = event.getState();
        if (!(state.getBlock() instanceof CropBlock crop) || !crop.isMaxAge(state)) return;
        ServerLevel level = event.getLevel();
        BlockPos farmland = event.getPos().below();
        if (!Soil.isFarmland(level.getBlockState(farmland))) return;

        Player player = event.getBreaker() instanceof Player breaker ? breaker : null;
        SoilData soil = Soil.get(level, farmland);
        int quality = Soil.harvestQuality(soil, crop, level.getBlockState(farmland), player);
        for (ItemEntity drop : event.getDrops()) {
            ItemStack stack = drop.getItem();
            if (stack.is(Tags.Items.SEEDS)) continue;
            drop.setItem(QualityHelper.withLevel(stack.copy(), quality));
        }
        Soil.update(level, farmland, current -> Soil.afterHarvest(current, crop, Soil.today(level)));
    }

    /** Fertilizer on farmland, or on a crop (its farmland): adds its nutrients. */
    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        ItemStack stack = event.getItemStack();
        Fertilizer fertilizer = stack.isEmpty() ? null : stack.typeHolder().getData(PCDataMaps.FERTILIZERS);
        if (fertilizer == null) return;
        Player player = event.getEntity();
        if (fertilizer.sneak() && !player.isSecondaryUseActive()) return;
        Level level = event.getLevel();
        BlockPos farmland = Soil.farmlandAt(level, event.getPos());
        if (farmland == null) return;

        if (level instanceof ServerLevel serverLevel) {
            Soil.update(serverLevel, farmland, soil -> soil.add(fertilizer.nitrogen(), fertilizer.phosphorus(), fertilizer.potassium()));
            stack.consume(1, player);
            Skills.award(player, Skill.FARMING, 1);
            serverLevel.playSound(null, farmland, SoundEvents.COMPOSTER_FILL_SUCCESS, SoundSource.BLOCKS, 0.8F, 1.0F);
            serverLevel.sendParticles(ParticleTypes.HAPPY_VILLAGER, farmland.getX() + 0.5, farmland.getY() + 1.05, farmland.getZ() + 0.5, 6, 0.3, 0.05, 0.3, 0.0);
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
    }
}
