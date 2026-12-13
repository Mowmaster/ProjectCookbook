package com.mowmaster.projectcookbook.Dairy;

import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Quality.QualityHelper;
import com.mowmaster.projectcookbook.Quality.QualityTier;
import com.mowmaster.projectcookbook.Registry.PCBlockEntities;
import com.mowmaster.projectcookbook.Registry.PCDairy;
import net.minecraft.ChatFormatting;
import com.mowmaster.projectcookbook.Skills.Skill;
import com.mowmaster.projectcookbook.Skills.Skills;
import com.mowmaster.mowlib.tint.ITintHolder;
import com.mowmaster.projectcookbook.Arborist.WoodTypes;
import com.mowmaster.projectcookbook.Registry.PCDataComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.level.Level;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * A butter churn's contents: up to MAX_UNITS of cream (sweet: cream bottles; or cultured: sour cream or crème fraîche).
 * A right-click starts it churning: the dasher works up and down by itself (Client/ButterChurnRenderer), one stroke every
 * STROKE_TICKS, and after CHURNS strokes the cream splits into butter (a pat per two units, at least one), which pops
 * out, and buttermilk (a bottle per unit), left in the churn for glass bottles to take. The butter is capped by the
 * Ranching of whoever started it, who also gets the experience.
 */
public class ButterChurnBlockEntity extends BlockEntity implements ITintHolder {
    public static final int MAX_UNITS = 4;
    public static final int CHURNS = 16;
    public static final int STROKE_TICKS = 20;

    private int units;
    private boolean cultured;
    private int qualitySum;
    private int buttermilk;
    private int buttermilkQuality;
    // Churning: started by a player (their Ranching cap and id, for the experience), counted in ticks
    private boolean working;
    private int workTicks;
    private int capLevel = QualityTier.MAX_LEVEL;
    private @Nullable UUID churner;
    /** The wood of the cask it was made from: its colour. */
    private Identifier wood = WoodTypes.MIXED;

    public ButterChurnBlockEntity(BlockPos pos, BlockState state) {
        super(PCBlockEntities.BUTTER_CHURN.get(), pos, state);
    }

    /** Sweet cream: a cream bottle. Cultured: a bowl of sour cream or crème fraîche. */
    public static boolean isCream(ItemStack stack) {
        return stack.is(PCDairy.CREAM.get()) || isCulturedCream(stack);
    }

    public static boolean isCulturedCream(ItemStack stack) {
        return stack.is(PCDairy.SOUR_CREAM.get()) || stack.is(PCDairy.CREME_FRAICHE.get());
    }

    /** Room, nothing left from the last churning, and the same kind of cream as what's in. */
    public boolean canAdd(ItemStack stack) {
        if (!isCream(stack) || working || buttermilk > 0 || units >= MAX_UNITS) return false;
        return units == 0 || cultured == isCulturedCream(stack);
    }

    public void add(ItemStack stack) {
        if (units == 0) cultured = isCulturedCream(stack);
        units++;
        qualitySum += QualityHelper.getLevel(stack);
        changed();
    }

    public int units() {
        return units;
    }

    public int buttermilk() {
        return buttermilk;
    }

    public int quality() {
        return units > 0 ? QualityTier.clampLevel(Math.round((float) qualitySum / units)) : 0;
    }

    public boolean cultured() {
        return cultured;
    }

    public boolean working() {
        return working;
    }

    /** Sets the dasher going. False if there's no cream or it's already churning. */
    public boolean start(Player player) {
        if (units <= 0 || working) return false;
        working = true;
        workTicks = 0;
        capLevel = Skills.qualityCap(player, Skill.RANCHING);
        churner = player.getUUID();
        changed();
        return true;
    }

    public static void tick(Level level, BlockPos pos, BlockState state, ButterChurnBlockEntity churn) {
        if (!churn.working) return;
        churn.workTicks++;
        if (level.isClientSide()) return;
        // A slosh at the bottom of each stroke
        if (churn.workTicks % STROKE_TICKS == 0) {
            level.playSound(null, pos, SoundEvents.HONEY_BLOCK_SLIDE, SoundSource.BLOCKS, 0.6F, 0.8F + level.getRandom().nextFloat() * 0.4F);
            churn.setChanged();
        }
        if (churn.workTicks >= CHURNS * STROKE_TICKS) churn.finish((ServerLevel) level, pos);
    }

