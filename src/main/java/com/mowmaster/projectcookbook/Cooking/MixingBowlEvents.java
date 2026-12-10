package com.mowmaster.projectcookbook.Cooking;

import com.mowmaster.projectcookbook.PCReferences;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/** Left-click a mixing bowl with something in it: takes the last ingredient back out (instead of breaking the bowl). */
@EventBusSubscriber(modid = PCReferences.MODID)
public final class MixingBowlEvents {
    private MixingBowlEvents() {}

    @SubscribeEvent
    public static void onLeftClick(PlayerInteractEvent.LeftClickBlock event) {
        if (event.getAction() != PlayerInteractEvent.LeftClickBlock.Action.START) return;
        Level level = event.getLevel();
        if (!(level.getBlockEntity(event.getPos()) instanceof MixingBowlBlockEntity bowl) || bowl.ingredients().isEmpty()) return;
        event.setCanceled(true);
        if (level.isClientSide()) return;
        ItemStack taken = bowl.takeLast();
        CooktopInteractions.give(event.getEntity(), taken, level, event.getPos());
    }
}
