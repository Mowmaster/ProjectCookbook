package com.mowmaster.projectcookbook.Milling;

import com.mowmaster.mowlib.blockentity.CBSyncedBlockEntity;
import com.mowmaster.mowlib.slots.IModelSlots;
import com.mowmaster.mowlib.slots.ModelSlot;
import com.mowmaster.mowlib.slots.ModelSlotHandler;
import com.mowmaster.mowlib.storage.StorageInteractions;
import com.mowmaster.mowlib.util.CBPixelBox;
import com.mowmaster.projectcookbook.Pantry.Pantry;
import com.mowmaster.projectcookbook.Pantry.PantryContainer;
import com.mowmaster.projectcookbook.Quality.QualityHelper;
import com.mowmaster.projectcookbook.Registry.PCBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * A quern's input (a stack of one thing it grinds, in the hole in the middle of the top) and its turning. Each full
 * turn of the top (TURN_TICKS: a right-click, or a redstone pulse) grinds one input into its MillingRecipe's yield for
 * the input's quality, keeping the quality. What it grinds is pushed out (deliver), in this order:
 *   a kitchen container right under it (a canister, bag or jar that takes it)
 *   a hopper (or anything else that takes items) right under it
 *   kitchen containers beside it, then chests and anything else beside it that takes items
 *   whatever's left drops on top
 * Hoppers and pipes put into the hole from any side (ModelSlotHandler). The client keeps its own count while turning,
 * for the top's animation.
 */
public class QuernBlockEntity extends CBSyncedBlockEntity implements IModelSlots {
    public static final int TURN_TICKS = 40;
    public static final int LIMIT = 64;
    /** The hole in the middle of the top, in model pixels (the quern doesn't turn with facing). */
    public static final CBPixelBox HOLE = new CBPixelBox(5, 12, 5, 11, 16.5, 11);

    private final ModelSlotHandler inputHandler = new ModelSlotHandler(this, ModelSlot.Role.INPUT);

    private ItemStack input = ItemStack.EMPTY;
    /** Ground before querns pushed their grindings out (they used to keep them in the base): pushed out next grind. */
    private ItemStack leftover = ItemStack.EMPTY;
    /** Ticks into the turn, or -1 when still. */
    private int turn = -1;

    public QuernBlockEntity(BlockPos pos, BlockState state) {
        super(PCBlockEntities.QUERN.get(), pos, state);
    }

    public ItemStack getInput() { return input; }
    public boolean isTurning() { return turn >= 0; }

    /** Degrees the top has turned (0-360) this turn, with the partial tick. */
    public float angle(float partialTick) {
        return turn < 0 ? 0 : Math.min(1F, (turn + partialTick) / TURN_TICKS) * 360F;
    }

    /** Hoppers and pipes: into the hole, from any side (nothing comes out of it: it pushes what it grinds). */
    public ModelSlotHandler handler(@Nullable Direction side) {
        return inputHandler;
    }

    // ---- clicking (ModelSlotInteractions: right-click the hole to put in, left-click it to take out) ----

    @Override
    public List<ModelSlot> slots() {
        ModelSlot hole = ModelSlot.ofStack(HOLE, stack -> MillingRecipe.of(stack) != null, LIMIT, () -> input, stack -> input = stack, this::sync);
        // Taking out of the hole waits for the turn to end
        ModelSlot.Extractor takeInput = max -> isTurning() ? ItemStack.EMPTY : hole.extractor().extract(max);
        return List.of(new ModelSlot(HOLE, hole.accepts(), hole.inserter(), () -> input, takeInput, ModelSlot.Role.INPUT, LIMIT));
    }

    // ---- grinding ----

    /** What one input grinds into now (empty if nothing). */
    private ItemStack result() {
        MillingRecipe recipe = MillingRecipe.of(input);
        if (recipe == null) return ItemStack.EMPTY;
        ItemStack result = recipe.result().create();
        result.setCount(recipe.yield(QualityHelper.getLevel(input)));
        return com.mowmaster.projectcookbook.Food.Prepared.mark(QualityHelper.copyLevel(input, result));
    }

    /** Starts a turn if there's something to grind and it isn't already turning. True if it started. */
    public boolean startTurn(Level level) {
        if (isTurning() || input.isEmpty() || MillingRecipe.of(input) == null) return false;
        turn = 0;
        level.playSound(null, worldPosition, SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 0.6F, 0.9F + level.getRandom().nextFloat() * 0.2F);
        sync();
        return true;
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

    /** One input ground, and pushed out. */
    private void grindOne(Level level) {
        ItemStack result = result();
        if (result.isEmpty()) return;
        input.shrink(1);
        if (input.isEmpty()) input = ItemStack.EMPTY;
        if (!leftover.isEmpty()) {
            deliver(level, leftover);
            leftover = ItemStack.EMPTY;
        }
        deliver(level, result);
        level.playSound(null, worldPosition, SoundEvents.SAND_BREAK, SoundSource.BLOCKS, 0.7F, 1.2F);
    }

    /** Pushes out what it ground: under it (a kitchen container, then a hopper), then beside it, else on top. */
    private void deliver(Level level, ItemStack stack) {
        intoNeighbour(level, Direction.DOWN, stack);
        for (Direction side : Direction.Plane.HORIZONTAL) {
            if (stack.isEmpty()) break;
            intoNeighbour(level, side, stack);
        }
        if (!stack.isEmpty()) Containers.dropItemStack(level, worldPosition.getX() + 0.5, worldPosition.getY() + 1.1, worldPosition.getZ() + 0.5, stack);
    }

    /** As much as goes into the block on this side: a kitchen container first, else whatever takes items there. */
    private void intoNeighbour(Level level, Direction side, ItemStack stack) {
        if (stack.isEmpty()) return;
        BlockPos at = worldPosition.relative(side);
        if (level.getBlockEntity(at) instanceof PantryContainer container) {
            stack.shrink(Pantry.insert(container, stack.getItem(), stack.getCount(), QualityHelper.getLevel(stack)));
            if (stack.isEmpty()) return;
        }
        ResourceHandler<ItemResource> handler = level.getCapability(Capabilities.Item.BLOCK, at, side.getOpposite());
        if (handler != null) stack.shrink(StorageInteractions.insertStack(handler, stack, false));
    }

    // ---- saving ----

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        if (!input.isEmpty()) out.store("input", ItemStack.OPTIONAL_CODEC, input);
        if (!leftover.isEmpty()) out.store("output", ItemStack.OPTIONAL_CODEC, leftover);
        out.putInt("turn", turn);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        input = in.read("input", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
        leftover = in.read("output", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
        turn = in.getIntOr("turn", -1);
    }

    /** Broken: what's in the hole drops. */
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (level == null) return;
        if (!input.isEmpty()) Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, input);
        if (!leftover.isEmpty()) Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, leftover);
    }
}
