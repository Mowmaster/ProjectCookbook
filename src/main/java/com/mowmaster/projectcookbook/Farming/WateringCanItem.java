package com.mowmaster.projectcookbook.Farming;

import com.mowmaster.mowlib.reading.IReadableItem;
import com.mowmaster.mowlib.reading.ReadingPaper;
import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Registry.PCDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import com.mowmaster.projectcookbook.Skills.Skill;
import com.mowmaster.projectcookbook.Skills.Skills;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import java.util.ArrayList;
import java.util.List;

/**
 * A watering can (wood to netherite). Right-click water to fill it a bucket at a time (the water stays); right-click
 * farmland (or a crop on it) to water an area: the hoes' areas (1x1 wood, 3x3 stone, 5x5 copper, 7x7 iron, 9x9 gold and
 * netherite), 100 mB a block for 10 water, skipping soil that's already full. It holds 9 waterings of its area,
 * rounded up to a bucket (netherite: 100 buckets). Sneak to place it; placed, pipes can fill it (WateringCanBlockEntity).
 */
public class WateringCanItem extends BlockItem implements IReadableItem, com.mowmaster.projectcookbook.Hud.IToolHud {
    public static final int BUCKET = 1000;
    public static final int MB_PER_BLOCK = 100;
    public static final int WATER_PER_BLOCK = 10;

    private final int radius;
    private final int capacity;

    public WateringCanItem(Block block, int radius, int buckets, Properties properties) {
        super(block, properties);
        this.radius = radius;
        this.capacity = buckets * BUCKET;
    }

    public int radius() {
        return radius;
    }

    public int capacity() {
        return capacity;
    }

    public static int water(ItemStack stack) {
        return stack.getOrDefault(PCDataComponents.WATER.get(), 0);
    }

    /** Sets the water in a can, and the fill level its model shows (also the placed can's). */
    public static void setWater(ItemStack stack, int amount) {
        if (!(stack.getItem() instanceof WateringCanItem can)) return;
        int water = Mth.clamp(amount, 0, can.capacity);
        stack.set(PCDataComponents.WATER.get(), water);
        stack.set(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY.with(WateringCanBlock.LEVEL, WateringCanBlock.levelFor(water, can.capacity)));
    }

    /** The soil (farmland or fertilizer blocks) a can (or a Cookbook hoe, of this radius) affects around a centre. */
    public static List<BlockPos> area(Level level, BlockPos center, int radius) {
        List<BlockPos> area = new ArrayList<>();
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                BlockPos pos = center.offset(dx, 0, dz);
                if (Soil.isSoil(level.getBlockState(pos))) area.add(pos);
            }
        }
        return area;
    }

    /** The water source block the player is looking at, or null. */
    private static BlockPos lookedAtWater(Level level, Player player) {
        BlockHitResult hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.SOURCE_ONLY);
        if (hit.getType() != HitResult.Type.BLOCK) return null;
        BlockPos pos = hit.getBlockPos();
        return level.getFluidState(pos).is(FluidTags.WATER) && level.getFluidState(pos).isSource() ? pos : null;
    }

    private InteractionResult fill(Level level, Player player, ItemStack stack, BlockPos water) {
        if (water(stack) >= capacity) return InteractionResult.FAIL;
        if (!level.isClientSide()) {
            setWater(stack, water(stack) + BUCKET);
            level.playSound(null, water, SoundEvents.BUCKET_FILL, SoundSource.PLAYERS, 1.0F, 1.0F);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        BlockPos water = lookedAtWater(level, player);
        return water != null ? fill(level, player, player.getItemInHand(hand), water) : InteractionResult.PASS;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null || player.isSecondaryUseActive()) return super.useOn(context);
        Level level = context.getLevel();
        ItemStack stack = context.getItemInHand();
        BlockPos water = lookedAtWater(level, player);
        if (water != null) return fill(level, player, stack, water);
        BlockPos farmland = Soil.farmlandAt(level, context.getClickedPos());
        if (farmland == null) return InteractionResult.PASS;
        if (water(stack) < MB_PER_BLOCK) return InteractionResult.FAIL;
        if (level instanceof ServerLevel server) {
            int watered = waterArea(server, farmland, stack);
            if (watered > 0) {
                level.playSound(null, farmland, SoundEvents.GENERIC_SPLASH, SoundSource.PLAYERS, 0.4F, 1.4F);
                Skills.award(player, Skill.FARMING, 1);
            }
        }
        return InteractionResult.SUCCESS;
    }

    /** Waters each block of farmland in the area that isn't full, while the can lasts. Returns how many it watered. */
    private int waterArea(ServerLevel level, BlockPos center, ItemStack stack) {
        int water = water(stack);
        int watered = 0;
        for (BlockPos pos : area(level, center, radius)) {
            if (water < MB_PER_BLOCK) break;
            SoilData soil = Soil.get(level, pos);
            BlockState state = level.getBlockState(pos);
            if (soil != null) {
                if (soil.water() >= SoilData.MAX) continue;
                Soil.update(level, pos, current -> current.addWater(WATER_PER_BLOCK));
            } else {
                if (!state.hasProperty(FarmlandBlock.MOISTURE) || state.getValue(FarmlandBlock.MOISTURE) >= FarmlandBlock.MAX_MOISTURE) continue;
                level.setBlock(pos, state.setValue(FarmlandBlock.MOISTURE, FarmlandBlock.MAX_MOISTURE), Block.UPDATE_CLIENTS);
            }
            water -= MB_PER_BLOCK;
            watered++;
            level.sendParticles(ParticleTypes.SPLASH, pos.getX() + 0.5, pos.getY() + 1.05, pos.getZ() + 0.5, 4, 0.25, 0.05, 0.25, 0.0);
        }
        setWater(stack, water);
        return watered;
    }

    /** "Water: 3.4 / 9 buckets" */
    public static Component waterLine(ItemStack stack) {
        int capacity = stack.getItem() instanceof WateringCanItem can ? can.capacity : BUCKET;
        return Component.translatable("tooltip." + PCReferences.MODID + ".watering_can",
                String.format("%.1f", water(stack) / (float) BUCKET), capacity / BUCKET).withStyle(ChatFormatting.AQUA);
    }

    // ---- Held: its water and the soil being looked at, on the reading HUD ----

    @Override
    public @org.jspecify.annotations.Nullable ReadingPaper read(ItemStack stack, Level level, Player player) {
        if (com.mowmaster.projectcookbook.Hud.ToolHud.compact(player, HUD_KEY)) return null;
        List<Component> lines = new ArrayList<>();
        lines.add(waterLine(stack));
        lines.addAll(SoilReadings.lookedAtLines(player));
        return ReadingPaper.of(lines);
    }

    @Override
    public boolean readWhenHeld(ItemStack stack) {
        // Not in compact mode: then nothing of it on the left (not even its tooltip)
        return com.mowmaster.projectcookbook.Hud.ToolHud.paperShown(HUD_KEY);
    }

    // ---- The bar under the item: how full it is ----

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return water(stack) > 0;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(13.0F * water(stack) / capacity);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return 0x3F76E4;
    }

    // ---- Compact HUD (Hud/ToolHud: MowLib's activate key flips this kind of tool between the paper and the top HUD) ----

    public static final String HUD_KEY = "farming";

    @Override
    public String hudKey() {
        return HUD_KEY;
    }

    @Override
    public @org.jspecify.annotations.Nullable List<com.mowmaster.projectcookbook.Hud.HudLine> compact(ItemStack stack, Level level, Player player) {
        var soil = SoilReadings.lookedAtCompactLines(player);
        return soil.isEmpty() ? null : soil;
    }
}
