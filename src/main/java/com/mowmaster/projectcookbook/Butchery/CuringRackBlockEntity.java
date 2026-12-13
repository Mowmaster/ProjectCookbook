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
 * They cure over a few minutes into jerky, salt pork, dried fish..., a quality star better than the raw piece. Fruit
 * (and fruit soaked in syrup) hangs to dry without salt, into dried and candied fruit.
 * <p>
 * Standing in a smokehouse's smoke (Smoking/SmokeLoggable), it smokes meat instead: hung while it's in smoke, a piece
 * needs no salt and is smoked (Smoking/SmokedFood) for as long as the smoke lasts.
 */
public class CuringRackBlockEntity extends BlockEntity {
    public static final int SLOTS = 4;
    public static final int MAX_SALT = 16;
    /** Salt charges one salt item gives. */
    public static final int SALT_PER_ITEM = 4;
    /** How often meat being smoked takes on smoke, in ticks. */
    public static final int SMOKE_STEP = 20;

    private final List<CuringSlot> slots = new ArrayList<>();
    /** Meat being smoked (hung while the rack stood in smoke). */
    private final List<ItemStack> smoking = new ArrayList<>();
    private int salt;

    public CuringRackBlockEntity(BlockPos pos, BlockState state) {
        super(PCBlockEntities.CURING_RACK.get(), pos, state);
    }

    public List<CuringSlot> slots() {
        return slots;
    }

    public List<ItemStack> smoking() {
        return smoking;
    }

    public boolean inSmoke() {
        return com.mowmaster.projectcookbook.Smoking.Smoke.heat(getBlockState()) != null;
    }

    /** Room, the rack in smoke, and meat that smokes. */
    public boolean canSmoke(ItemStack stack) {
        return slots.size() + smoking.size() < SLOTS && inSmoke()
                && com.mowmaster.projectcookbook.Smoking.SmokedFood.canSmoke(stack, com.mowmaster.projectcookbook.Smoking.SmokingRecipe.Kind.MEAT);
    }

    public void hangToSmoke(ItemStack stack) {
        smoking.add(stack.copyWithCount(1));
        changed();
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
        CuringRecipe recipe = recipe(stack);
        return slots.size() + smoking.size() < SLOTS && recipe != null && (salt > 0 || !recipe.salt());
    }

    public void hang(ItemStack stack) {
        CuringRecipe recipe = recipe(stack);
        if (recipe == null) return;
        slots.add(new CuringSlot(ItemStackTemplate.fromNonEmptyStack(stack, 1), 0, recipe.ticks(), recipe.result()));
        // Fruit dries without salt
        if (recipe.salt()) salt--;
        changed();
    }

    /** Takes a cured piece if there is one (+1 quality star over the raw piece), otherwise the last raw piece back. */
    public ItemStack take() {
        // Smoking meat comes down first
        if (!smoking.isEmpty()) {
            ItemStack smoked = smoking.removeLast();
            changed();
            return smoked;
        }
        for (int i = 0; i < slots.size(); i++) {
            if (slots.get(i).isDone()) {
                CuringSlot slot = slots.remove(i);
                changed();
                return com.mowmaster.projectcookbook.Food.Prepared.mark(QualityHelper.withLevel(slot.result().create(), QualityHelper.getLevel(slot.input().create()) + 1));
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
            // Meat on a rack in smoke takes on smoke
            if (!rack.smoking.isEmpty() && (level.getGameTime() + pos.asLong()) % SMOKE_STEP == 0) {
                com.mowmaster.projectcookbook.Smoking.Smoke.At smoke = com.mowmaster.projectcookbook.Smoking.Smoke.at(level, pos);
                if (smoke != null) {
                    for (int i = 0; i < rack.smoking.size(); i++) {
                        ItemStack before = rack.smoking.get(i);
                        ItemStack after = com.mowmaster.projectcookbook.Smoking.SmokedFood.smoke(before, smoke.heat(), smoke.woods(), SMOKE_STEP,
                                com.mowmaster.projectcookbook.Brewing.Ageing.today(level));
                        rack.smoking.set(i, after);
                        if (after.getItem() != before.getItem()) finished = true;
                    }
                    rack.setChanged();
                }
            }
            if (finished) rack.changed();
            else if (!rack.slots.isEmpty()) rack.setChanged();
        }
    }

    /** Breaking the rack drops everything on it (cured pieces cured). */
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (level == null) return;
        while (!slots.isEmpty() || !smoking.isEmpty()) Block.popResource(level, pos, take());
    }

    public @Nullable Component status() {
        if (slots.isEmpty() && smoking.isEmpty() && salt == 0) return null;
        MutableComponent line = Component.translatable("curing_rack." + PCReferences.MODID + ".salt", salt, MAX_SALT).withStyle(salt > 0 ? ChatFormatting.WHITE : ChatFormatting.RED);
        for (ItemStack meat : smoking) {
            line.append("  ");
            var smoked = com.mowmaster.projectcookbook.Smoking.SmokedFood.of(meat);
            if (smoked == null || !smoked.cooked()) line.append(Component.translatable("smoked." + PCReferences.MODID + ".cooking", smoked == null ? 0 : Math.round(smoked.cook() * 100)).withStyle(ChatFormatting.YELLOW));
            else line.append(Component.translatable("smoked." + PCReferences.MODID + ".done").withStyle(ChatFormatting.GREEN));
        }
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
        smoking.clear();
        smoking.addAll(input.read("smoking", ItemStack.OPTIONAL_CODEC.listOf()).orElse(List.of()));
        smoking.removeIf(ItemStack::isEmpty);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.store("slots", CuringSlot.CODEC.listOf(), List.copyOf(slots));
        output.putInt("salt", salt);
        output.store("smoking", ItemStack.OPTIONAL_CODEC.listOf(), List.copyOf(smoking));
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
