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

/**
 * The fruit in a crushing tub (up to 16 of one kind), crushed one at a time: each takes CRUSHES_PER_ITEM crushes, and
 * what it crushes into stays in the tub (taken out empty-handed once the fruit is all crushed).
 */
public class CrushingTubBlockEntity extends BlockEntity {
    public static final int MAX = 16;
    /** Crushes (a right-click each, or a jump on it for two) to crush one fruit. */
    public static final int CRUSHES_PER_ITEM = 2;

    private ItemStack fruit = ItemStack.EMPTY;
    private ItemStack crushed = ItemStack.EMPTY;
    private int crushes;

    public CrushingTubBlockEntity(BlockPos pos, BlockState state) {
        super(PCBlockEntities.CRUSHING_TUB.get(), pos, state);
    }

    public ItemStack fruit() {
        return fruit;
    }

    /** What's been crushed so far. */
    public ItemStack crushed() {
        return crushed;
    }

    /** How far the fruit on top is crushed (0 to 1). */
    public float progress() {
        return Math.min(1.0F, (float) crushes / CRUSHES_PER_ITEM);
    }

    public static @Nullable BrewCrush crush(ItemStack stack) {
        return stack.isEmpty() ? null : stack.typeHolder().getData(PCDataMaps.CRUSHING);
    }

    /** What one of this fruit crushes into (with its quality), or empty. */
    private static ItemStack resultOf(ItemStack stack) {
        BrewCrush recipe = crush(stack);
        if (recipe == null) return ItemStack.EMPTY;
        return com.mowmaster.projectcookbook.Food.Prepared.mark(QualityHelper.copyLevel(stack, recipe.result().create()));
    }

    /** Fruit of one kind, and only if what it crushes into can go with what's already crushed. */
    public boolean canAdd(ItemStack stack) {
        ItemStack result = resultOf(stack);
        if (result.isEmpty()) return false;
        if (!crushed.isEmpty() && !ItemStack.isSameItemSameComponents(crushed, result)) return false;
        return fruit.isEmpty() || (ItemStack.isSameItemSameComponents(fruit, stack) && fruit.getCount() < MAX);
    }

    public int add(ItemStack stack) {
        if (!canAdd(stack)) return 0;
        int count = Math.min(MAX - fruit.getCount(), stack.getCount());
        if (fruit.isEmpty()) {
            fruit = stack.copyWithCount(count);
            crushes = 0;
        } else {
            fruit.grow(count);
        }
        changed();
        return count;
    }

    /** Crushes this much: each fruit crushed moves into the crushed pile. False if there's nothing (or no room) to crush. */
    public boolean crush(int amount) {
        if (fruit.isEmpty() || crushed.getCount() >= crushed.getMaxStackSize() && !crushed.isEmpty()) return false;
        crushes += amount;
        while (crushes >= CRUSHES_PER_ITEM && !fruit.isEmpty()) {
            ItemStack result = resultOf(fruit);
            if (result.isEmpty()) break;
            if (crushed.isEmpty()) crushed = result;
            else crushed.grow(result.getCount());
            fruit.shrink(1);
            crushes -= CRUSHES_PER_ITEM;
        }
        if (fruit.isEmpty()) crushes = 0;
        changed();
        return true;
    }

    public ItemStack takeCrushed() {
        ItemStack all = crushed;
        crushed = ItemStack.EMPTY;
        changed();
        return all;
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
        if (level != null && !crushed.isEmpty()) Block.popResource(level, pos, takeCrushed());
    }

    private void changed() {
        setChanged();
        if (level != null && !level.isClientSide()) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        fruit = input.read("fruit", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
        crushed = input.read("crushed", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
        crushes = input.getIntOr("crushes", 0);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.store("fruit", ItemStack.OPTIONAL_CODEC, fruit);
        output.store("crushed", ItemStack.OPTIONAL_CODEC, crushed);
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
