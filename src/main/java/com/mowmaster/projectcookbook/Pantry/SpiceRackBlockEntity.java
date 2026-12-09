package com.mowmaster.projectcookbook.Pantry;

import com.mowmaster.mowlib.tint.ITintHolder;
import com.mowmaster.projectcookbook.Registry.PCBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemStacksResourceHandler;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * A spice rack's jars, one per slot (RackLayout), and the colour it was given by a block (MowLib tint region 0).
 * Each jar is a kitchen container where it stands. Pipes and hoppers can feed it spices (a one-slot inbox that only
 * takes what some jar on it has room for); the rack shares them out into its jars. Broken, the rack drops its jars
 * (and anything still in the inbox) and keeps its colour.
 */
public class SpiceRackBlockEntity extends BlockEntity implements ITintHolder {
    private final ItemStack[] jars;
    private int color = PantryStorageBlockEntity.WHITE;
    private final Inbox inbox = new Inbox();

    public SpiceRackBlockEntity(BlockPos pos, BlockState state) {
        super(PCBlockEntities.SPICE_RACK.get(), pos, state);
        jars = new ItemStack[RackLayout.slots(isLarge(state))];
        java.util.Arrays.fill(jars, ItemStack.EMPTY);
    }

    private static boolean isLarge(BlockState state) {
        return state.getBlock() instanceof SpiceRackBlock rack && rack.large();
    }

    public boolean large() {
        return isLarge(getBlockState());
    }

    public int slots() {
        return jars.length;
    }

    public ItemStack jar(int slot) {
        return slot >= 0 && slot < jars.length ? jars[slot] : ItemStack.EMPTY;
    }

    /** Whether this jar fits the rack: small jars on the small rack, large on the large. */
    public boolean fits(ItemStack stack) {
        return stack.getItem() instanceof SpiceJarItem jar && (jar.capacity() > 8) == large();
    }

    public void setJar(int slot, ItemStack stack) {
        jars[slot] = stack.isEmpty() ? ItemStack.EMPTY : stack.copyWithCount(1);
        changed();
    }

    /** A jar on the rack as a container (null if the slot is empty). */
    public @Nullable PantryContainer container(int slot) {
        ItemStack jar = jar(slot);
        if (jar.isEmpty()) return null;
        return SpiceJarItem.container(jar, this::changed);
    }

    // ---- Automation: the inbox pipes and hoppers fill ----

    public Inbox inbox() {
        return inbox;
    }

    /** Whether some jar on the rack can take this. */
    private boolean someJarTakes(ItemStack stack) {
        for (int slot = 0; slot < jars.length; slot++) {
            PantryContainer jar = container(slot);
            if (jar != null && Pantry.accepts(jar, stack.getItem()) && Pantry.room(jar) > 0) return true;
        }
        return false;
    }

    /** One slot for pipes and hoppers to put spices in, as long as some jar on the rack has room for them. */
    public class Inbox extends ItemStacksResourceHandler {
        public Inbox() {
            super(1);
        }

        @Override
        public boolean isValid(int index, ItemResource resource) {
            return !resource.isEmpty() && PantryIngredient.of(resource.toStack(1)) != null && someJarTakes(resource.toStack(1));
        }

        /** Pipes can't take anything back out (left-click the jars for that). */
        @Override
        public int extract(int index, ItemResource resource, int amount, TransactionContext transaction) {
            return 0;
        }

        @Override
        protected void onContentsChanged(int index, ItemStack previousContents) {
            setChanged();
        }

        /** Shares out what's waiting into the jars: those already holding it first, then empty ones. */
        private void feed() {
            ItemResource resource = getResource(0);
            int amount = (int) getAmountAsLong(0);
            if (resource.isEmpty() || amount <= 0) return;
            ItemStack stack = resource.toStack(amount);
            for (int pass = 0; pass < 2 && !stack.isEmpty(); pass++) {
                for (int slot = 0; slot < jars.length && !stack.isEmpty(); slot++) {
                    PantryContainer jar = container(slot);
                    if (jar == null || (pass == 0) == jar.contents().isEmpty()) continue;
                    Pantry.insertStack(jar, stack);
                }
            }
            if (stack.getCount() != amount) set(0, stack.isEmpty() ? ItemResource.EMPTY : resource, stack.getCount());
        }
    }

    public static void tick(net.minecraft.world.level.Level level, BlockPos pos, BlockState state, SpiceRackBlockEntity rack) {
        if (!level.isClientSide() && level.getGameTime() % 10 == 0) rack.inbox.feed();
    }

    public int color() {
        return color;
    }

    public void setRackColor(int rgb) {
        color = rgb & 0xFFFFFF;
        changed();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
    }

    @Override
    public int getColor(int region) {
        return color;
    }

    @Override
    public void setColor(int region, int rgb) {
        setRackColor(rgb);
    }

    @Override
    public int getTint(int tintIndex) {
        return color;
    }

    /** Broken: its jars drop. */
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (level == null || level.isClientSide()) return;
        for (ItemStack jar : jars) if (!jar.isEmpty()) Block.popResource(level, pos, jar);
        java.util.Arrays.fill(jars, ItemStack.EMPTY);
        ItemResource waiting = inbox.getResource(0);
        int amount = (int) inbox.getAmountAsLong(0);
        if (!waiting.isEmpty() && amount > 0) Block.popResource(level, pos, waiting.toStack(amount));
    }

    private void changed() {
        setChanged();
        if (level != null && !level.isClientSide()) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    @Override
    protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        DyedItemColor dyed = components.get(DataComponents.DYED_COLOR);
        color = dyed != null ? dyed.rgb() : PantryStorageBlockEntity.WHITE;
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if (color != PantryStorageBlockEntity.WHITE) components.set(DataComponents.DYED_COLOR, new DyedItemColor(color));
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        java.util.Arrays.fill(jars, ItemStack.EMPTY);
        List<ItemStack> saved = input.read("jars", ItemStack.OPTIONAL_CODEC.listOf()).orElse(List.of());
        for (int i = 0; i < saved.size() && i < jars.length; i++) jars[i] = saved.get(i);
        int old = color;
        color = input.getIntOr("color", PantryStorageBlockEntity.WHITE);
        inbox.deserialize(input.childOrEmpty("inbox"));
        if (level != null && level.isClientSide() && old != color) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.store("jars", ItemStack.OPTIONAL_CODEC.listOf(), new ArrayList<>(List.of(jars)));
        output.putInt("color", color);
        inbox.serialize(output.child("inbox"));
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