    /** The butter comes: it pops out on top, and the buttermilk stays in. */
    private void finish(ServerLevel level, BlockPos pos) {
        int quality = Math.min(quality(), capLevel);
        ItemStack butter = com.mowmaster.projectcookbook.Food.Prepared.mark(QualityHelper.withLevel(new ItemStack(cultured ? PCDairy.CULTURED_BUTTER.get() : PCDairy.BUTTER.get(), Math.max(1, units / 2)), quality));
        buttermilk = units;
        buttermilkQuality = quality;
        units = 0;
        qualitySum = 0;
        working = false;
        workTicks = 0;
        Player player = churner != null ? level.getPlayerByUUID(churner) : null;
        if (player != null) {
            Skills.award(player, Skill.RANCHING, 2);
            if (player.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(pos)) < 64) player.sendOverlayMessage(Component.translatable("churn." + PCReferences.MODID + ".butter_came"));
        }
        churner = null;
        capLevel = QualityTier.MAX_LEVEL;
        Block.popResource(level, pos.above(), butter);
        level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, ItemStackTemplate.fromNonEmptyStack(butter, 1)), pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 8, 0.2, 0.1, 0.2, 0.05);
        level.playSound(null, pos, SoundEvents.HONEY_BLOCK_BREAK, SoundSource.BLOCKS, 0.8F, 1.0F);
        changed();
    }

    /**
     * How far the dasher is lifted, 0 (down) to 1 (up), for drawing: a smooth up-and-down once a stroke while churning.
     */
    public float dasherLift(float partialTick) {
        if (!working) return 0.0F;
        float t = (workTicks + partialTick) / STROKE_TICKS;
        return 0.5F - 0.5F * Mth.cos(t * Mth.TWO_PI);
    }

    /** A bottle of the buttermilk left after churning. */
    public ItemStack takeButtermilk() {
        if (buttermilk <= 0) return ItemStack.EMPTY;
        buttermilk--;
        changed();
        return com.mowmaster.projectcookbook.Food.Prepared.mark(QualityHelper.withLevel(new ItemStack(PCDairy.BUTTERMILK.get()), buttermilkQuality));
    }

    public float progress() {
        return working ? Math.min(1.0F, (float) workTicks / (CHURNS * STROKE_TICKS)) : 0.0F;
    }

    // ---- The dairy thermometer's reading ----

    public List<Component> readings() {
        String key = "churn." + PCReferences.MODID + ".";
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable("block." + PCReferences.MODID + ".butter_churn").withStyle(ChatFormatting.BOLD));
        if (units > 0) {
            lines.add(Component.translatable(key + (cultured ? "cultured" : "sweet"), units, MAX_UNITS).withStyle(ChatFormatting.GOLD));
            if (working) lines.add(Component.translatable(key + "progress", Math.round(progress() * 100)).withStyle(ChatFormatting.YELLOW));
            else lines.add(Component.translatable(key + "ready").withStyle(ChatFormatting.GRAY));
            lines.add(QualityTier.describe(quality()));
        } else if (buttermilk > 0) {
            lines.add(Component.translatable(key + "buttermilk", buttermilk).withStyle(ChatFormatting.GOLD));
        } else {
            lines.add(Component.translatable(key + "empty").withStyle(ChatFormatting.GRAY));
        }
        return lines;
    }

    // ---- Tint: the cask wood's colour ----

    @Override
    public int getColor(int region) {
        return WoodTypes.color(wood);
    }

    @Override
    public void setColor(int region, int color) {
    }

    @Override
    public int getTint(int tintIndex) {
        return WoodTypes.color(wood);
    }

    // ---- The item's wood, in and out ----

    @Override
    protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        wood = components.getOrDefault(PCDataComponents.WOOD.get(), WoodTypes.MIXED);
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        components.set(PCDataComponents.WOOD.get(), wood);
        components.set(DataComponents.DYED_COLOR, new DyedItemColor(WoodTypes.color(wood)));
    }

    private void changed() {
        setChanged();
        if (level != null && !level.isClientSide()) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    // ---- Saving ----

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        units = input.getIntOr("units", 0);
        cultured = input.getBooleanOr("cultured", false);
        qualitySum = input.getIntOr("quality", 0);
        working = input.getBooleanOr("working", false);
        workTicks = input.getIntOr("work_ticks", 0);
        capLevel = input.getIntOr("cap", QualityTier.MAX_LEVEL);
        churner = input.read("churner", UUIDUtil.CODEC).orElse(null);
        Identifier oldWood = wood;
        wood = input.read("wood", Identifier.CODEC).orElse(WoodTypes.MIXED);
        // The client redraws it in its wood's colour
        if (level != null && level.isClientSide() && !wood.equals(oldWood)) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
        buttermilk = input.getIntOr("buttermilk", 0);
        buttermilkQuality = input.getIntOr("buttermilk_quality", 0);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("units", units);
        output.putBoolean("cultured", cultured);
        output.putInt("quality", qualitySum);
        output.putBoolean("working", working);
        output.putInt("work_ticks", workTicks);
        output.putInt("cap", capLevel);
        if (churner != null) output.store("churner", UUIDUtil.CODEC, churner);
        output.store("wood", Identifier.CODEC, wood);
        output.putInt("buttermilk", buttermilk);
        output.putInt("buttermilk_quality", buttermilkQuality);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }
}
