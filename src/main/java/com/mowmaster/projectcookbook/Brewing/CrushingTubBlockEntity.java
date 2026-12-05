package com.mowmaster.projectcookbook.Brewing;

import com.mowmaster.projectcookbook.Quality.QualityHelper;
import com.mowmaster.projectcookbook.Registry.PCBlockEntities;
import com.mowmaster.projectcookbook.Registry.PCDataMaps;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/** The fruit in a crushing tub (up to 16 of one kind) and how far it's been crushed. */
public class CrushingTubBlockEntity extends BlockEntity {
    public static final int MAX = 16;
    /** Crushes (a right-click each, or a jump on it for two) to crush what's in it. */
    public static final int CRUSHES = 8;

    private ItemStack fruit = ItemStack.EMPTY;
    private int crushes;

    public CrushingTubBlockEntity(BlockPos pos, BlockState state) {
        super(PCBlockEntities.CRUSHING_TUB.get(), pos, state);
    }

    public ItemStack fruit() {
        return fruit;
    }

    public static @Nullable BrewCrush crush(ItemStack stack) {
        return stack.isEmpty() ? null : stack.typeHolder().getData(PCDataMaps.CRUSHING);
    }

    public boolean canAdd(ItemStack stack) {
        if (crush(stack) == null) return false;
        return fruit.isEmpty() || (ItemStack.isSameItemSameComponents(fruit, stack) && fruit.getCount() < MAX);
    }

    public int add(ItemStack stack) {
        if (!canAdd(stack)) return 0;
        int count = Math.min(MAX - fruit.getCount(), stack.getCount());
        if (fruit.isEmpty()) fruit = stack.copyWithCount(count);
        else fruit.grow(count);
        crushes = 0;
        changed();
        return count;
    }

    /** Crushes it this much; returns what it crushed into once it's done (else empty). */
    public ItemStack crush(int amount) {
        BrewCrush recipe = crush(fruit);
        if (recipe == null) return ItemStack.EMPTY;
        crushes += amount;
        if (crushes < CRUSHES) {
            setChanged();
            return ItemStack.EMPTY;
        }
        ItemStack crushed = recipe.result().create();
        crushed.setCount(crushed.getCount() * fruit.getCount());
        crushed = QualityHelper.copyLevel(fruit, crushed);
        fruit = ItemStack.EMPTY;
        crushes = 0;
        changed();
        return crushed;
    }

    public ItemStack takeAll() {
        ItemStack all = fruit;
        fruit = ItemStack.EMPTY;
        crushes = 0;
        changed();
        return all;
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (level != null && !fruit.isEmpty()) Block.popResource(level, pos, takeAll());
    }

    private void changed() {
        setChanged();
        if (level != null && !level.isClientSide()) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        fruit = input.read("fruit", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
        crushes = input.getIntOr("crushes", 0);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.store("fruit", ItemStack.OPTIONAL_CODEC, fruit);
        output.putInt("crushes", crushes);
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
