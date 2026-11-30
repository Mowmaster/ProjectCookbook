package com.mowmaster.projectcookbook.Butchery;

import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Quality.QualityHelper;
import com.mowmaster.projectcookbook.Registry.PCBlockEntities;
import com.mowmaster.projectcookbook.Registry.PCDataMaps;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * A curing rack: salt it, then hang up to 4 pieces of raw meat or fish (projectcookbook:curing), one salt charge each.
 * They cure over a few minutes into jerky, salt pork, dried fish..., a quality star better than the raw piece.
 */
public class CuringRackBlockEntity extends BlockEntity {
    public static final int SLOTS = 4;
    public static final int MAX_SALT = 16;
    /** Salt charges one salt item gives. */
    public static final int SALT_PER_ITEM = 4;

    private final List<CuringSlot> slots = new ArrayList<>();
    private int salt;

    public CuringRackBlockEntity(BlockPos pos, BlockState state) {
        super(PCBlockEntities.CURING_RACK.get(), pos, state);
    }

    public List<CuringSlot> slots() {
        return slots;
    }

    public int salt() {
        return salt;
    }

    public static @Nullable CuringRecipe recipe(ItemStack stack) {
        return stack.isEmpty() ? null : stack.typeHolder().getData(PCDataMaps.CURING);
    }

    public boolean canSalt() {
        return salt + SALT_PER_ITEM <= MAX_SALT;
    }

    public void addSalt() {
        salt = Math.min(salt + SALT_PER_ITEM, MAX_SALT);
        changed();
    }

    public boolean canHang(ItemStack stack) {
        return slots.size() < SLOTS && salt > 0 && recipe(stack) != null;
    }

    public void hang(ItemStack stack) {
        CuringRecipe recipe = recipe(stack);
        if (recipe == null) return;
        slots.add(new CuringSlot(ItemStackTemplate.fromNonEmptyStack(stack, 1), 0, recipe.ticks(), recipe.result()));
        salt--;
        changed();
    }

    /** Takes a cured piece if there is one (+1 quality star over the raw piece), otherwise the last raw piece back. */
    public ItemStack take() {
        for (int i = 0; i < slots.size(); i++) {
            if (slots.get(i).isDone()) {
                CuringSlot slot = slots.remove(i);
                changed();
                return QualityHelper.withLevel(slot.result().create(), QualityHelper.getLevel(slot.input().create()) + 1);
            }
        }
        if (slots.isEmpty()) return ItemStack.EMPTY;
        ItemStack raw = slots.removeLast().input().create();
        changed();
        return raw;
    }

    public static void tick(Level level, BlockPos pos, BlockState state, CuringRackBlockEntity rack) {
        boolean finished = false;
        for (int i = 0; i < rack.slots.size(); i++) {
            CuringSlot before = rack.slots.get(i);
            CuringSlot after = before.tick();
            rack.slots.set(i, after);
            if (!before.isDone() && after.isDone()) finished = true;
        }
        if (!level.isClientSide()) {
            if (finished) rack.changed();
            else if (!rack.slots.isEmpty()) rack.setChanged();
        }
    }

    /** Breaking the rack drops everything on it (cured pieces cured). */
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (level == null) return;
        while (!slots.isEmpty()) Block.popResource(level, pos, take());
    }

    public @Nullable Component status() {
        if (slots.isEmpty() && salt == 0) return null;
        MutableComponent line = Component.translatable("curing_rack." + PCReferences.MODID + ".salt", salt, MAX_SALT).withStyle(salt > 0 ? ChatFormatting.WHITE : ChatFormatting.RED);
        for (CuringSlot slot : slots) {
            line.append("  ");
            if (slot.isDone()) {
                line.append(Component.translatable("curing_rack." + PCReferences.MODID + ".cured").withStyle(ChatFormatting.GREEN));
            } else {
                long seconds = (slot.ticks() - slot.progress()) / 20;
                line.append(Component.literal(String.format("%d:%02d", seconds / 60, seconds % 60)).withStyle(ChatFormatting.GRAY));
            }
        }
        return line;
    }

    private void changed() {
        setChanged();
        if (level != null && !level.isClientSide()) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        slots.clear();
        slots.addAll(input.read("slots", CuringSlot.CODEC.listOf()).orElse(List.of()));
        salt = input.getIntOr("salt", 0);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.store("slots", CuringSlot.CODEC.listOf(), List.copyOf(slots));
        output.putInt("salt", salt);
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
