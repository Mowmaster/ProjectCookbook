package com.mowmaster.projectcookbook.Smoking;

import com.mowmaster.projectcookbook.Arborist.WoodChipsItem;
import com.mowmaster.projectcookbook.Arborist.WoodTypes;
import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Registry.PCArborist;
import com.mowmaster.projectcookbook.Registry.PCBlockEntities;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * A smoker box on a smoker firebox: wood chips in it smoulder while the fire burns (one every CHIP_TICKS), flavouring
 * the firebox's smoke with their wood. Different chips together give a blend, each by how many of it there are.
 */
public class SmokerBoxBlockEntity extends BlockEntity {
    public static final int MAX_CHIPS = 16;
    /** A chip lasts this long on a burning firebox (4 minutes). */
    public static final int CHIP_TICKS = 4800;

    /** One wood per chip, in the order they went in. */
    private final List<Identifier> chips = new ArrayList<>();
    private int smoulder;

    public SmokerBoxBlockEntity(BlockPos pos, BlockState state) {
        super(PCBlockEntities.SMOKER_BOX.get(), pos, state);
    }

    public int chipCount() {
        return chips.size();
    }

    /** Chips by wood. */
    public Map<Identifier, Integer> woods() {
        Map<Identifier, Integer> woods = new LinkedHashMap<>();
        for (Identifier wood : chips) woods.merge(wood, 1, Integer::sum);
        return woods;
    }

    /** Wood chips of a wood that gives smoke for smoking. */
    public static boolean isChips(ItemStack stack) {
        if (!stack.is(PCArborist.WOOD_CHIPS.get())) return false;
        Identifier wood = WoodChipsItem.wood(stack);
        return wood != null && WoodTypes.profile(wood).smokes();
    }

    public boolean canAdd() {
        return chips.size() < MAX_CHIPS;
    }

    /** Adds as many of these chips as fit (or just one). Returns how many went in. */
    public int add(ItemStack stack, boolean all) {
        Identifier wood = WoodChipsItem.wood(stack);
        if (wood == null) return 0;
        int added = 0;
        int want = all ? stack.getCount() : 1;
        while (added < want && canAdd()) {
            chips.add(wood);
            added++;
        }
        if (added > 0) changed();
        return added;
    }

    /** The last chips put in, back out (one). */
    public ItemStack takeLast() {
        if (chips.isEmpty()) return ItemStack.EMPTY;
        Identifier wood = chips.removeLast();
        changed();
        return WoodChipsItem.of(PCArborist.WOOD_CHIPS.get(), wood, 1);
    }

    /** A tick on a burning firebox: chips smoulder away, the most plentiful wood first (keeping the blend). */
    public void smoulder() {
        if (chips.isEmpty()) return;
        if (++smoulder < CHIP_TICKS) {
            setChanged();
            return;
        }
        smoulder = 0;
        Identifier most = woods().entrySet().stream().max(Map.Entry.comparingByValue()).map(Map.Entry::getKey).orElse(chips.getFirst());
        chips.remove(most);
        changed();
    }

    /** Broken (or knocked off its firebox): its chips drop. */
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (level == null || level.isClientSide()) return;
        for (var entry : woods().entrySet()) Block.popResource(level, pos, WoodChipsItem.of(PCArborist.WOOD_CHIPS.get(), entry.getKey(), entry.getValue()));
        chips.clear();
    }

    public Component status() {
        String key = "smoker_box." + PCReferences.MODID + ".";
        if (chips.isEmpty()) return Component.translatable(key + "empty").withStyle(ChatFormatting.GRAY);
        MutableComponent line = Component.translatable(key + "chips", chips.size(), MAX_CHIPS).withStyle(ChatFormatting.GOLD).append("  ");
        boolean first = true;
        for (var entry : woods().entrySet()) {
            if (!first) line.append(", ");
            first = false;
            line.append(Component.empty().append(WoodTypes.name(entry.getKey())).append(" x" + entry.getValue()).withStyle(ChatFormatting.GRAY));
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
        chips.clear();
        chips.addAll(input.read("chips", Identifier.CODEC.listOf()).orElse(List.of()));
        smoulder = input.getIntOr("smoulder", 0);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.store("chips", Identifier.CODEC.listOf(), List.copyOf(chips));
        output.putInt("smoulder", smoulder);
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
