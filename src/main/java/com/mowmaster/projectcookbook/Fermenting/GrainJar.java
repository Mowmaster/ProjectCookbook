package com.mowmaster.projectcookbook.Fermenting;

import com.mowmaster.projectcookbook.Brewing.FermentingJarBlockEntity;
import com.mowmaster.projectcookbook.Items.FirstDraftItemRegistry;
import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Quality.QualityHelper;
import com.mowmaster.projectcookbook.Skills.Skill;
import com.mowmaster.projectcookbook.Skills.Skills;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import org.jspecify.annotations.Nullable;

/**
 * What a fermenting jar or clay jar does with grain (GrainBatch): bread or crushed grain into plain water (kvass,
 * boza), flour into an empty jar (tarhana); sugar, honey or yogurt to start it; a sourdough starter to hurry it; and
 * bottles, bowls or a left-click to take it out. Trains Brewing, which caps what comes out. The hydrometer reads it.
 */
public final class GrainJar {
    private GrainJar() {}

    private static void say(Player player, String key) {
        player.sendOverlayMessage(Component.translatable("grain." + PCReferences.MODID + "." + key));
    }

    /** Uses the item up, giving back what crafting would (a bowl from yogurt, a bottle from honey), or wears a starter bottle. */
    private static void useUp(ItemStack stack, Player player, Level level, BlockPos pos, InteractionHand hand) {
        if (stack.is(FirstDraftItemRegistry.FIRSTDRAFT_TOOL_YEAST_PRIMITIVE.get())) {
            stack.hurtAndBreak(1, player, hand);
            return;
        }
        ItemStackTemplate remainder = stack.getItem().getCraftingRemainder();
        ItemStack left = remainder != null ? remainder.create() : ItemStack.EMPTY;
        stack.consume(1, player);
        if (!left.isEmpty() && !player.getInventory().add(left)) Block.popResource(level, pos.above(), left);
    }

    private static void give(Player player, InteractionHand hand, ItemStack container, ItemStack result, Level level, BlockPos pos) {
        if (!container.isEmpty() && !player.getAbilities().instabuild) container.shrink(1);
        if (!player.getInventory().add(result)) Block.popResource(level, pos.above(), result);
    }

    /** Handles a grain use of the jar with an item, or returns null to let the jar handle it otherwise. */
    public static @Nullable InteractionResult use(FermentingJarBlockEntity jar, ItemStack stack, Level level, BlockPos pos, Player player, InteractionHand hand) {
        boolean server = !level.isClientSide();
        long now = jar.now();
        GrainBatch batch = jar.grain();
        boolean grainStage = jar.stage() == FermentingJarBlockEntity.Stage.GRAIN && batch != null;

        // Bread, crushed grain or flour
        GrainBatch.Kind starts = jar.stage() == FermentingJarBlockEntity.Stage.EMPTY ? GrainBatch.kindFor(stack, false)
                : jar.isPlainWater() ? GrainBatch.kindFor(stack, true) : null;
        if (starts != null && !grainStage && (starts != GrainBatch.Kind.KVASS && starts != GrainBatch.Kind.BOZA || jar.volume() >= GrainBatch.BUCKET)) {
            if (server) {
                jar.startGrain(starts);
                jar.grain().addGrain(QualityHelper.getLevel(stack), now);
                stack.consume(1, player);
                jar.grainChanged();
                level.playSound(null, pos, SoundEvents.GENERIC_SPLASH, SoundSource.BLOCKS, 0.4F, 1.3F);
            }
            return InteractionResult.SUCCESS;
        }
        if (!grainStage) return null;

        if (batch.canAddGrain(stack)) {
            if (server) {
                batch.addGrain(QualityHelper.getLevel(stack), now);
                stack.consume(1, player);
                if (batch.started()) say(player, "started");
                jar.grainChanged();
                level.playSound(null, pos, SoundEvents.GENERIC_SPLASH, SoundSource.BLOCKS, 0.4F, 1.3F);
            }
            return InteractionResult.SUCCESS;
        }
        if (batch.canAddHelper(stack)) {
            if (server) {
                batch.addHelper(QualityHelper.getLevel(stack), now);
                useUp(stack, player, level, pos, hand);
                if (batch.started()) {
                    say(player, "started");
                    Skills.award(player, Skill.BREWING, 2);
                }
                jar.grainChanged();
                level.playSound(null, pos, SoundEvents.BOTTLE_EMPTY, SoundSource.BLOCKS, 0.6F, 1.1F);
            }
            return InteractionResult.SUCCESS;
        }
        if (GrainBatch.isStarter(stack)) {
            if (!batch.canAddStarter()) return InteractionResult.FAIL;
            if (server) {
                batch.addStarter();
                useUp(stack, player, level, pos, hand);
                say(player, "starter");
                jar.grainChanged();
                level.playSound(null, pos, SoundEvents.SLIME_BLOCK_PLACE, SoundSource.BLOCKS, 0.5F, 1.3F);
            }
            return InteractionResult.SUCCESS;
        }
        if (batch.canTake(stack, now)) {
            if (server) {
                give(player, hand, stack, Skills.cap(batch.take(), player, Skill.BREWING), level, pos);
                jar.grainChanged();
                level.playSound(null, pos, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 0.8F, 1.0F);
            }
            return InteractionResult.SUCCESS;
        }
        if ((stack.is(net.minecraft.world.item.Items.GLASS_BOTTLE) || stack.is(net.minecraft.world.item.Items.BOWL)) && !batch.isDone(now)) {
            if (server) say(player, "not_ready");
            return InteractionResult.FAIL;
        }
        return null;
    }

    /** Left-click (FermentingJarBlock.take): takes tarhana dough out once it's done. Returns null to let the jar handle it otherwise. */
    public static @Nullable InteractionResult useEmpty(FermentingJarBlockEntity jar, Level level, BlockPos pos, Player player) {
        GrainBatch batch = jar.grain();
        if (player.isShiftKeyDown() || jar.stage() != FermentingJarBlockEntity.Stage.GRAIN || batch == null || batch.kind() != GrainBatch.Kind.TARHANA) return null;
        long now = jar.now();
        if (!batch.canTake(ItemStack.EMPTY, now)) {
            if (!level.isClientSide()) say(player, "not_ready");
            return InteractionResult.FAIL;
        }
        if (!level.isClientSide()) {
            ItemStack dough = Skills.cap(batch.take(), player, Skill.BREWING);
            if (!player.getInventory().add(dough)) Block.popResource(level, pos.above(), dough);
            jar.grainChanged();
            level.playSound(null, pos, SoundEvents.SLIME_BLOCK_BREAK, SoundSource.BLOCKS, 0.5F, 1.2F);
        }
        return InteractionResult.SUCCESS;
    }
}
