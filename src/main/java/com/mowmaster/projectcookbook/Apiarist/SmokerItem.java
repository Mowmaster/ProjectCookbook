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
 * bees. Held, it shows how the hive you look at is doing on the reading HUD (HiveReadings), or a bee's care.
 */
public class SmokerItem extends Item implements IReadableItem, com.mowmaster.projectcookbook.Hud.IToolHud {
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
        if (!smokable(level, pos)) return InteractionResult.PASS;
        ItemStack stack = context.getItemInHand();
        Player player = context.getPlayer();
        if (fuel(stack) <= 0) {
            if (player != null && !level.isClientSide()) player.sendOverlayMessage(Component.translatable("smoker." + PCReferences.MODID + ".no_fuel"));
            return InteractionResult.FAIL;
        }
        if (level instanceof ServerLevel server) {
            BlockPos hive = puff(server, pos, stack, player == null || !player.getAbilities().instabuild);
            if (player != null && level.getBlockState(hive).getBlock() instanceof BeehiveBlock) {
                player.sendOverlayMessage(Component.translatable("smoker." + PCReferences.MODID + ".smoked", tier.smokeTicks() / 20));
                // A better smoker in good enough hands expands the hive to house more bees
                ExpandedHiveBlock.upgrade(level, hive, player, tier);
            }
        }
        return InteractionResult.SUCCESS;
    }

    /** Whether a block can be smoked: a hive, or an apiary under one. */
    public static boolean smokable(Level level, BlockPos pos) {
        return level.getBlockState(pos).getBlock() instanceof BeehiveBlock || Smokable.is(level, pos);
    }

    /** A puff of smoke into a hive (or the hive an apiary serves): calm for the tier's time. Returns the hive. */
    public BlockPos puff(ServerLevel level, BlockPos pos, ItemStack stack, boolean useFuel) {
        BlockPos hive = Smokable.hiveFor(level, pos);
        HiveRecords.smoke(level, hive, level.getGameTime() + tier.smokeTicks());
        if (useFuel) setFuel(stack, fuel(stack) - 1);
        level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 6, 0.3, 0.2, 0.3, 0.01);
        level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.4F, 1.6F);
        return hive;
    }

    /**
     * Dispensers smoke the hive or apiary in front of them with a smoker (using its fuel): automated harvesting stays
     * calm. Only a player's smoking expands hives.
     */
    public static void registerDispensing() {
        for (var smoker : com.mowmaster.projectcookbook.Registry.PCApiarist.smokers()) {
            net.minecraft.world.level.block.DispenserBlock.registerBehavior(smoker.get(), new net.minecraft.core.dispenser.OptionalDispenseItemBehavior() {
                @Override
                protected ItemStack execute(net.minecraft.core.dispenser.BlockSource source, ItemStack stack) {
                    BlockPos target = source.pos().relative(source.state().getValue(net.minecraft.world.level.block.DispenserBlock.FACING));
                    boolean can = stack.getItem() instanceof SmokerItem item && fuel(stack) > 0 && smokable(source.level(), target);
                    setSuccess(can);
                    if (can) ((SmokerItem) stack.getItem()).puff(source.level(), target, stack, true);
                    return stack;
                }
            });
        }
    }

    // ---- The reading HUD: the hive being looked at (HiveReadings) ----

    @Override
    public @Nullable ReadingPaper read(ItemStack stack, Level level, Player player) {
        if (com.mowmaster.projectcookbook.Hud.ToolHud.compact(player, HUD_KEY)) return null;
        java.util.List<Component> lines = new java.util.ArrayList<>();
        lines.add(Component.translatable("tooltip." + PCReferences.MODID + ".smoker_fuel", fuel(stack), tier.capacity()).withStyle(net.minecraft.ChatFormatting.GRAY));
        // A bee: its care, as the husbandry guide shows other animals'
        net.minecraft.world.entity.animal.Animal bee = com.mowmaster.projectcookbook.Husbandry.GuideToAnimalHusbandryItem.lookedAtLivestock(level, player,
                found -> found instanceof net.minecraft.world.entity.animal.bee.Bee);
        if (bee != null) lines.addAll(com.mowmaster.projectcookbook.Husbandry.GuideToAnimalHusbandryItem.describe(bee));
        else lines.addAll(HiveReadings.linesFor(HiveReadings.lookedAt(player)));
        return ReadingPaper.of(lines);
    }

    @Override
    public boolean readWhenHeld(ItemStack stack) {
        // Not in compact mode: then nothing of it on the left (not even its tooltip)
        return com.mowmaster.projectcookbook.Hud.ToolHud.paperShown(HUD_KEY);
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

    // ---- Compact HUD (Hud/ToolHud: MowLib's activate key flips this kind of tool between the paper and the top HUD) ----

    public static final String HUD_KEY = "apiary";

    @Override
    public String hudKey() {
        return HUD_KEY;
    }

    @Override
    public java.util.@Nullable List<com.mowmaster.projectcookbook.Hud.HudLine> compact(ItemStack stack, Level level, Player player) {
        // A bee: its care; a hive or apiary: its honey, and whether it's been smoked (the server's answer says)
        net.minecraft.world.entity.animal.Animal bee = com.mowmaster.projectcookbook.Husbandry.GuideToAnimalHusbandryItem.lookedAtLivestock(level, player,
                found -> found instanceof net.minecraft.world.entity.animal.bee.Bee);
        if (bee != null) return com.mowmaster.projectcookbook.Husbandry.GuideToAnimalHusbandryItem.compactCreature(bee, false);
        BlockPos hive = HiveReadings.lookedAt(player);
        return hive == null ? null : HiveReadings.compact(level, hive);
    }
}
