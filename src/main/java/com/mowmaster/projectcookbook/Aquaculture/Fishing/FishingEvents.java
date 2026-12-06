package com.mowmaster.projectcookbook.Aquaculture.Fishing;

import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Registry.PCAttachments;
import com.mowmaster.projectcookbook.Skills.Skill;
import com.mowmaster.projectcookbook.Skills.Skills;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemFishedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.jspecify.annotations.Nullable;

/**
 * Fishing with our rods (TieredRodItem):
 * <ul>
 * <li>Bait: one used per cast, from a tackle box first, then the off hand, then the inventory.</li>
 * <li>A fish that bites isn't handed over: it's fought in (FishFight). Keep it in the catch zone: hold right-click
 *     to lift the zone, let go to let it sink. In the zone the catch meter fills; out of it, it drains, and empty, the
 *     fish is gone. Haul the zone against the top too long and the line snaps. Landed, it's alive, flopping at your
 *     feet: kill it for its carcass (with a butcher's knife) or bucket it.</li>
 * <li>Treasure and junk come up as vanilla's do. Higher Aquaculturist levels make fights easier.</li>
 * </ul>
 */
@EventBusSubscriber(modid = PCReferences.MODID)
public final class FishingEvents {
    private FishingEvents() {}

    private static final String KEY = "fishing." + PCReferences.MODID + ".";

    /** Takes one bait for a cast: a tackle box's first, then the off hand, then anywhere in the inventory. */
    public static ItemStack takeBait(Player player) {
        var inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.getItem() instanceof TackleBoxItem) {
                ItemStack bait = TackleBoxItem.useOne(stack);
                if (!bait.isEmpty()) return bait;
            }
        }
        ItemStack offhand = player.getOffhandItem();
        if (TackleBoxItem.isBait(offhand)) return take(offhand, player);
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (TackleBoxItem.isBait(stack)) return take(stack, player);
        }
        return ItemStack.EMPTY;
    }

    private static ItemStack take(ItemStack stack, Player player) {
        ItemStack one = stack.copyWithCount(1);
        if (!player.getAbilities().instabuild) stack.shrink(1);
        return one;
    }

    /** The living fish a fished item comes up as, if it's one (cod, salmon, tropical fish, pufferfish). */
    public static @Nullable EntityType<?> fishFor(ItemStack caught) {
        if (caught.is(Items.COD)) return net.minecraft.world.entity.EntityTypes.COD;
        if (caught.is(Items.SALMON)) return net.minecraft.world.entity.EntityTypes.SALMON;
        if (caught.is(Items.TROPICAL_FISH)) return net.minecraft.world.entity.EntityTypes.TROPICAL_FISH;
        if (caught.is(Items.PUFFERFISH)) return net.minecraft.world.entity.EntityTypes.PUFFERFISH;
        return null;
    }

    /** A bite on one of our rods: a fish is fought in; anything else comes up as usual. */
    @SubscribeEvent
    public static void onFished(ItemFishedEvent event) {
        Player player = event.getEntity();
        if (player.level().isClientSide() || !(player.getMainHandItem().getItem() instanceof TieredRodItem || player.getOffhandItem().getItem() instanceof TieredRodItem)) return;
        for (ItemStack caught : event.getDrops()) {
            if (fishFor(caught) == null) continue;
            event.setCanceled(true);
            FishFight fight = player.getData(PCAttachments.FISH_FIGHT);
            ItemStack rodStack = player.getMainHandItem().getItem() instanceof TieredRodItem ? player.getMainHandItem() : player.getOffhandItem();
            RodTier tier = ((TieredRodItem) rodStack.getItem()).tier();
            float skill = Math.min(1.0F, (float) Skills.level(player, Skill.AQUACULTURIST) / Skills.MAX_LEVEL);
            fight.start(BuiltInRegistries.ITEM.getKey(caught.getItem()), FishProfile.of(caught), event.getHookEntity().position(), tier, skill);
            player.syncData(PCAttachments.FISH_FIGHT);
            player.sendOverlayMessage(Component.translatable(KEY + "hooked"));
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.FISHING_BOBBER_SPLASH, SoundSource.NEUTRAL, 1.0F, 1.0F);
            return;
        }
    }

    /** The fight, a tick at a time (server), while there's a fish on the line. */
    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (!(player.level() instanceof ServerLevel level)) return;
        FishFight fight = player.getExistingDataOrNull(PCAttachments.FISH_FIGHT);
        if (fight == null || !fight.active()) return;
        InteractionHand hand = player.getMainHandItem().getItem() instanceof TieredRodItem ? InteractionHand.MAIN_HAND
                : player.getOffhandItem().getItem() instanceof TieredRodItem ? InteractionHand.OFF_HAND : null;
        if (hand == null) {
            // Put the rod away: the fish is gone
            end(player, fight, "lost");
            return;
        }
        ItemStack rod = player.getItemInHand(hand);
        RodTier tier = ((TieredRodItem) rod.getItem()).tier();
        boolean reeling = player.isUsingItem() && player.getUseItem() == rod;
        int level_ = Skills.level(player, Skill.AQUACULTURIST);
        float difficulty = 1.0F - 0.5F * Math.min(1.0F, (float) level_ / Skills.MAX_LEVEL);
        fight.step(reeling, difficulty, tier, player.getRandom());

        if (fight.snapped()) {
            rod.hurtAndBreak(5, player, hand.asEquipmentSlot());
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ITEM_BREAK.value(), SoundSource.PLAYERS, 0.8F, 1.4F);
            end(player, fight, "snapped");
        } else if (fight.escaped()) {
            end(player, fight, "escaped");
        } else if (fight.landed()) {
            land(level, player, fight);
            rod.hurtAndBreak(1, player, hand.asEquipmentSlot());
            Skills.award(player, Skill.AQUACULTURIST, 3);
            end(player, fight, "landed");
        } else {
            player.syncData(PCAttachments.FISH_FIGHT);
            if (reeling && fight.tick() % 6 == 0) level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.FISHING_BOBBER_RETRIEVE, SoundSource.PLAYERS, 0.3F, 1.2F + fight.strain() * 0.8F);
        }
    }

    private static void end(Player player, FishFight fight, String how) {
        fight.stop();
        player.syncData(PCAttachments.FISH_FIGHT);
        player.stopUsingItem();
        player.sendOverlayMessage(Component.translatable(KEY + how));
    }

    /** Landed: the fish, alive, at the player's feet (pulled out of the water toward them). */
    private static void land(ServerLevel level, Player player, FishFight fight) {
        var item = BuiltInRegistries.ITEM.getValue(fight.fish());
        EntityType<?> type = fishFor(new ItemStack(item));
        if (type == null) return;
        Entity fish = type.create(level, EntitySpawnReason.TRIGGERED);
        if (fish == null) {
            ItemStack drop = new ItemStack(item);
            if (!player.getInventory().add(drop)) player.spawnAtLocation(level, drop);
            return;
        }
        Vec3 from = fight.hookPos().equals(Vec3.ZERO) ? player.position() : fight.hookPos();
        fish.snapTo(from.x, from.y, from.z, level.getRandom().nextFloat() * 360.0F, 0.0F);
        Vec3 toward = player.position().subtract(from);
        fish.setDeltaMovement(toward.x * 0.1, toward.y * 0.1 + Math.sqrt(Math.sqrt(toward.length())) * 0.08, toward.z * 0.1);
        level.addFreshEntity(fish);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.FISHING_BOBBER_SPLASH, SoundSource.NEUTRAL, 1.0F, 1.2F);
    }
}
