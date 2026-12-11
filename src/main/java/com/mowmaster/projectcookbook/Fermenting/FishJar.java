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
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import org.jspecify.annotations.Nullable;

/**
 * What a fermenting jar or clay jar does with fish (FishBatch): raw fish into an empty jar (fish sauce) or a jar of
 * plain water (brined fish), salt to start it, glass bottles to draw the sauce, and a left-click to take brined fish
 * out. Fermenting fish trains Brewing, which caps what comes out. The hydrometer reads it.
 */
public final class FishJar {
    private FishJar() {}

    private static void say(Player player, String key) {
        player.sendOverlayMessage(Component.translatable("fish." + PCReferences.MODID + "." + key));
    }

    /** Handles a fish use of the jar with an item, or returns null to let the jar handle it otherwise. */
    public static @Nullable InteractionResult use(FermentingJarBlockEntity jar, ItemStack stack, Level level, BlockPos pos, Player player, InteractionHand hand) {
        boolean server = !level.isClientSide();
        long now = jar.now();

        // Raw fish: into an empty jar (sauce), a jar of plain water (brining), or a batch not yet salted
        if (FishBatch.isSauceFish(stack)) {
            FermentingJarBlockEntity.Stage stage = jar.stage();
            boolean fresh = stage == FermentingJarBlockEntity.Stage.EMPTY || (jar.isPlainWater() && FishBatch.isBrineFish(stack));
            if (!fresh && stage != FermentingJarBlockEntity.Stage.FISH) return null;
            if (!jar.canAddFish(stack)) {
                if (server) say(player, "cant_add");
                return InteractionResult.FAIL;
            }
            if (server) {
                jar.addFish(stack, QualityHelper.getLevel(stack));
                stack.consume(1, player);
                level.playSound(null, pos, SoundEvents.FISH_SWIM, SoundSource.BLOCKS, 0.4F, 1.2F);
            }
            return InteractionResult.SUCCESS;
        }

        FishBatch batch = jar.fish();
        if (jar.stage() != FermentingJarBlockEntity.Stage.FISH || batch == null) return null;

        // Salt: starts it once there's enough
        if (stack.is(FirstDraftItemRegistry.FIRSTDRAFT_SALT.get())) {
            if (!batch.canSalt(now)) {
                if (server) say(player, batch.rotten(now) ? "rotten" : "cant_salt");
                return InteractionResult.FAIL;
            }
            if (server) {
                batch.salt(now);
                stack.consume(1, player);
                if (batch.started()) {
                    say(player, "started");
                    Skills.award(player, Skill.BREWING, 2);
                }
                jar.fishChanged();
                level.playSound(null, pos, SoundEvents.SAND_PLACE, SoundSource.BLOCKS, 0.5F, 1.4F);
            }
            return InteractionResult.SUCCESS;
        }

        // Draw the sauce off
        if (stack.is(Items.GLASS_BOTTLE) && !batch.brine()) {
            if (!batch.canDrawSauce(now)) {
                if (server) say(player, batch.rotten(now) ? "rotten" : "not_ready");
                return InteractionResult.FAIL;
            }
            if (server) {
                ItemStack sauce = Skills.cap(batch.drawSauce(), player, Skill.BREWING);
                if (!player.getAbilities().instabuild) stack.shrink(1);
                if (!player.getInventory().add(sauce)) Block.popResource(level, pos.above(), sauce);
                jar.fishChanged();
                level.playSound(null, pos, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 1.0F, 0.9F);
            }
            return InteractionResult.SUCCESS;
        }
        return null;
    }

    /** Left-click (FermentingJarBlock.take): takes a brined fish out once it's done. Returns null to let the jar handle it otherwise. */
    public static @Nullable InteractionResult useEmpty(FermentingJarBlockEntity jar, Level level, BlockPos pos, Player player) {
        FishBatch batch = jar.fish();
        if (player.isShiftKeyDown() || jar.stage() != FermentingJarBlockEntity.Stage.FISH || batch == null || !batch.brine()) return null;
        long now = jar.now();
        if (!batch.canTakeFish(now)) {
            if (!level.isClientSide()) say(player, batch.rotten(now) ? "rotten" : "not_ready");
            return InteractionResult.FAIL;
        }
        if (!level.isClientSide()) {
            ItemStack fish = Skills.cap(batch.takeFish(), player, Skill.BREWING);
            if (!player.getInventory().add(fish)) Block.popResource(level, pos.above(), fish);
            jar.fishChanged();
            level.playSound(null, pos, SoundEvents.FISH_SWIM, SoundSource.BLOCKS, 0.6F, 0.8F);
        }
        return InteractionResult.SUCCESS;
    }
}
