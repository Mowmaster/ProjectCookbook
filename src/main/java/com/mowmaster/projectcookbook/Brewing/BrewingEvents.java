package com.mowmaster.projectcookbook.Brewing;

import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Registry.PCMobEffects;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

/** Lifesteal from aged drinks: an attacker with it heals for part of the damage it deals. Hops rhizomes and grape cuttings from grass. */
@EventBusSubscriber(modid = PCReferences.MODID)
public final class BrewingEvents {
    private BrewingEvents() {}

    @SubscribeEvent
    public static void onDamage(LivingDamageEvent.Post event) {
        if (!(event.getSource().getEntity() instanceof LivingEntity attacker) || attacker.level().isClientSide()) return;
        MobEffectInstance lifesteal = attacker.getEffect(PCMobEffects.LIFESTEAL);
        if (lifesteal == null || event.getInflictedDamage() <= 0) return;
        attacker.heal(event.getInflictedDamage() * LifestealEffect.PER_LEVEL * (lifesteal.getAmplifier() + 1));
    }

    /** Chance breaking grass or a fern (not with shears) also drops a hops rhizome, or each grape cutting. */
    public static final float RHIZOME_CHANCE = 1.0F / 40.0F;
    public static final float CUTTING_CHANCE = 1.0F / 80.0F;

    @SubscribeEvent
    public static void onGrassBroken(net.neoforged.neoforge.event.level.BlockDropsEvent event) {
        if (event.isCanceled()) return;
        net.minecraft.world.level.block.state.BlockState state = event.getState();
        boolean grass = state.is(net.minecraft.world.level.block.Blocks.SHORT_GRASS) || state.is(net.minecraft.world.level.block.Blocks.TALL_GRASS)
                || state.is(net.minecraft.world.level.block.Blocks.FERN) || state.is(net.minecraft.world.level.block.Blocks.LARGE_FERN);
        if (!grass || event.getTool().is(net.minecraft.world.item.Items.SHEARS)) return;
        // Only once the player has found the mod (the cookbook, or one of its tools)
        if (!com.mowmaster.projectcookbook.Hud.Discovery.foundBy(event.getBreaker())) return;
        net.minecraft.util.RandomSource random = event.getLevel().getRandom();
        float roll = random.nextFloat();
        net.minecraft.world.item.Item found;
        if (roll < RHIZOME_CHANCE) found = com.mowmaster.projectcookbook.Registry.PCBrewing.HOPS_RHIZOME.get();
        else if (roll < RHIZOME_CHANCE + CUTTING_CHANCE) found = com.mowmaster.projectcookbook.Registry.PCBrewing.RED_GRAPE_CUTTING.get();
        else if (roll < RHIZOME_CHANCE + 2 * CUTTING_CHANCE) found = com.mowmaster.projectcookbook.Registry.PCBrewing.WHITE_GRAPE_CUTTING.get();
        else return;
        net.minecraft.core.BlockPos pos = event.getPos();
        net.minecraft.world.entity.item.ItemEntity drop = new net.minecraft.world.entity.item.ItemEntity(event.getLevel(), pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                new net.minecraft.world.item.ItemStack(found));
        drop.setDefaultPickUpDelay();
        event.getDrops().add(drop);
    }

    /** Sneak and right-click the top of a block with a plain glass bottle: sets it down (BottleEntity), like our bottles. */
    @SubscribeEvent
    public static void onPlaceGlassBottle(net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock event) {
        net.minecraft.world.entity.player.Player player = event.getEntity();
        if (!event.getItemStack().is(net.minecraft.world.item.Items.GLASS_BOTTLE) || !player.isSecondaryUseActive()
                || event.getFace() != net.minecraft.core.Direction.UP) return;
        net.minecraft.world.InteractionResult result = BottleEntity.place(new net.minecraft.world.item.context.UseOnContext(player, event.getHand(), event.getHitVec()));
        if (result.consumesAction()) {
            event.setCanceled(true);
            event.setCancellationResult(result);
        }
    }
}
