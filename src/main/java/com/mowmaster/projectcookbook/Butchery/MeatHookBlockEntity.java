package com.mowmaster.projectcookbook.Butchery;

import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Quality.QualityHelper;
import com.mowmaster.projectcookbook.Registry.PCBlockEntities;
import com.mowmaster.projectcookbook.Registry.PCDataComponents;
import com.mowmaster.projectcookbook.Registry.PCDataMaps;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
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
 * A carcass hanging on a meat hook: it bleeds while it hangs (fully bled meat is a quality star better), then is skinned
 * and butchered with a butcher's knife, a few strokes each. Ticks on both sides so the bleeding countdown shown to
 * players moves smoothly.
 */
public class MeatHookBlockEntity extends BlockEntity {
    private @Nullable ItemStackTemplate carcass;
    private boolean skinned;
    /** Whether it had bled fully when it was skinned. */
    private boolean bled;
    private int bleedTicks;
    private int strokes;

    public MeatHookBlockEntity(BlockPos pos, BlockState state) {
        super(PCBlockEntities.MEAT_HOOK.get(), pos, state);
    }

    public @Nullable ItemStackTemplate carcass() {
        return carcass;
    }

    public boolean isSkinned() {
        return skinned;
    }

    public int strokes() {
        return strokes;
    }

    public static @Nullable EntityType<?> animal(ItemStack carcass) {
        Identifier id = carcass.get(PCDataComponents.CARCASS.get());
        return id == null ? null : BuiltInRegistries.ENTITY_TYPE.getOptional(id).orElse(null);
    }

    public static @Nullable CarcassData data(ItemStack carcass) {
        EntityType<?> type = animal(carcass);
        return type == null ? null : type.builtInRegistryHolder().getData(PCDataMaps.CARCASSES);
    }

    public @Nullable CarcassData data() {
        return carcass == null ? null : data(carcass.create());
    }

    public boolean isFullyBled() {
        CarcassData data = data();
        return data != null && bleedTicks >= data.bleedSeconds() * 20;
    }

    public boolean isBleeding() {
        return carcass != null && !skinned && !isFullyBled();
    }

    public void hang(ItemStack stack) {
        carcass = ItemStackTemplate.fromNonEmptyStack(stack, 1);
        skinned = false;
        bled = false;
        bleedTicks = 0;
        strokes = 0;
        changed();
    }

    /** Takes the carcass back down, before any knife work. */
    public ItemStack takeDown() {
        if (carcass == null || skinned || strokes > 0) return ItemStack.EMPTY;
        ItemStack stack = carcass.create();
        carcass = null;
        changed();
        return stack;
    }

    /**
     * One knife stroke. Returns what it drops: the skins when skinning finishes, the cuts when butchering finishes.
     * Cuts are the carcass's quality, +1 if it bled fully, then improved by the knife (a quality tool).
     */
    public List<ItemStack> stroke(ItemStack knife) {
        CarcassData data = data();
        List<ItemStack> drops = new ArrayList<>();
        if (carcass == null || data == null) return drops;
        strokes++;

        if (!skinned) {
            if (strokes >= data.skinStrokes()) {
                for (ItemStackTemplate skin : data.skins()) drops.add(skin.create());
                bled = isFullyBled();
                skinned = true;
                strokes = 0;
            }
        } else if (strokes >= data.butcherStrokes()) {
            ItemStack carcassStack = carcass.create();
            int base = QualityHelper.getLevel(carcassStack) + (bled ? 1 : 0);
            QualityHelper.withLevel(carcassStack, base);
            int quality = QualityHelper.computeCraftedLevel(List.of(carcassStack, knife));
            for (ItemStackTemplate cut : data.cuts()) {
                drops.add(QualityHelper.withLevel(cut.create(), quality));
            }
            carcass = null;
            skinned = false;
            strokes = 0;
        }
        changed();
        return drops;
    }

    public static void tick(Level level, BlockPos pos, BlockState state, MeatHookBlockEntity hook) {
        if (hook.carcass == null || hook.skinned) return;
        CarcassData data = hook.data();
        if (data != null && hook.bleedTicks < data.bleedSeconds() * 20) {
            hook.bleedTicks++;
            // Tell clients when it's done bleeding (they count along in between)
            if (!level.isClientSide() && hook.bleedTicks == data.bleedSeconds() * 20) hook.changed();
        }
        if (!level.isClientSide()) hook.setChanged();
    }

    /** Breaking the hook drops a carcass nobody has started on. */
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (level != null && carcass != null && !skinned && strokes == 0) Block.popResource(level, pos, carcass.create());
    }

    public @Nullable Component status() {
        if (carcass == null) return null;
        CarcassData data = data();
        MutableComponent line = Component.empty().append(carcass.create().getHoverName()).append("  ");
        if (data == null) return line;
        if (skinned) {
            line.append(Component.translatable("meat_hook." + PCReferences.MODID + ".butcher", strokes, data.butcherStrokes()).withStyle(ChatFormatting.GRAY));
        } else if (!isFullyBled()) {
            long seconds = (data.bleedSeconds() * 20L - bleedTicks) / 20;
            line.append(Component.translatable("meat_hook." + PCReferences.MODID + ".bleeding", String.format("%d:%02d", seconds / 60, seconds % 60)).withStyle(ChatFormatting.RED));
            if (strokes > 0) line.append("  ").append(Component.translatable("meat_hook." + PCReferences.MODID + ".skin", strokes, data.skinStrokes()).withStyle(ChatFormatting.GRAY));
        } else {
            line.append(Component.translatable("meat_hook." + PCReferences.MODID + ".bled").withStyle(ChatFormatting.GREEN)).append("  ");
            line.append(Component.translatable("meat_hook." + PCReferences.MODID + ".skin", strokes, data.skinStrokes()).withStyle(ChatFormatting.GRAY));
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
        carcass = input.read("carcass", ItemStackTemplate.CODEC).orElse(null);
        skinned = input.getBooleanOr("skinned", false);
        bled = input.getBooleanOr("bled", false);
        bleedTicks = input.getIntOr("bleed_ticks", 0);
        strokes = input.getIntOr("strokes", 0);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.storeNullable("carcass", ItemStackTemplate.CODEC, carcass);
        output.putBoolean("skinned", skinned);
        output.putBoolean("bled", bled);
        output.putInt("bleed_ticks", bleedTicks);
        output.putInt("strokes", strokes);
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
