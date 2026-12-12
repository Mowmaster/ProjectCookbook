package com.mowmaster.projectcookbook.Aquaculture;

import com.mowmaster.mowlib.reading.IReadableItem;
import com.mowmaster.mowlib.reading.ReadingPaper;
import com.mowmaster.projectcookbook.Husbandry.AnimalCare;
import com.mowmaster.projectcookbook.Husbandry.GuideToAnimalHusbandryItem;
import com.mowmaster.projectcookbook.Husbandry.HusbandryEvents;
import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Registry.PCAquaculture;
import com.mowmaster.projectcookbook.Registry.PCAttachments;
import com.mowmaster.projectcookbook.Registry.PCDataComponents;
import com.mowmaster.projectcookbook.Skills.Skill;
import com.mowmaster.projectcookbook.Skills.Skills;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.fish.AbstractFish;
import net.minecraft.world.entity.animal.turtle.Turtle;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * A landing net: the Aquaculturist's tool. Held, it reads the fish or turtle being looked at on MowLib's reading HUD
 * (its care, feeding, plants, stress, genes); not looking at one, how aquaculture works.
 * <ul>
 * <li>Right-click a fish to scoop it up alive (not killed), with the other hand empty (it takes both hands). With an
 *     empty bucket or a water bucket on you, it goes
 *     straight into a bucket of it (which keeps its care); otherwise it waits in the net.</li>
 * <li>Out of the water in the net it gets more stressed the longer it's kept (STRESS_PER_SECONDS); after
 *     DIES_AFTER_SECONDS it dies. The net buckets it as soon as you have a bucket.</li>
 * <li>Right-click a block with a fish in the net to let it out there.</li>
 * </ul>
 */
public class LandingNetItem extends Item implements IReadableItem, com.mowmaster.projectcookbook.Hud.IToolHud {
    public static final int STRESS_PER_SECONDS = 4;
    public static final int HURT_AFTER_SECONDS = 60;
    public static final int DIES_AFTER_SECONDS = 180;

    public LandingNetItem(Properties properties) {
        super(properties);
    }

    /** Whether a player holds one (MowLib's ReadingSight condition). */
    public static boolean isHeld(Player player) {
        return player.getMainHandItem().is(PCAquaculture.LANDING_NET.get()) || player.getOffhandItem().is(PCAquaculture.LANDING_NET.get());
    }

    public static @Nullable NettedFish netted(ItemStack net) {
        return net.get(PCDataComponents.NETTED_FISH.get());
    }

