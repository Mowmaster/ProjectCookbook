package com.mowmaster.projectcookbook.Cooking;

import com.mowmaster.projectcookbook.PCReferences;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * Left-clicks on workstations, instead of breaking them:
 *   a mixing bowl with something in it    takes the last ingredient back out; with an empty measuring tool or a spice
 *                                         jar, scoops the last spice or flour back into it (Pantry/StationPantry)
 *   a pot on a burner, not yet cooked     with an empty measuring tool or a spice jar, the same
 */
@EventBusSubscriber(modid = PCReferences.MODID)
public final class MixingBowlEvents {
    private MixingBowlEvents() {}

    @SubscribeEvent
    public static void onLeftClick(PlayerInteractEvent.LeftClickBlock event) {
        if (event.getAction() != PlayerInteractEvent.LeftClickBlock.Action.START) return;
        Level level = event.getLevel();
        ItemStack held = event.getEntity().getMainHandItem();
        boolean measure = com.mowmaster.projectcookbook.Pantry.StationPantry.isMeasure(held);
        var blockEntity = level.getBlockEntity(event.getPos());
        // A pot: a measuring tool or jar scoops spices and flour back out
        if (measure && blockEntity instanceof CooktopHolder holder && holder.cooktopUsable() && holder.cooktop().potOpen() && !holder.cooktop().potIngredients().isEmpty()) {
            event.setCanceled(true);
            if (level.isClientSide()) return;
            if (com.mowmaster.projectcookbook.Pantry.StationPantry.scoop(held, holder.cooktop().potIngredients()) > 0) {
                holder.cooktop().ingredientsChanged();
                holder.changed();
                level.playSound(null, event.getPos(), net.minecraft.sounds.SoundEvents.SAND_BREAK, net.minecraft.sounds.SoundSource.BLOCKS, 0.4F, 1.6F);
            }
            return;
        }
        if (!(blockEntity instanceof MixingBowlBlockEntity bowl) || bowl.ingredients().isEmpty()) return;
        event.setCanceled(true);
        if (level.isClientSide()) return;
        if (measure) {
            if (com.mowmaster.projectcookbook.Pantry.StationPantry.scoop(held, bowl.ingredients()) > 0) {
                bowl.scooped();
                level.playSound(null, event.getPos(), net.minecraft.sounds.SoundEvents.SAND_BREAK, net.minecraft.sounds.SoundSource.BLOCKS, 0.4F, 1.6F);
            }
            return;
        }
        ItemStack taken = bowl.takeLast();
        CooktopInteractions.give(event.getEntity(), taken, level, event.getPos());
    }
}
