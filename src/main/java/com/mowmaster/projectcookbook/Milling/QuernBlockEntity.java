package com.mowmaster.projectcookbook.Milling;

import com.mowmaster.mowlib.blockentity.CBSyncedBlockEntity;
import com.mowmaster.mowlib.slots.IModelSlots;
import com.mowmaster.mowlib.slots.ModelSlot;
import com.mowmaster.mowlib.slots.ModelSlotHandler;
import com.mowmaster.mowlib.util.CBPixelBox;
import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Pantry.Pantry;
import com.mowmaster.projectcookbook.Pantry.PantryContainer;
import com.mowmaster.projectcookbook.Quality.QualityHelper;
import com.mowmaster.projectcookbook.Registry.PCBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * A quern's input (a stack of one thing it grinds, in the hole in the middle of the top), what it has ground (kept in
 * the base until taken), and its turning. Each full turn of the top (TURN_TICKS: a right-click, or a redstone pulse)
 * grinds one input into its MillingRecipe's yield for the input's quality, keeping the quality. That goes first into
 * a kitchen container right under the quern (a canister, bag or placed jar that takes it), and what's left into the
 * base. It only turns when all of it has somewhere to go.
 * Hoppers and pipes put into the hole from the top or the sides, and take what's ground out of the bottom
 * (ModelSlotHandler). The client keeps its own count while turning, for the top's animation.
 */
public class QuernBlockEntity extends CBSyncedBlockEntity implements IModelSlots {
    public static final int TURN_TICKS = 40;
    public static final int LIMIT = 64;
    /** The hole in the middle of the top, and the base under it, in model pixels (the quern doesn't turn with facing). */
    public static final CBPixelBox HOLE = new CBPixelBox(5, 12, 5, 11, 16.5, 11);
    public static final CBPixelBox BASE = new CBPixelBox(0, 0, 0, 16, 12, 16);

    private final ModelSlotHandler inputHandler = new ModelSlotHandler(this, ModelSlot.Role.INPUT);
    private final ModelSlotHandler outputHandler = new ModelSlotHandler(this, ModelSlot.Role.OUTPUT);

    private ItemStack input = ItemStack.EMPTY;
    private ItemStack output = ItemStack.EMPTY;
    /** Ticks into the turn, or -1 when still. */
    private int turn = -1;

    public QuernBlockEntity(BlockPos pos, BlockState state) {
        super(PCBlockEntities.QUERN.get(), pos, state);
    }

    public ItemStack getInput() { return input; }
    public ItemStack getOutput() { return output; }
    public boolean isTurning() { return turn >= 0; }

    /** Degrees the top has turned (0-360) this turn, with the partial tick. */
    public float angle(float partialTick) {
        return turn < 0 ? 0 : Math.min(1F, (turn + partialTick) / TURN_TICKS) * 360F;
    }

    /** Hoppers and pipes: into the hole from above and the sides, what's ground out of the bottom. */
    public ModelSlotHandler handler(@Nullable Direction side) {
        return side == Direction.DOWN ? outputHandler : inputHandler;
    }

    // ---- clicking (ModelSlotInteractions: right-click the hole to put in, left-click it or the base to take out) ----

    @Override
    public List<ModelSlot> slots() {
        ModelSlot hole = ModelSlot.ofStack(HOLE, stack -> MillingRecipe.of(stack) != null, LIMIT, () -> input, stack -> input = stack, this::sync);
        // Taking out of the hole waits for the turn to end
        ModelSlot.Extractor takeInput = max -> isTurning() ? ItemStack.EMPTY : hole.extractor().extract(max);
        return List.of(
                new ModelSlot(HOLE, hole.accepts(), hole.inserter(), () -> input, takeInput, ModelSlot.Role.INPUT, LIMIT),
                ModelSlot.output(BASE, () -> output, stack -> output = stack, this::sync));
    }

    // ---- grinding ----

