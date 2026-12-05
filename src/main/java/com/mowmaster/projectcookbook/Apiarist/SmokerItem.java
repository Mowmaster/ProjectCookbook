package com.mowmaster.projectcookbook.Apiarist;

import com.mowmaster.mowlib.reading.IReadableItem;
import com.mowmaster.mowlib.reading.ReadingPaper;
import com.mowmaster.projectcookbook.PCReferences;
import org.jspecify.annotations.Nullable;
import com.mowmaster.projectcookbook.Registry.PCDataComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BeehiveBlock;

/**
 * A bee smoker, in tiers (SmokerTier): fuelled with wood chips (click them onto it in your inventory, or hold them in
 * your other hand and use it), each puff smokes a hive (or an apiary) for a while, so harvesting it doesn't anger the
 * bees. Held, it shows how the hive you look at is doing on the reading HUD (HiveReadings).
 */
public class SmokerItem extends Item implements IReadableItem {
    /** Puffs of smoke a wood chip gives. */
    public static final int PUFFS_PER_CHIP = 2;

    private final SmokerTier tier;

    public SmokerItem(SmokerTier tier, Properties properties) {
        super(properties);
        this.tier = tier;
    }

    public SmokerTier tier() {
        return tier;
    }

    public static int fuel(ItemStack stack) {
        return stack.getOrDefault(PCDataComponents.SMOKER_FUEL.get(), 0);
    }

    private static void setFuel(ItemStack stack, int fuel) {
        stack.set(PCDataComponents.SMOKER_FUEL.get(), Math.max(0, fuel));
    }

    private static boolean isChips(ItemStack stack) {
        return stack.getItem() instanceof com.mowmaster.projectcookbook.Arborist.WoodChipsItem;
    }

    /** Loads chips into it, as many as fit; returns how many it took. */
    public int load(ItemStack smoker, ItemStack chips) {
        int room = (tier.capacity() - fuel(smoker)) / PUFFS_PER_CHIP;
        int taken = Math.min(room, chips.getCount());
        if (taken <= 0) return 0;
        setFuel(smoker, fuel(smoker) + taken * PUFFS_PER_CHIP);
        chips.shrink(taken);
        return taken;
    }

    /** Clicking wood chips onto it in an inventory fuels it. */
    @Override
    public boolean overrideOtherStackedOnMe(ItemStack stack, ItemStack other, Slot slot, ClickAction action, Player player, SlotAccess access) {
        if (action != ClickAction.SECONDARY || !isChips(other)) return false;
        if (load(stack, other) > 0) player.playSound(SoundEvents.BUNDLE_INSERT, 0.8F, 1.0F);
        return true;
    }

    /** With wood chips in the other hand: loads them. */
    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack other = player.getItemInHand(hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
        if (!isChips(other)) return InteractionResult.PASS;
        if (!level.isClientSide() && load(player.getItemInHand(hand), other) > 0) {
            level.playSound(null, player.blockPosition(), SoundEvents.BUNDLE_INSERT, SoundSource.PLAYERS, 0.8F, 1.0F);
        }
        return InteractionResult.SUCCESS;
    }

    /** Used on a hive (or apiary): a puff of smoke calms it for the tier's time. */
    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        if (!(level.getBlockState(pos).getBlock() instanceof BeehiveBlock) && !Smokable.is(level, pos)) return InteractionResult.PASS;
        ItemStack stack = context.getItemInHand();
        Player player = context.getPlayer();
        if (fuel(stack) <= 0) {
            if (player != null && !level.isClientSide()) player.sendOverlayMessage(Component.translatable("smoker." + PCReferences.MODID + ".no_fuel"));
            return InteractionResult.FAIL;
        }
        if (level instanceof ServerLevel server) {
            BlockPos hive = Smokable.hiveFor(level, pos);
            HiveRecords.smoke(level, hive, level.getGameTime() + tier.smokeTicks());
            if (player == null || !player.getAbilities().instabuild) setFuel(stack, fuel(stack) - 1);
            server.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 6, 0.3, 0.2, 0.3, 0.01);
            server.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.4F, 1.6F);
            if (player != null && level.getBlockState(hive).getBlock() instanceof BeehiveBlock) {
                player.sendOverlayMessage(Component.translatable("smoker." + PCReferences.MODID + ".smoked", tier.smokeTicks() / 20));
                // A better smoker in good enough hands expands the hive to house more bees
                ExpandedHiveBlock.upgrade(level, hive, player, tier);
            }
        }
        return InteractionResult.SUCCESS;
    }

    // ---- The reading HUD: the hive being looked at (HiveReadings) ----

    @Override
    public @Nullable ReadingPaper read(ItemStack stack, Level level, Player player) {
        java.util.List<Component> lines = new java.util.ArrayList<>();
        lines.add(Component.translatable("tooltip." + PCReferences.MODID + ".smoker_fuel", fuel(stack), tier.capacity()).withStyle(net.minecraft.ChatFormatting.GRAY));
        lines.addAll(HiveReadings.linesFor(HiveReadings.lookedAt(player)));
        return ReadingPaper.of(lines);
    }

    @Override
    public boolean readWhenHeld(ItemStack stack) {
        return true;
    }

    // ---- The fuel as a bar ----

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return true;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(13.0F * fuel(stack) / tier.capacity());
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return 0x8C8C8C;
    }
}
