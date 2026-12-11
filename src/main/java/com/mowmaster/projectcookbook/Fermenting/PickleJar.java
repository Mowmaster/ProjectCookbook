package com.mowmaster.projectcookbook.Fermenting;

import com.mowmaster.projectcookbook.Brewing.FermentingJarBlockEntity;
import com.mowmaster.projectcookbook.Items.FirstDraftItemRegistry;
import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Quality.QualityHelper;
import com.mowmaster.projectcookbook.Registry.PCFermenting;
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
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import org.jspecify.annotations.Nullable;

/**
 * What a fermenting jar or clay jar does with pickles (PickleBatch): vinegar bottles into an empty jar, or salt into a
 * jar of plain water; then vegetables (anything in projectcookbook:pickling for that way); taken out by hand once
 * they're done. Pickling trains Brewing, which caps them. The hydrometer reads it.
 */
public final class PickleJar {
    private PickleJar() {}

    private static void say(Player player, String key) {
        player.sendOverlayMessage(Component.translatable("pickle." + PCReferences.MODID + "." + key));
    }

    /** Handles a pickling use of the jar with an item, or returns null to let the jar handle it otherwise. */
    public static @Nullable InteractionResult use(FermentingJarBlockEntity jar, ItemStack stack, Level level, BlockPos pos, Player player, InteractionHand hand) {
        boolean server = !level.isClientSide();
        long now = jar.now();
        PickleBatch batch = jar.pickles();
        boolean pickling = jar.stage() == FermentingJarBlockEntity.Stage.PICKLE && batch != null;

        // Vinegar: into an empty jar, or more before anything's in
        if (stack.is(PCFermenting.VINEGAR.get()) && (jar.stage() == FermentingJarBlockEntity.Stage.EMPTY || pickling)) {
            if (pickling && !batch.canAddVinegar()) {
                if (server) say(player, "cant_add");
                return InteractionResult.FAIL;
            }
            if (server) {
                jar.addPickleVinegar(QualityHelper.getLevel(stack));
                ItemStack bottle = new ItemStack(Items.GLASS_BOTTLE);
                stack.consume(1, player);
                if (!player.getInventory().add(bottle)) Block.popResource(level, pos.above(), bottle);
                level.playSound(null, pos, SoundEvents.BOTTLE_EMPTY, SoundSource.BLOCKS, 1.0F, 1.0F);
            }
            return InteractionResult.SUCCESS;
        }
        // Salt: into plain water (a brine), or more of it
        if (stack.is(FirstDraftItemRegistry.FIRSTDRAFT_SALT.get()) && (jar.isPlainWater() || (pickling && batch.canSalt()))) {
            if (server) {
                jar.addPickleSalt();
                stack.consume(1, player);
                level.playSound(null, pos, SoundEvents.SAND_PLACE, SoundSource.BLOCKS, 0.5F, 1.4F);
            }
            return InteractionResult.SUCCESS;
        }
        if (!pickling) return null;

        // Something to pickle
        if (PickleBatch.resultFor(stack, batch.isVinegar()).isPresent()) {
            if (!batch.canAdd(stack)) {
                if (server) say(player, batch.saltNeeded() > 0 ? "needs_salt" : "full");
                return InteractionResult.FAIL;
            }
            if (server) {
                batch.add(stack, QualityHelper.getLevel(stack), now);
                stack.consume(1, player);
                jar.picklesChanged();
                level.playSound(null, pos, SoundEvents.GENERIC_SPLASH, SoundSource.BLOCKS, 0.4F, 1.3F);
            }
            return InteractionResult.SUCCESS;
        }
        // Something that pickles the other way
        if (PickleBatch.resultFor(stack, !batch.isVinegar()).isPresent()) {
            if (server) say(player, batch.isVinegar() ? "brine_only" : "vinegar_only");
            return InteractionResult.FAIL;
        }
        return null;
    }

    /** Left-click (FermentingJarBlock.take): takes the next pickle out once they're done. Returns null to let the jar handle it otherwise. */
    public static @Nullable InteractionResult useEmpty(FermentingJarBlockEntity jar, Level level, BlockPos pos, Player player) {
        PickleBatch batch = jar.pickles();
        if (player.isShiftKeyDown() || jar.stage() != FermentingJarBlockEntity.Stage.PICKLE || batch == null || batch.items().isEmpty()) return null;
        long now = jar.now();
        if (!batch.canTake(now)) {
            if (!level.isClientSide()) say(player, "not_ready");
            return InteractionResult.FAIL;
        }
        if (!level.isClientSide()) {
            boolean first = batch.left().size() == batch.items().size();
            ItemStack pickle = Skills.cap(batch.take(), player, Skill.BREWING);
            if (!player.getInventory().add(pickle)) Block.popResource(level, pos.above(), pickle);
            if (first) Skills.award(player, Skill.BREWING, 2);
            jar.picklesChanged();
            level.playSound(null, pos, SoundEvents.GENERIC_SPLASH, SoundSource.BLOCKS, 0.5F, 1.1F);
        }
        return InteractionResult.SUCCESS;
    }
}