    /** What one input grinds into now (empty if nothing). */
    private ItemStack result() {
        MillingRecipe recipe = MillingRecipe.of(input);
        if (recipe == null) return ItemStack.EMPTY;
        ItemStack result = recipe.result().create();
        result.setCount(recipe.yield(QualityHelper.getLevel(input)));
        return QualityHelper.copyLevel(input, result);
    }

    private @Nullable PantryContainer below() {
        return level != null && level.getBlockEntity(worldPosition.below()) instanceof PantryContainer container ? container : null;
    }

    /** Whether all of one input's grinding has somewhere to go: the container below, then the base. */
    private boolean fits(ItemStack result) {
        if (result.isEmpty()) return false;
        int room = 0;
        PantryContainer container = below();
        if (container != null && Pantry.accepts(container, result.getItem())) room += Pantry.room(container);
        if (output.isEmpty()) room += result.getMaxStackSize();
        else if (ItemStack.isSameItemSameComponents(output, result)) room += output.getMaxStackSize() - output.getCount();
        return room >= result.getCount();
    }

    /** Starts a turn if there's something to grind, room for it, and it isn't already turning. True if it started. */
    public boolean startTurn(Level level) {
        if (isTurning() || input.isEmpty() || !fits(result())) return false;
        turn = 0;
        level.playSound(null, worldPosition, SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 0.6F, 0.9F + level.getRandom().nextFloat() * 0.2F);
        sync();
        return true;
    }

    /** Tells a player turning it that there's nowhere for what it grinds to go. */
    public void full(Player player) {
        player.sendOverlayMessage(Component.translatable("quern." + PCReferences.MODID + ".full"));
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, QuernBlockEntity quern) {
        if (quern.turn < 0) return;
        quern.turn++;
        if (quern.turn < TURN_TICKS) {
            quern.setChanged();
            return;
        }
        quern.turn = -1;
        quern.grindOne(level);
        quern.sync();
    }

    /** Client side: just count, for the animation. */
    public static void clientTick(Level level, BlockPos pos, BlockState state, QuernBlockEntity quern) {
        if (quern.turn >= 0 && quern.turn < TURN_TICKS) quern.turn++;
    }

    /** One input ground: into the container below, then the base (anything left over, which fits() prevents, drops). */
    private void grindOne(Level level) {
        ItemStack result = result();
        if (result.isEmpty()) return;
        input.shrink(1);
        if (input.isEmpty()) input = ItemStack.EMPTY;
        PantryContainer container = below();
        if (container != null) result.shrink(Pantry.insert(container, result.getItem(), result.getCount(), QualityHelper.getLevel(result)));
        if (!result.isEmpty()) {
            if (output.isEmpty()) {
                output = result.split(Math.min(result.getCount(), result.getMaxStackSize()));
            } else if (ItemStack.isSameItemSameComponents(output, result)) {
                int moved = Math.min(result.getCount(), output.getMaxStackSize() - output.getCount());
                output.grow(moved);
                result.shrink(moved);
            }
        }
        if (!result.isEmpty()) Containers.dropItemStack(level, worldPosition.getX() + 0.5, worldPosition.getY() + 1.0, worldPosition.getZ() + 0.5, result);
        level.playSound(null, worldPosition, SoundEvents.SAND_BREAK, SoundSource.BLOCKS, 0.7F, 1.2F);
    }

    // ---- saving ----

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        if (!input.isEmpty()) out.store("input", ItemStack.OPTIONAL_CODEC, input);
        if (!output.isEmpty()) out.store("output", ItemStack.OPTIONAL_CODEC, output);
        out.putInt("turn", turn);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        input = in.read("input", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
        output = in.read("output", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
        turn = in.getIntOr("turn", -1);
    }

    /** Broken: what's in the hole and the base drops. */
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (level == null) return;
        if (!input.isEmpty()) Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, input);
        if (!output.isEmpty()) Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, output);
    }
}
