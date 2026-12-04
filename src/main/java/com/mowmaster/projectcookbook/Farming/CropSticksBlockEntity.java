package com.mowmaster.projectcookbook.Farming;

import com.mowmaster.projectcookbook.Registry.PCBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Crop sticks or breeder sticks (CropSticksBlock) and the plant growing in them (GenePlant: a crop, sweet berries or
 * glow berries): which plant, its age and its genes. It
 * grows like a crop (light, moist farmland; on advanced soil, only while water, climate and nutrients suit it, its
 * genes counted), a little faster with growth genes. A crop in breeder sticks is crossbred once, as it reaches half
 * grown, from the half grown or older crops in the sticks on its four sides.
 */
public class CropSticksBlockEntity extends BlockEntity {
    /** Growth chance per random tick on moist farmland (about vanilla's for a lone crop), and on dry. */
    private static final float GROWTH_CHANCE = 1.0F / 7.0F;
    private static final float DRY_GROWTH_CHANCE = 1.0F / 13.0F;

    private @Nullable GenePlant plant;
    private int age;
    private CropGenes genes = new CropGenes(List.of());
    private boolean bred;

    public CropSticksBlockEntity(BlockPos pos, BlockState state) {
        super(PCBlockEntities.CROP_STICKS.get(), pos, state);
    }

    public @Nullable GenePlant plant() {
        return plant;
    }

    /** The plant's block (GenePlant.block()), or null if empty. */
    public @Nullable Block crop() {
        return plant == null ? null : plant.block();
    }

    public int age() {
        return age;
    }

    public CropGenes genes() {
        return genes;
    }

    public boolean bred() {
        return bred;
    }

    public boolean isBreeder() {
        return getBlockState().getBlock() instanceof CropSticksBlock sticks && sticks.isBreeder();
    }

    public boolean isGrown() {
        return plant != null && age >= plant.maxAge();
    }

    /** The age it's crossbred at (breeder sticks), and old enough to be a parent: half grown. */
    public int crossAge() {
        return plant == null ? 0 : Math.max(1, plant.maxAge() / 2);
    }

    public @Nullable BlockState cropState() {
        return plant == null ? null : plant.stateAt(age);
    }

    public void plant(GenePlant plant, CropGenes genes, int age) {
        this.plant = plant;
        this.genes = genes;
        this.age = Math.min(age, plant.maxAge());
        this.bred = age >= crossAge();
        changed();
    }

    private void clear() {
        plant = null;
        age = 0;
        bred = false;
        genes = new CropGenes(List.of());
        changed();
    }

    /** Picks a grown plant: a crop is gone (the sticks are left empty); berries stay and grow again. */
    public List<ItemStack> harvest(ServerLevel level, @Nullable Player player) {
        if (plant == null || !isGrown()) return List.of();
        List<ItemStack> drops = StickCrops.harvest(level, worldPosition, plant, genes, player);
        if (plant.ageAfterPicking() < 0) {
            clear();
        } else {
            age = plant.ageAfterPicking();
            changed();
        }
        return drops;
    }

    public void randomTick(ServerLevel level, RandomSource random) {
        if (plant == null || isGrown() || level.getRawBrightness(worldPosition, 0) < 9) return;
        BlockPos farmland = worldPosition.below();
        BlockState farmState = level.getBlockState(farmland);
        SoilData soil = Soil.get(level, farmland);
        CropNeeds needs = genes.adjust(Soil.needs(plant.block()));
        float chance = GROWTH_CHANCE;
        if (soil != null) {
            if (!Soil.growthStatus(level, farmland, soil, needs).grows()) return;
        } else if (farmState.hasProperty(FarmlandBlock.MOISTURE) && farmState.getValue(FarmlandBlock.MOISTURE) == 0) {
            chance = DRY_GROWTH_CHANCE;
        }
        if (random.nextFloat() >= chance * genes.growthMultiplier()) return;
        age++;
        if (soil != null) Soil.update(level, farmland, current -> current.addWater(-needs.waterUse()));
        if (isBreeder() && !bred && age >= crossAge()) crossbreed(level, random);
        changed();
    }

    /** Rust-style crossbreeding from the crops in the sticks around it (CropGenes.crossbreed). */
    private void crossbreed(ServerLevel level, RandomSource random) {
        bred = true;
        List<CropGenes> donors = new ArrayList<>();
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            if (level.getBlockEntity(worldPosition.relative(direction)) instanceof CropSticksBlockEntity other
                    && other.plant != null && other.age >= other.crossAge()) {
                donors.add(other.genes);
            }
        }
        CropGenes bredGenes = CropGenes.crossbreed(genes, donors, random);
        if (!bredGenes.equals(genes)) {
            genes = bredGenes;
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, worldPosition.getX() + 0.5, worldPosition.getY() + 0.6, worldPosition.getZ() + 0.5, 8, 0.3, 0.3, 0.3, 0.0);
        }
    }

    private void changed() {
        setChanged();
        if (level != null && !level.isClientSide()) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    /** Broken: a grown crop is harvested; one still growing gives its seed back. */
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (!(level instanceof ServerLevel server) || plant == null) return;
        List<ItemStack> drops = isGrown() ? StickCrops.harvest(server, pos, plant, genes, null) : List.of(StickCrops.seedWith(plant.block(), genes, 1));
        for (ItemStack drop : drops) Block.popResource(server, pos, drop);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        plant = input.read("crop", BuiltInRegistries.BLOCK.byNameCodec()).map(GenePlant::of).orElse(null);
        age = input.getIntOr("age", 0);
        genes = input.read("genes", CropGenes.CODEC).orElse(new CropGenes(List.of()));
        bred = input.getBooleanOr("bred", false);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        if (plant != null) output.store("crop", BuiltInRegistries.BLOCK.byNameCodec(), plant.block());
        output.putInt("age", age);
        output.store("genes", CropGenes.CODEC, genes);
        output.putBoolean("bred", bred);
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
