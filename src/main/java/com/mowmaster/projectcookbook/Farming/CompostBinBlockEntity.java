package com.mowmaster.projectcookbook.Farming;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Registry.PCBlockEntities;
import com.mowmaster.projectcookbook.Registry.PCDataComponents;
import com.mowmaster.projectcookbook.Registry.PCFarming;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.ItemStack;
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
 * A compost bin: up to 8 layers, one per compostable item (projectcookbook:compostables). It starts composting a minute
 * after the last layer goes in (each new layer while it waits starts the minute again); then it composts for 5 minutes
 * (four times as long with meat in it), and each layer added while it composts adds 30 seconds. Done, it sparkles; a shovel takes compost out a layer at a time (empty
 * hand, all of it). Adding a layer to a done bin that isn't empty composts again for just 30 seconds, so a bin kept
 * part full turns compost round quicker.
 */
public class CompostBinBlockEntity extends BlockEntity {
    public static final int MAX_LAYERS = 8;
    public static final int WAIT_TICKS = 20 * 60;
    public static final int COMPOST_TICKS = 20 * 60 * 5;
    public static final int LAYER_TICKS = 20 * 30;
    public static final int MEAT_MULTIPLIER = 4;

    public enum Phase implements StringRepresentable {
        EMPTY, WAITING, COMPOSTING, DONE;

        public static final Codec<Phase> CODEC = StringRepresentable.fromEnum(Phase::values);

        @Override
        public String getSerializedName() {
            return name().toLowerCase();
        }
    }

