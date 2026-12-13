package com.mowmaster.projectcookbook.Dairy;

import com.mowmaster.projectcookbook.Brewing.FermentingJarBlockEntity;
import com.mowmaster.projectcookbook.Items.FirstDraftItemRegistry;
import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Quality.QualityHelper;
import com.mowmaster.projectcookbook.Registry.PCBrewing;
import com.mowmaster.projectcookbook.Registry.PCDairy;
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
 * What a fermenting jar or clay jar does with dairy (DairyBatch): milk buckets and cream bottles go in; cultures,
 * salt and a filter cloth (straining) go in once it's milk or cream; a glass bottle skims cream off fresh milk; bowls
 * and bottles take servings once it's set. Culturing trains Brewing, and caps what's served.
 */
public final class DairyJar {
    private DairyJar() {}

    private static void say(Player player, String key) {
        player.sendOverlayMessage(Component.translatable("dairy." + PCReferences.MODID + "." + key));
    }

    private static void give(Player player, InteractionHand hand, ItemStack stack, ItemStack result) {
        if (player.getAbilities().instabuild) {
            player.getInventory().add(result);
            return;
        }
        stack.shrink(1);
        if (stack.isEmpty()) player.setItemInHand(hand, result);
        else if (!player.getInventory().add(result)) Block.popResource(player.level(), player.blockPosition(), result);
    }

    /** Handles a dairy use of the jar, or returns null to let the jar handle it as a brew. */
    public static @Nullable InteractionResult use(FermentingJarBlockEntity jar, ItemStack stack, Level level, BlockPos pos, Player player, InteractionHand hand) {
        boolean server = !level.isClientSide();
        // Milk or cream in
        if (DairyBatch.isBase(stack) && (jar.stage() == FermentingJarBlockEntity.Stage.EMPTY || jar.stage() == FermentingJarBlockEntity.Stage.DAIRY)) {
            if (!jar.canAddDairy(stack)) {
                if (server) say(player, "cant_add");
                return InteractionResult.FAIL;
            }
            if (server) {
                boolean bucket = stack.is(Items.MILK_BUCKET);
                jar.addDairy(stack, QualityHelper.getLevel(stack));
                give(player, hand, stack, new ItemStack(bucket ? Items.BUCKET : Items.GLASS_BOTTLE));
                level.playSound(null, pos, bucket ? SoundEvents.BUCKET_EMPTY : SoundEvents.BOTTLE_EMPTY, SoundSource.BLOCKS, 1.0F, 1.0F);
            }
            return InteractionResult.SUCCESS;
        }
        DairyBatch batch = jar.dairy();
        if (jar.stage() != FermentingJarBlockEntity.Stage.DAIRY || batch == null) return null;
        long now = jar.now();
        boolean clay = jar.isClay();

        // A culture
        DairyCulture culture = DairyCulture.of(stack);
        if (culture != null) {
            if (!batch.canCulture(culture, now)) {
                if (server) say(player, "cant_culture");
                return InteractionResult.FAIL;
            }
            if (server) {
                batch.culture(culture, now);
                ItemStack left = stack.getItem().getCraftingRemainder() != null ? stack.getItem().getCraftingRemainder().create() : ItemStack.EMPTY;
                stack.consume(1, player);
                if (!left.isEmpty() && !player.getInventory().add(left)) Block.popResource(level, pos.above(), left);
                jar.dairyChanged();
                Skills.award(player, Skill.BREWING, 1);
                level.playSound(null, pos, SoundEvents.GENERIC_SPLASH, SoundSource.BLOCKS, 0.4F, 1.4F);
            }
            return InteractionResult.SUCCESS;
        }
        // Salt
        if (stack.is(FirstDraftItemRegistry.FIRSTDRAFT_SALT.get())) {
            if (!batch.canSalt()) return InteractionResult.FAIL;
            if (server) {
                batch.salt();
                stack.consume(1, player);
                jar.dairyChanged();
                level.playSound(null, pos, SoundEvents.SAND_PLACE, SoundSource.BLOCKS, 0.4F, 1.6F);
            }
            return InteractionResult.SUCCESS;
        }
        // Strain it
        if (stack.is(PCBrewing.FILTER_CLOTH.get())) {
            if (!batch.canStrain(now, clay)) {
                if (server) say(player, "cant_strain");
                return InteractionResult.FAIL;
            }
            if (server) {
                int curds = batch.strain(now, clay);
                if (curds > 0) Block.popResource(level, pos.above(), Skills.cap(batch.curds(curds, now), player, Skill.BREWING));
                stack.consume(1, player);
                jar.dairyChanged();
                Skills.award(player, Skill.BREWING, 2);
                level.playSound(null, pos, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 0.6F, 0.8F);
            }
            return InteractionResult.SUCCESS;
        }
        // Skim cream off fresh milk (glass bottle), or take a serving (bowl or bottle)
        if (stack.is(Items.GLASS_BOTTLE) || stack.is(Items.BOWL)) {
            if (stack.is(Items.GLASS_BOTTLE) && batch.canSkim(now)) {
                if (server) {
                    ItemStack cream = com.mowmaster.projectcookbook.Food.Prepared.mark(QualityHelper.withLevel(batch.skim(), batch.quality(now)));
                    give(player, hand, stack, cream);
                    jar.dairyChanged();
                    level.playSound(null, pos, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 0.8F, 1.2F);
                }
                return InteractionResult.SUCCESS;
            }
            if (!batch.canServe(stack, now, clay)) {
                if (server) say(player, batch.isSet(now) ? "wrong_container" : "not_set");
                return InteractionResult.FAIL;
            }
            if (server) {
                int grains = batch.grainsOnFirstServing(now, level.getRandom());
                ItemStack served = Skills.cap(com.mowmaster.projectcookbook.Food.Prepared.mark(QualityHelper.withLevel(batch.serve(now, clay), batch.quality(now))), player, Skill.BREWING);
                give(player, hand, stack, served);
                if (grains > 0) {
                    Block.popResource(level, pos.above(), new ItemStack(PCDairy.KEFIR_GRAINS.get(), grains));
                    say(player, "grains");
                }
                jar.dairyChanged();
                level.playSound(null, pos, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 0.8F, 1.0F);
            }
            return InteractionResult.SUCCESS;
        }
        return null;
    }
}
