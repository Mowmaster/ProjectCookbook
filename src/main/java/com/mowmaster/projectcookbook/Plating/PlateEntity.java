package com.mowmaster.projectcookbook.Plating;

import com.mowmaster.projectcookbook.Food.FreshState;
import com.mowmaster.projectcookbook.Food.Freshness;
import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Registry.PCDataComponents;
import com.mowmaster.projectcookbook.Registry.PCDataMaps;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.BlockAttachedEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * A plate set down in the world. Like a vanilla cushion it rests at the exact height of whatever it's on, so it sits
 * on a pressure plate or trapdoor on a fence (a table), a slab or a carpet. It drops as an item (meal and all) if what
 * it rests on goes, or when hit.
 *
 * Right-click with food to add it to the meal (up to 4), with a garnish to garnish it, empty-handed for an instant
 * bite, or with silverware in either hand to eat with the eating animation. Left-click takes the garnish or the last food back (before eating starts),
 * or picks the plate up (sneaking, or with nothing to take).
 * The plate item itself (tier, meal, messy) is kept as one synced ItemStack.
 */
public class PlateEntity extends BlockAttachedEntity {
    private static final EntityDataAccessor<ItemStack> DATA_PLATE = SynchedEntityData.defineId(PlateEntity.class, EntityDataSerializers.ITEM_STACK);
    /** How far below the plate its support can be. */
    private static final double SUPPORT_REACH = 0.2;
    public PlateEntity(EntityType<? extends PlateEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_PLATE, ItemStack.EMPTY);
    }

    // ---- The plate ----

    public ItemStack getPlate() {
        return getEntityData().get(DATA_PLATE);
    }

    public void setPlate(ItemStack plate) {
        getEntityData().set(DATA_PLATE, plate.copyWithCount(1));
    }

    public PlateTier tier() {
        return getPlate().getItem() instanceof PlateItem plate ? plate.tier() : PlateTier.WOOD;
    }

    public @Nullable PlateContents contents() {
        return getPlate().get(PCDataComponents.PLATE_CONTENTS.get());
    }

    public void setContents(@Nullable PlateContents contents) {
        ItemStack plate = getPlate().copy();
        if (contents != null) plate.set(PCDataComponents.PLATE_CONTENTS.get(), contents);
        else plate.remove(PCDataComponents.PLATE_CONTENTS.get());
        setPlate(plate);
    }

    public boolean isDirty() {
        return PlateItem.isDirty(getPlate());
    }

    /** Height of the eating surface above the entity's position, in blocks. */
    public float surfaceHeight() {
        return tier().isEdible() ? 2.0F / 16.0F : 1.0F / 16.0F;
    }

    public Vec3 surface() {
        return position().add(0, surfaceHeight() + 0.05, 0);
    }

    // ---- Resting on things ----

    @Override
    protected void recalculateBoundingBox() {
        setBoundingBox(makeBoundingBox());
    }

    /**
     * Stays put as long as anything is under it: a block's top (any shape, even one with no collision like a pressure
     * plate) within a short distance below. Changes to that block (pressed, toggled) don't knock it off; only removing
     * the support does.
     */
    @Override
    public boolean survives() {
        AABB box = getBoundingBox();
        AABB below = new AABB(box.minX, box.minY - SUPPORT_REACH, box.minZ, box.maxX, box.minY + 0.01, box.maxZ);
        for (BlockPos pos : BlockPos.betweenClosed(Mth.floor(below.minX), Mth.floor(below.minY), Mth.floor(below.minZ),
                Mth.floor(below.maxX), Mth.floor(below.maxY), Mth.floor(below.maxZ))) {
            VoxelShape shape = level().getBlockState(pos).getShape(level(), pos);
            if (!shape.isEmpty() && shape.bounds().move(pos.getX(), pos.getY(), pos.getZ()).intersects(below)) return true;
        }
        return false;
    }

    /** Doesn't press pressure plates or trip tripwires (a plate on a pressure plate table would keep it pressed). */
    @Override
    public boolean isIgnoringBlockTriggers() {
        return true;
    }

    /**
     * Left-click takes out (right-click puts in): the garnish first, then the last food added, while no one has started
     * eating (portions from a serving dish stay). With nothing to take, or sneaking, it picks the plate up, meal and all.
     */
    @Override
    public boolean skipAttackInteraction(Entity attacker) {
        if (!(attacker instanceof Player player)) return super.skipAttackInteraction(attacker);
        if (!level().mayInteract(player, blockPosition())) return true;
        if (level() instanceof ServerLevel server && com.mowmaster.mowlib.util.LeftClickCooldown.ready(player, server)) takeFrom(server, player);
        return true;
    }

    private void takeFrom(ServerLevel level, Player player) {
        PlateContents contents = contents();
        if (!player.isSecondaryUseActive() && contents != null) {
            if (contents.garnish().isPresent()) {
                setContents(new PlateContents(contents.servings(), java.util.Optional.empty()));
                PlateEating.give(player, contents.garnish().get().create(), level, blockPosition());
                level.playSound(null, getX(), getY(), getZ(), SoundEvents.ITEM_FRAME_REMOVE_ITEM, SoundSource.BLOCKS, 0.5F, 1.5F);
                return;
            }
            java.util.List<Serving> servings = contents.servings();
            Serving last = servings.isEmpty() ? null : servings.get(servings.size() - 1);
            if (last != null && !contents.isStarted() && !last.portion()) {
                java.util.List<Serving> left = servings.subList(0, servings.size() - 1);
                setContents(left.isEmpty() ? null : new PlateContents(left, contents.garnish()));
                PlateEating.give(player, last.foodStack(), level, blockPosition());
                level.playSound(null, getX(), getY(), getZ(), SoundEvents.ITEM_FRAME_REMOVE_ITEM, SoundSource.BLOCKS, 0.7F, 1.2F);
                return;
            }
        }
        // Pick the plate up, meal (or mess) and all
        PlateEating.give(player, getPlate().copy(), level, blockPosition());
        discard();
    }

    /** Hits don't break a plate (left-click takes from it or picks it up: skipAttackInteraction). */
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean hurtClient(DamageSource source) {
        return false;
    }

    @Override
    public void dropItem(ServerLevel level, @Nullable Entity breaker) {
        if (breaker instanceof Player player && player.getAbilities().instabuild) return;
        spawnAtLocation(level, getPlate().copy());
    }

    @Override
    public ItemStack getPickResult() {
        ItemStack pick = getPlate().copy();
        pick.remove(PCDataComponents.PLATE_CONTENTS.get());
        return pick;
    }

    // ---- Saving ----

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.store("plate", ItemStack.OPTIONAL_CODEC, getPlate());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        setPlate(input.read("plate", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY));
    }

    // ---- Steam and frost ----

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide() && tickCount % 4 == 0 && random.nextFloat() < 0.5F) {
            PlateContents contents = contents();
            Serving current = contents != null ? contents.current() : null;
            FreshState fresh = current != null ? Freshness.get(current.foodStack()) : null;
            if (fresh != null && fresh.isActive(level().getGameTime())) {
                Vec3 at = surface();
                Freshness.spawnParticles(level(), fresh, at.x, at.y, at.z, random);
            }
        }
    }

    // ---- Using it ----

    @Override
    public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
        ItemStack stack = player.getItemInHand(hand);
        Level level = level();
        PlateContents contents = contents();

        // Silverware: eat with the eating animation
        if (stack.getItem() instanceof SilverwareItem) {
            return startSilverware(player, hand, contents);
        }

        // Add food to the meal
        if (PlateItem.canServe(stack)) {
            if (isDirty()) {
                if (level.isClientSide()) player.sendOverlayMessage(Component.translatable("plate." + PCReferences.MODID + ".dirty"));
                return InteractionResult.FAIL;
            }
            if (PlateContents.canAdd(contents)) {
                if (!level.isClientSide()) {
                    ItemStack serving = stack.copyWithCount(1);
                    Freshness.update(serving, level); // fresh from the furnace: start the warm timer
                    setContents(PlateContents.add(contents, serving, false));
                    stack.consume(1, player);
                    level.playSound(null, getX(), getY(), getZ(), SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 0.7F, 1.2F);
                }
                return InteractionResult.SUCCESS;
            }
        }

        // Garnish the meal
        if (contents != null && contents.garnish().isEmpty() && !stack.isEmpty() && stack.typeHolder().getData(PCDataMaps.GARNISHES) != null) {
            if (!level.isClientSide()) {
                setContents(contents.withGarnish(stack));
                stack.consume(1, player);
                level.playSound(null, getX(), getY(), getZ(), SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 0.5F, 1.5F);
            }
            return InteractionResult.SUCCESS;
        }

        // Anything else in the main hand: eat (one bite per click, like vanilla cake)
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;

        if (contents != null) {
            if (player.getOffhandItem().getItem() instanceof SilverwareItem) {
                return startSilverware(player, InteractionHand.OFF_HAND, contents);
            }
            if (!PlateEating.canEat(player, contents)) {
                if (!level.isClientSide()) PlateEating.tooFull(player);
                return InteractionResult.PASS;
            }
            if (level instanceof ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer) bite(serverLevel, serverPlayer);
            return InteractionResult.SUCCESS;
        }

        // An empty trencher is eaten
        if (tier().isEdible() && stack.isEmpty()) {
            if (level instanceof ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer) {
                if (PlateEating.eatTrencher(serverLevel, surface(), serverPlayer, getPlate())) discard();
                return InteractionResult.SUCCESS;
            }
            return player.canEat(false) ? InteractionResult.SUCCESS : InteractionResult.PASS;
        }
        return InteractionResult.PASS;
    }

    private InteractionResult startSilverware(Player player, InteractionHand hand, @Nullable PlateContents contents) {
        if (isDirty() || contents == null) return InteractionResult.PASS;
        if (!PlateEating.canEat(player, contents)) {
            if (!level().isClientSide()) PlateEating.tooFull(player);
            return InteractionResult.PASS;
        }
        SilverwareItem.startEating(player, hand, this);
        return InteractionResult.CONSUME;
    }

    /** One bite (server). A finished meal leaves the plate messy; a trencher stays a trencher. */
    public boolean bite(ServerLevel level, ServerPlayer player) {
        PlateContents contents = contents();
        if (contents == null) return false;
        PlateEating.BiteResult result = PlateEating.bite(level, player, contents, tier(), surface());
        if (!result.ate()) return false;
        ItemStack plate = getPlate().copy();
        if (result.contents() != null) {
            plate.set(PCDataComponents.PLATE_CONTENTS.get(), result.contents());
        } else {
            plate.remove(PCDataComponents.PLATE_CONTENTS.get());
            if (!tier().isEdible()) PlateItem.setDirty(plate, true);
        }
        setPlate(plate);
        return true;
    }
}