    public record Layer(CompostElement element, boolean meat) {
        public static final Codec<Layer> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                CompostElement.CODEC.fieldOf("element").forGetter(Layer::element),
                Codec.BOOL.optionalFieldOf("meat", false).forGetter(Layer::meat)
        ).apply(instance, Layer::new));
    }

    private final List<Layer> layers = new ArrayList<>();
    private Phase phase = Phase.EMPTY;
    private int ticks;
    /** What the finished compost is (per item), set when it finishes. */
    private @Nullable CompostContents result;

    public CompostBinBlockEntity(BlockPos pos, BlockState state) {
        super(PCBlockEntities.COMPOST_BIN.get(), pos, state);
    }

    public List<Layer> layers() {
        return layers;
    }

    public Phase phase() {
        return phase;
    }

    public @Nullable CompostContents result() {
        return result;
    }

    private boolean hasMeat() {
        for (Layer layer : layers) {
            if (layer.meat()) return true;
        }
        return false;
    }

    public static @Nullable Compostable compostable(ItemStack stack) {
        return stack.isEmpty() ? null : stack.typeHolder().getData(com.mowmaster.projectcookbook.Registry.PCDataMaps.COMPOSTABLES);
    }

    public boolean canAdd(ItemStack stack) {
        return layers.size() < MAX_LAYERS && compostable(stack) != null;
    }

    /** One item in, as a layer: the wait or composting time goes up, or a done bin composts again briefly. */
    public void add(ItemStack stack) {
        Compostable compostable = compostable(stack);
        if (compostable == null || layers.size() >= MAX_LAYERS) return;
        layers.add(new Layer(compostable.element(), compostable.meat()));
        int layerTicks = LAYER_TICKS * (compostable.meat() ? MEAT_MULTIPLIER : 1);
        switch (phase) {
            case EMPTY -> {
                phase = Phase.WAITING;
                ticks = WAIT_TICKS;
            }
            case WAITING -> ticks = WAIT_TICKS;
            case COMPOSTING -> ticks += layerTicks;
            case DONE -> {
                phase = Phase.COMPOSTING;
                ticks = layerTicks;
            }
        }
        changed();
    }

    /** Takes one finished layer out as compost (a shovel), or all of them (empty hand). */
    public List<ItemStack> takeCompost(boolean all) {
        List<ItemStack> taken = new ArrayList<>();
        if (phase != Phase.DONE || result == null) return taken;
        int count = all ? layers.size() : Math.min(1, layers.size());
        for (int i = 0; i < count; i++) layers.removeLast();
        ItemStack compost = new ItemStack(PCFarming.COMPOST.get(), count);
        compost.set(PCDataComponents.COMPOST.get(), result);
        taken.add(compost);
        if (layers.isEmpty()) {
            phase = Phase.EMPTY;
            result = null;
        }
        changed();
        return taken;
    }

    public static void tick(Level level, BlockPos pos, BlockState state, CompostBinBlockEntity bin) {
        if (bin.phase == Phase.EMPTY || bin.phase == Phase.DONE) return;
        // Clients count down too, so the time shown moves; the server decides when it moves on
        if (level.isClientSide()) {
            if (bin.ticks > 0) bin.ticks--;
            return;
        }
        if (--bin.ticks > 0) {
            if (bin.ticks % 200 == 0) bin.setChanged();
            return;
        }
        if (bin.phase == Phase.WAITING) {
            bin.phase = Phase.COMPOSTING;
            bin.ticks = COMPOST_TICKS * (bin.hasMeat() ? MEAT_MULTIPLIER : 1);
        } else {
            bin.phase = Phase.DONE;
            bin.result = CompostContents.fromLayers(bin.layers.stream().map(Layer::element).toList());
        }
        bin.changed();
    }

    private void changed() {
        setChanged();
        if (level != null && !level.isClientSide()) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    /** Breaking it: finished compost drops; anything still composting is lost. */
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (level != null) for (ItemStack compost : takeCompost(true)) Block.popResource(level, pos, compost);
    }

    /** The bin, for the reading HUD's paper (Guide to Farming, Cookbook hoes). */
    public List<Component> statusLines() {
        String key = "compost_bin." + PCReferences.MODID + ".";
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable("block." + PCReferences.MODID + ".composter_block").withStyle(ChatFormatting.BOLD));
        lines.add(Component.translatable(key + "layers", layers.size(), MAX_LAYERS));
        int n = 0, p = 0, k = 0;
        boolean meat = false;
        for (Layer layer : layers) {
            switch (layer.element()) {
                case NITROGEN -> n++;
                case PHOSPHORUS -> p++;
                case POTASSIUM -> k++;
            }
            meat |= layer.meat();
        }
        if (!layers.isEmpty()) lines.add(Component.translatable(key + "mix", n, p, k).withStyle(ChatFormatting.GRAY));
        if (meat) lines.add(Component.translatable(key + "meat").withStyle(ChatFormatting.GOLD));
        long seconds = (Math.max(0, ticks) + 19) / 20;
        String time = String.format("%d:%02d", seconds / 60, seconds % 60);
        switch (phase) {
            case EMPTY -> lines.add(Component.translatable(key + "empty").withStyle(ChatFormatting.GRAY));
            case WAITING -> lines.add(Component.translatable(key + "waiting", time).withStyle(ChatFormatting.YELLOW));
            case COMPOSTING -> lines.add(Component.translatable(key + "composting", time).withStyle(ChatFormatting.GOLD));
            case DONE -> lines.add(Component.translatable(key + "done").withStyle(ChatFormatting.DARK_GREEN));
        }
        if (phase == Phase.DONE && result != null) lines.add(Component.translatable(key + "makes", CompostItem.describe(result)));
        else if (!layers.isEmpty()) lines.add(Component.translatable(key + "will_make", CompostItem.describe(CompostContents.fromLayers(layers.stream().map(Layer::element).toList()))).withStyle(ChatFormatting.GRAY));
        return lines;
    }

    public Component status() {
        String key = "compost_bin." + PCReferences.MODID + ".";
        MutableComponent line = Component.translatable(key + "layers", layers.size(), MAX_LAYERS).withStyle(ChatFormatting.WHITE).append("  ");
        long seconds = (Math.max(0, ticks) + 19) / 20;
        String time = String.format("%d:%02d", seconds / 60, seconds % 60);
        switch (phase) {
            case EMPTY -> line.append(Component.translatable(key + "empty").withStyle(ChatFormatting.GRAY));
            case WAITING -> line.append(Component.translatable(key + "waiting", time).withStyle(ChatFormatting.YELLOW));
            case COMPOSTING -> line.append(Component.translatable(key + (hasMeat() ? "composting_meat" : "composting"), time).withStyle(ChatFormatting.GOLD));
            case DONE -> line.append(Component.translatable(key + "done").withStyle(ChatFormatting.GREEN));
        }
        if (phase == Phase.DONE && result != null) line.append("  ").append(CompostItem.describe(result));
        return line;
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        layers.clear();
        layers.addAll(input.read("layers", Layer.CODEC.listOf()).orElse(List.of()));
        phase = input.read("phase", Phase.CODEC).orElse(Phase.EMPTY);
        ticks = input.getIntOr("ticks", 0);
        result = input.read("result", CompostContents.CODEC).orElse(null);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.store("layers", Layer.CODEC.listOf(), List.copyOf(layers));
        output.store("phase", Phase.CODEC, phase);
        output.putInt("ticks", ticks);
        output.storeNullable("result", CompostContents.CODEC, result);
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
