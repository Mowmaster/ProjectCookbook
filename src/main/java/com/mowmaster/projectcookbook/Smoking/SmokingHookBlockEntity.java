package com.mowmaster.projectcookbook.Smoking;

import com.mowmaster.projectcookbook.Brewing.Ageing;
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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/**
 * A smoking hook's piece of meat, smoked while the hook stands in smoke (SmokedFood); out of the smoke, something that
 * cures in the air (HangCuring: seasoned pork cheek) cures, and becomes its result a quality star better.
 */
public class SmokingHookBlockEntity extends BlockEntity {
    /** How often the meat takes on smoke, in ticks. */
    public static final int STEP = 20;

    private ItemStack item = ItemStack.EMPTY;
    /** Ticks it has hung curing in the air. */
    private int airTicks;

    public SmokingHookBlockEntity(BlockPos pos, BlockState state) {
        super(PCBlockEntities.SMOKING_HOOK.get(), pos, state);
    }

    public ItemStack item() {
        return item;
    }

    public void setItem(ItemStack stack) {
        item = stack;
        airTicks = 0;
        changed();
    }

    public static void tick(Level level, BlockPos pos, BlockState state, SmokingHookBlockEntity hook) {
        if (hook.item.isEmpty() || (level.getGameTime() + pos.asLong()) % STEP != 0) return;
        Smoke.At smoke = Smoke.at(level, pos);
        if (smoke == null) {
            // Out of the smoke: air-curing
            HangCuring curing = HangCuring.of(hook.item);
            if (curing == null) return;
            hook.airTicks += STEP;
            if (hook.airTicks >= curing.ticks()) {
                int quality = com.mowmaster.projectcookbook.Quality.QualityHelper.getLevel(hook.item);
                hook.item = com.mowmaster.projectcookbook.Food.Prepared.mark(com.mowmaster.projectcookbook.Quality.QualityHelper.withLevel(curing.result().create(), quality + 1));
                hook.airTicks = 0;
                hook.changed();
            } else {
                hook.setChanged();
            }
            return;
        }
        net.minecraft.world.item.Item before = hook.item.getItem();
        hook.item = SmokedFood.smoke(hook.item, smoke.heat(), smoke.woods(), STEP, Ageing.today(level));
        // Clients redraw it when it changes (cooked through), and now and then for its status
        if (hook.item.getItem() != before || level.getGameTime() % (STEP * 10) < STEP) hook.changed();
        else hook.setChanged();
    }

    /** Broken: the meat drops. */
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (level != null && !level.isClientSide() && !item.isEmpty()) Block.popResource(level, pos, item);
        item = ItemStack.EMPTY;
    }

    /** What's hanging, how cooked, and the smoke it's in. */
    public @Nullable Component status() {
        if (item.isEmpty()) return null;
        MutableComponent line = Component.empty().append(item.getHoverName()).append("  ");
        SmokedFood smoked = SmokedFood.of(item);
        if (smoked != null) {
            if (!smoked.cooked()) line.append(Component.translatable("smoked.projectcookbook.cooking", Math.round(smoked.cook() * 100)).withStyle(ChatFormatting.YELLOW)).append("  ");
            else line.append(smoked.describe().getFirst()).append("  ");
        }
        SmokeHeat heat = level != null ? Smoke.heat(getBlockState()) : null;
        line.append(heat != null ? heat.displayName() : Component.translatable("smoking_hook.projectcookbook.no_smoke").withStyle(ChatFormatting.GRAY));
        return line;
    }

    private void changed() {
        setChanged();
        if (level != null && !level.isClientSide()) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        item = input.read("item", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
        airTicks = input.getIntOr("air_ticks", 0);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.store("item", ItemStack.OPTIONAL_CODEC, item);
        output.putInt("air_ticks", airTicks);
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
