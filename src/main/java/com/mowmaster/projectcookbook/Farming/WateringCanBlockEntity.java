package com.mowmaster.projectcookbook.Farming;

import com.mowmaster.projectcookbook.Registry.PCBlockEntities;
import com.mowmaster.projectcookbook.Registry.PCDataComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.fluid.FluidStacksResourceHandler;

/**
 * A placed watering can's water (WateringCanBlock). Its tank takes water only, up to the can's capacity, from pipes
 * (Capabilities.Fluid.BLOCK) or buckets; the block's fill level follows it. Broken or picked up, the water stays in the
 * item.
 */
public class WateringCanBlockEntity extends BlockEntity {
    private final Tank tank;

    public WateringCanBlockEntity(BlockPos pos, BlockState state) {
        super(PCBlockEntities.WATERING_CAN.get(), pos, state);
        this.tank = new Tank(capacityOf(state));
    }

    private static int capacityOf(BlockState state) {
        return state.getBlock().asItem() instanceof WateringCanItem can ? can.capacity() : WateringCanItem.BUCKET;
    }

    public Tank tank() {
        return tank;
    }

    public int water() {
        return (int) tank.getAmountAsLong(0);
    }

    public int capacity() {
        return capacityOf(getBlockState());
    }

    public int room() {
        return capacity() - water();
    }

    public void setWater(int amount) {
        int water = Math.max(0, Math.min(capacity(), amount));
        tank.set(0, water > 0 ? FluidResource.of(Fluids.WATER) : FluidResource.EMPTY, water);
    }

    /** The can's water as a tank: water only, up to its capacity. */
    public class Tank extends FluidStacksResourceHandler {
        public Tank(int capacity) {
            super(1, capacity);
        }

        @Override
        public boolean isValid(int index, FluidResource resource) {
            return resource.is(Fluids.WATER.getFluidType());
        }

        @Override
        protected void onContentsChanged(int index, FluidStack previousContents) {
            changed();
        }
    }

    private void changed() {
        setChanged();
        if (level == null || level.isClientSide()) return;
        BlockState state = getBlockState();
        int fill = WateringCanBlock.levelFor(water(), capacity());
        if (state.hasProperty(WateringCanBlock.LEVEL) && state.getValue(WateringCanBlock.LEVEL) != fill) {
            level.setBlock(worldPosition, state.setValue(WateringCanBlock.LEVEL, fill), Block.UPDATE_CLIENTS);
        }
    }

    // ---- The item's water, in and out ----

    @Override
    protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        int water = components.getOrDefault(PCDataComponents.WATER.get(), 0);
        tank.set(0, water > 0 ? FluidResource.of(Fluids.WATER) : FluidResource.EMPTY, water);
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        components.set(PCDataComponents.WATER.get(), water());
        components.set(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY.with(WateringCanBlock.LEVEL, WateringCanBlock.levelFor(water(), capacity())));
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        tank.deserialize(input);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        tank.serialize(output);
    }
}
