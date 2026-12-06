package com.mowmaster.projectcookbook.Fermenting;

import com.mowmaster.projectcookbook.Brewing.Ageing;
import com.mowmaster.projectcookbook.Brewing.Drink;
import com.mowmaster.projectcookbook.Brewing.DrinkContainers;
import com.mowmaster.projectcookbook.Brewing.FermentingJarBlockEntity;
import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Registry.PCBrewing;
import com.mowmaster.projectcookbook.Registry.PCDataComponents;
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
 * What a fermenting jar or clay jar does with vinegar (VinegarBatch):
 * <ul>
 * <li>a mother of vinegar on a jar of finished (filtered) brew starts it souring; paper covers it to sour on its own,
 *     slower and a star worse;</li>
 * <li>a drink that has turned, poured into an empty jar (or one already souring the same, not yet done), sours on its own;</li>
 * <li>once it's done, glass bottles draw it off (the first brings up a mother of vinegar).</li>
 * </ul>
 * Souring trains Brewing, which caps the vinegar. The hydrometer reads it.
 */
public final class VinegarJar {
    private VinegarJar() {}

    private static void say(Player player, String key) {
        player.sendOverlayMessage(Component.translatable("vinegar." + PCReferences.MODID + "." + key));
    }

    private static void give(Player player, InteractionHand hand, ItemStack stack, ItemStack result) {
        if (player.getAbilities().instabuild) {
            if (!player.getInventory().add(result)) Block.popResource(player.level(), player.blockPosition(), result);
            return;
        }
        stack.shrink(1);
        if (stack.isEmpty()) player.setItemInHand(hand, result);
        else if (!player.getInventory().add(result)) Block.popResource(player.level(), player.blockPosition(), result);
    }

    /** Handles a vinegar use of the jar, or returns null to let the jar handle it otherwise. */
    public static @Nullable InteractionResult use(FermentingJarBlockEntity jar, ItemStack stack, Level level, BlockPos pos, Player player, InteractionHand hand) {
        boolean server = !level.isClientSide();
        long now = jar.now();
        long today = Ageing.today(level);

        // Start a finished brew souring: a mother of vinegar, or paper over it
        boolean starter = stack.is(PCFermenting.MOTHER_OF_VINEGAR.get()) || stack.is(Items.PAPER);
        if (starter && jar.stage() == FermentingJarBlockEntity.Stage.FILTERED) {
            Drink drink = jar.drink();
            if (drink == null || VinegarKind.from(drink.kind()) == null) {
                if (server) say(player, "cant_sour");
                return InteractionResult.FAIL;
            }
            if (server) {
                boolean paper = stack.is(Items.PAPER);
                jar.startVinegar(!paper);
                stack.consume(1, player);
                say(player, paper ? "covered" : "mother_added");
                Skills.award(player, Skill.BREWING, 1);
                level.playSound(null, pos, paper ? SoundEvents.BOOK_PAGE_TURN : SoundEvents.SLIME_BLOCK_PLACE, SoundSource.BLOCKS, 0.6F, 1.2F);
            }
            return InteractionResult.SUCCESS;
        }

        // A drink that has turned: it sours on its own
        Drink poured = stack.get(PCDataComponents.DRINK.get());
        if (poured != null && (stack.is(PCBrewing.DRINK_BUCKET.get()) || DrinkContainers.isPourable(stack)) && Ageing.of(poured, today).turned()) {
            VinegarKind kind = VinegarKind.from(poured.kind());
            if (kind == null) return null;
            boolean bucket = stack.is(PCBrewing.DRINK_BUCKET.get());
            int amount = bucket ? FermentingJarBlockEntity.BUCKET : DrinkContainers.amount(stack);
            if (!jar.canAddVinegar(kind, amount)) {
                if (server) say(player, "cant_add");
                return InteractionResult.FAIL;
            }
            if (server) {
                jar.addVinegar(kind, amount, Ageing.of(poured, today).quality());
                give(player, hand, stack, bucket ? new ItemStack(Items.BUCKET) : DrinkContainers.emptied(stack));
                say(player, "turned_poured");
                level.playSound(null, pos, bucket ? SoundEvents.BUCKET_EMPTY : SoundEvents.BOTTLE_EMPTY, SoundSource.BLOCKS, 1.0F, 1.0F);
            }
            return InteractionResult.SUCCESS;
        }

        VinegarBatch batch = jar.vinegar();
        if (jar.stage() != FermentingJarBlockEntity.Stage.VINEGAR || batch == null) return null;
        boolean clay = jar.isClay();

        // Draw it off
        if (stack.is(Items.GLASS_BOTTLE)) {
            if (!batch.canDraw(now)) {
                if (server) say(player, "not_ready");
                return InteractionResult.FAIL;
            }
            if (server) {
                boolean mother = batch.takeMother();
                ItemStack motherStack = mother ? batch.mother(now, clay) : ItemStack.EMPTY;
                ItemStack vinegar = Skills.cap(batch.draw(now, clay), player, Skill.BREWING);
                give(player, hand, stack, vinegar);
                if (mother) {
                    Block.popResource(level, pos.above(), motherStack);
                    say(player, "mother_grew");
                    Skills.award(player, Skill.BREWING, 2);
                }
                jar.vinegarChanged();
                level.playSound(null, pos, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 1.0F, 1.0F);
            }
            return InteractionResult.SUCCESS;
        }
        return null;
    }
}
