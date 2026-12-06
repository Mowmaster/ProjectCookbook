package com.mowmaster.projectcookbook.Butchery;

import com.mowmaster.projectcookbook.Husbandry.AnimalCare;
import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Quality.QualityHelper;
import com.mowmaster.projectcookbook.Registry.PCDataComponents;
import com.mowmaster.projectcookbook.Skills.Skill;
import com.mowmaster.projectcookbook.Skills.Skills;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.BlockAttachedEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * A carcass hanging head-down from a meat hook, drawn as the mob (reddened and sheared once skinned). It bleeds while
 * it hangs, filling a blood basin below; fully bled meat is a quality star better.
 *
 * With a butcher's knife: a few strokes skin it, then each stroke cuts off the part being aimed at (CutRegion), until
 * the carcass's total cuts are taken (then the leftovers, like bones, drop). Each part can only be cut so often, and
 * there are fewer cuts in all than parts, so players pick the cuts they want. Sneak empty-handed to take an untouched
 * carcass back down. Hits don't hurt it.
 */
public class HangingCarcassEntity extends BlockAttachedEntity {
    private static final EntityDataAccessor<ItemStack> DATA_CARCASS = SynchedEntityData.defineId(HangingCarcassEntity.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<Boolean> DATA_SKINNED = SynchedEntityData.defineId(HangingCarcassEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> DATA_BLEED = SynchedEntityData.defineId(HangingCarcassEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_STROKES = SynchedEntityData.defineId(HangingCarcassEntity.class, EntityDataSerializers.INT);
    /** Cuts taken per region, "name:count,name:count", for players' status display. */
    private static final EntityDataAccessor<String> DATA_CUTS = SynchedEntityData.defineId(HangingCarcassEntity.class, EntityDataSerializers.STRING);
    private static final int BLOOD = 0x7A0A0A;
    private static final int BASIN_REACH = 3;

    private boolean bled;
    private int bloodGiven;
    /** Bleeding progress on the server; clients get it once a second (DATA_BLEED). */
    private int bleed;

    public HangingCarcassEntity(EntityType<? extends HangingCarcassEntity> type, Level level) {
        super(type, level);
    }

    public HangingCarcassEntity(EntityType<? extends HangingCarcassEntity> type, Level level, BlockPos hook, ItemStack carcass) {
        super(type, level, hook);
        setCarcass(carcass);
        Direction facing = level.getBlockState(hook).getOptionalValue(BlockStateProperties.HORIZONTAL_FACING).orElse(Direction.NORTH);
        setYRot(facing.toYRot());
        setPos(hook.getX() + 0.5, hook.getY(), hook.getZ() + 0.5);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_CARCASS, ItemStack.EMPTY);
        builder.define(DATA_SKINNED, false);
        builder.define(DATA_BLEED, 0);
        builder.define(DATA_STROKES, 0);
        builder.define(DATA_CUTS, "");
    }

    // ---- State ----

    public ItemStack getCarcass() {
        return getEntityData().get(DATA_CARCASS);
    }

    private void setCarcass(ItemStack carcass) {
        getEntityData().set(DATA_CARCASS, carcass.copyWithCount(1));
    }

    public @Nullable CarcassMob mob() {
        return getCarcass().get(PCDataComponents.CARCASS.get());
    }

    public @Nullable CarcassData data() {
        CarcassMob mob = mob();
        return mob == null ? null : mob.butchering();
    }

    public boolean isSkinned() {
        return getEntityData().get(DATA_SKINNED);
    }

    public int strokes() {
        return getEntityData().get(DATA_STROKES);
    }

    public int bleedTicks() {
        return level().isClientSide() ? getEntityData().get(DATA_BLEED) : bleed;
    }

    public boolean isFullyBled() {
        CarcassData data = data();
        return data != null && bleedTicks() >= data.bleedSeconds() * 20;
    }

    public boolean isBleeding() {
        return !isSkinned() && !isFullyBled();
    }

    public Map<String, Integer> cutsTaken() {
        Map<String, Integer> cuts = new HashMap<>();
        for (String entry : getEntityData().get(DATA_CUTS).split(",")) {
            int colon = entry.indexOf(':');
            if (colon > 0) cuts.put(entry.substring(0, colon), Integer.parseInt(entry.substring(colon + 1)));
        }
        return cuts;
    }

    private void setCutsTaken(Map<String, Integer> cuts) {
        StringBuilder text = new StringBuilder();
        cuts.forEach((name, count) -> text.append(text.isEmpty() ? "" : ",").append(name).append(':').append(count));
        getEntityData().set(DATA_CUTS, text.toString());
    }

    /** How fat the animal was (0 when lean): each level is one more cut in all; from 2, every part gives one more. */
    public int fatness() {
        return getCarcass().getOrDefault(PCDataComponents.FATNESS.get(), 0);
    }

    public int totalCuts() {
        CarcassData data = data();
        return data == null ? 0 : data.totalCuts() + fatness();
    }

    public int maxCuts(CutRegion region) {
        return region.maxCuts() + (fatness() >= 2 ? 1 : 0);
    }

    public int totalCutsTaken() {
        return cutsTaken().values().stream().mapToInt(Integer::intValue).sum();
    }

    public float length() {
        CarcassData data = data();
        return data != null ? data.length() : 1.0F;
    }

    /** Where a point is along the hanging body: 0 at the head end (bottom), 1 at the hind end (top). */
    public float alongBody(double worldY) {
        AABB box = getBoundingBox();
        return (float) Math.clamp((worldY - box.minY) / Math.max(0.01, box.getYsize()), 0.0, 1.0);
    }

    // ---- Hanging ----

    /**
     * BlockAttachedEntity.setPos only records which block it's attached to; like a vanilla cushion, also move the
     * entity there, or it stays at the world origin (and clients draw it there).
     */
    @Override
    public void setPos(double x, double y, double z) {
        setPosRaw(x, y, z);
        super.setPos(x, y, z);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
        super.onSyncedDataUpdated(accessor);
        if (DATA_CARCASS.equals(accessor)) recalculateBoundingBox();
    }

    /** Hangs below the hook: the mob's width, and its body length down from just under the hook. */
    @Override
    protected void recalculateBoundingBox() {
        if (getEntityData() == null) return; // during construction
        CarcassMob mob = mob();
        EntityType<?> type = mob != null ? mob.entityType() : null;
        double half = type != null ? type.getDimensions().width() / 2.0 : 0.4;
        // The entity stays at the hook (clients place it from its position); only the hitbox hangs below.
        double x = pos.getX() + 0.5, z = pos.getZ() + 0.5, top = pos.getY() + 0.55;
        setBoundingBox(new AABB(x - half, top - length(), z - half, x + half, top, z + half));
    }

    @Override
    public boolean survives() {
        return level().getBlockState(pos).getBlock() instanceof MeatHookBlock;
    }

    /** Hook gone: an untouched carcass drops as an item; a started one falls apart. */
    @Override
    public void dropItem(ServerLevel level, @Nullable Entity breaker) {
        if (!isSkinned() && strokes() == 0) spawnAtLocation(level, getCarcass().copy());
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean hurtClient(DamageSource source) {
        return false;
    }

    @Override
    public ItemStack getPickResult() {
        return getCarcass().copy();
    }

    // ---- Bleeding ----

    @Override
    public void tick() {
        super.tick();
        CarcassData data = data();
        if (data == null || isSkinned()) return;
        int full = data.bleedSeconds() * 20;
        if (level().isClientSide()) {
            if (isBleeding() && random.nextFloat() < 0.4F) {
                level().addParticle(new DustParticleOptions(BLOOD, 0.8F), getX() + (random.nextDouble() - 0.5) * 0.2, getBoundingBox().minY, getZ() + (random.nextDouble() - 0.5) * 0.2, 0, -0.1, 0);
            }
            return;
        }
        if (bleed >= full) return;
        bleed++;
        // Tell clients every second (they show the countdown) and when it's done
        if (bleed % 20 == 0 || bleed == full) getEntityData().set(DATA_BLEED, bleed);
        // Blood into a basin below, spread over the bleeding time
        if (data.bloodLevels() > 0 && bloodGiven < data.bloodLevels() && bleed >= full * (bloodGiven + 1) / data.bloodLevels()) {
            BlockPos basin = findBasin();
            if (basin != null && BloodBasinBlock.fill(level(), basin)) bloodGiven++;
        }
    }

    private @Nullable BlockPos findBasin() {
        BlockPos below = BlockPos.containing(getX(), getBoundingBox().minY - 0.01, getZ());
        for (int i = 0; i < BASIN_REACH; i++) {
            BlockState state = level().getBlockState(below.below(i));
            if (state.getBlock() instanceof BloodBasinBlock) return below.below(i);
            if (!state.isAir()) return null;
        }
        return null;
    }

    // ---- Butchering ----

    @Override
    public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
        ItemStack stack = player.getItemInHand(hand);
        CarcassData data = data();
        if (data == null) return InteractionResult.PASS;

        // Sneak empty-handed: take an untouched carcass down
        if (stack.isEmpty() && player.isSecondaryUseActive() && hand == InteractionHand.MAIN_HAND) {
            if (isSkinned() || strokes() > 0) return InteractionResult.FAIL;
            if (!level().isClientSide()) {
                ItemStack carcass = getCarcass().copy();
                if (!player.getInventory().add(carcass)) Block.popResource(level(), blockPosition(), carcass);
                discard();
            }
            return InteractionResult.SUCCESS;
        }

        if (!ItemButchersKnife.isKnife(stack)) return InteractionResult.PASS;
        if (level() instanceof ServerLevel serverLevel) {
            // location is relative to the entity's position (at the hook)
            float along = alongBody(getY() + location.y);
            if (!isSkinned()) skinStroke(serverLevel, player, data);
            else cut(serverLevel, player, data, along, stack);
            stack.hurtAndBreak(1, player, hand);
        }
        return InteractionResult.SUCCESS;
    }

    private void skinStroke(ServerLevel level, Player player, CarcassData data) {
        int strokes = strokes() + 1;
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.6F, 1.1F);
        level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, ItemStackTemplate.fromNonEmptyStack(getCarcass(), 1)), getX(), getY() + length() / 2, getZ(), 6, 0.2, 0.3, 0.2, 0.05);
        if (strokes >= data.skinStrokes()) {
            for (ItemStackTemplate skin : data.skins()) drop(level, skin.create());
            bled = isFullyBled();
            getEntityData().set(DATA_SKINNED, true);
            Skills.award(player, Skill.BUTCHERY, 3);
            strokes = 0;
        }
        getEntityData().set(DATA_STROKES, strokes);
    }

    /** Cuts off the part at that point, if it has cuts left. The last cut drops the leftovers and the carcass is gone. */
    private void cut(ServerLevel level, Player player, CarcassData data, float along, ItemStack knife) {
        CutRegion region = data.regionAt(along);
        Map<String, Integer> cuts = cutsTaken();
        if (region == null || cuts.getOrDefault(region.name(), 0) >= maxCuts(region)) {
            player.sendOverlayMessage(Component.translatable("carcass." + PCReferences.MODID + ".nothing_left"));
            return;
        }
        cuts.merge(region.name(), 1, Integer::sum);
        setCutsTaken(cuts);
        getEntityData().set(DATA_STROKES, strokes() + 1);

        // The carcass's quality, +1 if it bled fully, then improved by the knife (a quality tool)
        ItemStack carcass = getCarcass().copy();
        QualityHelper.withLevel(carcass, QualityHelper.getLevel(carcass) + (bled ? 1 : 0));
        // ...and no better than the butcher's skill allows
        int quality = QualityHelper.computeCraftedLevel(List.of(carcass, knife));
        drop(level, Skills.cap(QualityHelper.withLevel(region.cut().create(), quality), player, Skill.BUTCHERY));
        Skills.award(player, Skill.BUTCHERY, 4);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.PLAYER_ATTACK_STRONG, SoundSource.PLAYERS, 0.6F, 1.0F);
        level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, region.cut()), getX(), getBoundingBox().minY + along * length(), getZ(), 6, 0.15, 0.1, 0.15, 0.05);

        if (totalCutsTaken() >= totalCuts()) {
            for (ItemStackTemplate leftover : data.leftovers()) drop(level, leftover.create());
            discard();
        }
    }

    private void drop(ServerLevel level, ItemStack stack) {
        Block.popResource(level, BlockPos.containing(getX(), getBoundingBox().minY, getZ()), stack);
    }

    // ---- What players see while looking at it ----

    public Component status(@Nullable CutRegion aimed) {
        CarcassData data = data();
        MutableComponent line = Component.empty();
        CarcassMob mob = mob();
        EntityType<?> type = mob != null ? mob.entityType() : null;
        if (type != null) line.append(mob.baby() ? Component.translatable("carcass." + PCReferences.MODID + ".young", type.getDescription()) : type.getDescription()).append("  ");
        if (fatness() > 0) line.append(Component.translatable("carcass." + PCReferences.MODID + ".fatness", fatnessDots(fatness())).withStyle(ChatFormatting.GOLD)).append("  ");
        if (data == null) return line;
        if (!isSkinned()) {
            if (isFullyBled()) {
                line.append(Component.translatable("meat_hook." + PCReferences.MODID + ".bled").withStyle(ChatFormatting.GREEN));
            } else {
                long seconds = (data.bleedSeconds() * 20L - bleedTicks()) / 20;
                line.append(Component.translatable("meat_hook." + PCReferences.MODID + ".bleeding", String.format("%d:%02d", seconds / 60, seconds % 60)).withStyle(ChatFormatting.RED));
            }
            line.append("  ").append(Component.translatable("meat_hook." + PCReferences.MODID + ".skin", strokes(), data.skinStrokes()).withStyle(ChatFormatting.GRAY));
            return line;
        }
        line.append(Component.translatable("carcass." + PCReferences.MODID + ".cuts", totalCutsTaken(), totalCuts()).withStyle(ChatFormatting.GRAY));
        if (aimed != null) {
            int left = maxCuts(aimed) - cutsTaken().getOrDefault(aimed.name(), 0);
            line.append("  ").append(aimed.displayName().copy().withStyle(left > 0 ? ChatFormatting.WHITE : ChatFormatting.DARK_GRAY))
                    .append(Component.literal(" (" + left + ")").withStyle(left > 0 ? ChatFormatting.GRAY : ChatFormatting.DARK_GRAY));
        }
        return line;
    }

    /** Filled and empty dots for a fatness level, like ●●○. */
    public static String fatnessDots(int fatness) {
        return "●".repeat(fatness) + "○".repeat(Math.max(0, AnimalCare.MAX_FATNESS - fatness));
    }

    // ---- Saving ----

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.store("carcass", ItemStack.OPTIONAL_CODEC, getCarcass());
        output.putBoolean("skinned", isSkinned());
        output.putBoolean("bled", bled);
        output.putInt("bleed", bleed);
        output.putInt("strokes", strokes());
        output.putInt("blood_given", bloodGiven);
        output.putString("cuts", getEntityData().get(DATA_CUTS));
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        setCarcass(input.read("carcass", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY));
        getEntityData().set(DATA_SKINNED, input.getBooleanOr("skinned", false));
        bled = input.getBooleanOr("bled", false);
        bleed = input.getIntOr("bleed", 0);
        getEntityData().set(DATA_BLEED, bleed);
        getEntityData().set(DATA_STROKES, input.getIntOr("strokes", 0));
        bloodGiven = input.getIntOr("blood_given", 0);
        getEntityData().set(DATA_CUTS, input.getStringOr("cuts", ""));
    }
}