    // ---- Scooping ----

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (!(target instanceof AbstractFish fish) || !fish.isAlive()) return InteractionResult.PASS;
        // Both hands on the net: the other hand has to be empty
        InteractionHand other = hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
        if (!player.getItemInHand(other).isEmpty()) {
            if (!player.level().isClientSide()) player.sendOverlayMessage(Component.translatable("aquaculture." + PCReferences.MODID + ".net_both_hands"));
            return InteractionResult.FAIL;
        }
        if (netted(stack) != null) {
            if (!player.level().isClientSide()) player.sendOverlayMessage(Component.translatable("aquaculture." + PCReferences.MODID + ".net_full"));
            return InteractionResult.FAIL;
        }
        if (player.level() instanceof ServerLevel server) {
            ItemStack held = player.getItemInHand(hand);
            ItemStack bucket = takeBucket(player);
            if (!bucket.isEmpty()) {
                ItemStack filled = AquacultureEvents.bucketOf(fish);
                if (!player.getInventory().add(filled)) player.spawnAtLocation(server, filled);
            } else {
                held.set(PCDataComponents.NETTED_FISH.get(), NettedFish.of(fish, server.getGameTime()));
            }
            server.playSound(null, fish.getX(), fish.getY(), fish.getZ(), fish.getPickupSound(), SoundSource.NEUTRAL, 1.0F, 1.1F);
            if (HusbandryEvents.care(fish) != null) Skills.award(player, Skill.AQUACULTURIST, 1);
            fish.discard();
        }
        return InteractionResult.SUCCESS;
    }

    /** Takes an empty bucket or a water bucket from a player's inventory (either works for a fish), or returns empty. */
    private static ItemStack takeBucket(Player player) {
        var inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.is(Items.BUCKET) || stack.is(Items.WATER_BUCKET)) {
                ItemStack taken = stack.copyWithCount(1);
                if (!player.getAbilities().instabuild) stack.shrink(1);
                return taken;
            }
        }
        return ItemStack.EMPTY;
    }

    /** While a fish waits in the net: bucket it when there's a bucket; otherwise it slowly suffocates. */
    @Override
    public void inventoryTick(ItemStack stack, ServerLevel level, Entity entity, @Nullable EquipmentSlot slot) {
        super.inventoryTick(stack, level, entity, slot);
        NettedFish fish = netted(stack);
        if (fish == null || level.getGameTime() % 20 != 0 || !(entity instanceof Player player)) return;
        if (fish.secondsOut(level.getGameTime()) >= DIES_AFTER_SECONDS) {
            stack.remove(PCDataComponents.NETTED_FISH.get());
            player.sendOverlayMessage(Component.translatable("aquaculture." + PCReferences.MODID + ".fish_died"));
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.COD_DEATH, SoundSource.NEUTRAL, 0.8F, 1.0F);
            return;
        }
        if (!takeBucket(player).isEmpty()) {
            Entity made = fish.create(level);
            if (made instanceof AbstractFish farmed) {
                stressFor(farmed, fish.secondsOut(level.getGameTime()));
                ItemStack filled = AquacultureEvents.bucketOf(farmed);
                if (!player.getInventory().add(filled)) player.spawnAtLocation(level, filled);
            }
            stack.remove(PCDataComponents.NETTED_FISH.get());
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BUCKET_FILL_FISH, SoundSource.NEUTRAL, 1.0F, 1.0F);
        }
    }

    /** Stress for the time a tagged fish spent out of water in the net (and a hurt day if it was long). */
    private static void stressFor(AbstractFish fish, long secondsOut) {
        AnimalCare care = HusbandryEvents.care(fish);
        if (care == null) return;
        care.addStress((int) (secondsOut / STRESS_PER_SECONDS));
        if (secondsOut >= HURT_AFTER_SECONDS) care.hurt();
    }

    // ---- Letting it out ----

    @Override
    public InteractionResult useOn(UseOnContext context) {
        NettedFish fish = netted(context.getItemInHand());
        if (fish == null) return InteractionResult.PASS;
        Level level = context.getLevel();
        if (level instanceof ServerLevel server) {
            Entity made = fish.create(server);
            if (made instanceof AbstractFish farmed) {
                BlockPos at = context.getClickedPos().relative(context.getClickedFace());
                farmed.snapTo(Vec3.atBottomCenterOf(at), context.getRotation(), 0.0F);
                stressFor(farmed, fish.secondsOut(server.getGameTime()));
                farmed.setPersistenceRequired();
                server.addFreshEntity(farmed);
                if (HusbandryEvents.care(farmed) != null) farmed.syncData(PCAttachments.ANIMAL_CARE);
                server.playSound(null, at, SoundEvents.BUCKET_EMPTY_FISH, SoundSource.NEUTRAL, 1.0F, 1.0F);
            }
            context.getItemInHand().remove(PCDataComponents.NETTED_FISH.get());
        }
        return InteractionResult.SUCCESS;
    }

    // ---- The reading ----

    @Override
    public @Nullable ReadingPaper read(ItemStack stack, Level level, Player player) {
        if (com.mowmaster.projectcookbook.Hud.ToolHud.compact(player, HUD_KEY)) return null;
        List<Component> lines = new ArrayList<>();
        NettedFish inNet = netted(stack);
        if (inNet != null && inNet.entityType() != null) {
            lines.add(Component.translatable("aquaculture." + PCReferences.MODID + ".in_net", inNet.entityType().getDescription(), inNet.secondsOut(level.getGameTime()), DIES_AFTER_SECONDS).withStyle(ChatFormatting.GOLD));
        }
        net.minecraft.world.entity.Mob fish = AquacultureEvents.lookedAtFish(level, player);
        if (fish != null) {
            lines.addAll(AquaReadings.fish(fish));
            return ReadingPaper.of(lines);
        }
        // Turtles, frogs, axolotls and nautiluses: farm animals under Aquaculturist
        Animal turtle = GuideToAnimalHusbandryItem.lookedAtLivestock(level, player, AquacultureEvents::isAquaticAnimal);
        if (turtle != null) {
            lines.addAll(GuideToAnimalHusbandryItem.describe(turtle));
            return ReadingPaper.of(lines);
        }
        // Not looking at a fish: only what's in the net, if anything (how it's used is in the cookbook's Tools)
        return lines.isEmpty() ? null : ReadingPaper.of(lines);
    }

    @Override
    public boolean readWhenHeld(ItemStack stack) {
        // Not in compact mode: then nothing of it on the left (not even its tooltip)
        return com.mowmaster.projectcookbook.Hud.ToolHud.paperShown(HUD_KEY);
    }

    // ---- Compact HUD (Hud/ToolHud: MowLib's activate key flips this kind of tool between the paper and the top HUD) ----

    public static final String HUD_KEY = "aquaculture";

    @Override
    public String hudKey() {
        return HUD_KEY;
    }

    @Override
    public @Nullable List<com.mowmaster.projectcookbook.Hud.HudLine> compact(ItemStack stack, Level level, Player player) {
        net.minecraft.world.entity.Mob fish = AquacultureEvents.lookedAtFish(level, player);
        if (fish != null) return GuideToAnimalHusbandryItem.compactCreature(fish, true);
        Animal turtle = GuideToAnimalHusbandryItem.lookedAtLivestock(level, player, AquacultureEvents::isAquaticAnimal);
        return turtle == null ? null : GuideToAnimalHusbandryItem.compactCreature(turtle, false);
    }
}
