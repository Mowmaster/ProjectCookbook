package com.mowmaster.projectcookbook.Clicks;

import com.mowmaster.mowlib.util.LeftClickCooldown;
import com.mowmaster.projectcookbook.PCReferences;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * Left-click takes out (LeftClickTakes). Low priority, so a block's other left-click uses (cancelling the event) come
 * first. The event doesn't say where on the block was hit, so look along the player's view. Cancelled on both sides so
 * the block isn't mined (or broken in creative), and kept to right-click's pace (MowLib's LeftClickCooldown).
 */
@EventBusSubscriber(modid = PCReferences.MODID)
public final class LeftClickEvents {
    private LeftClickEvents() {}

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onLeftClick(PlayerInteractEvent.LeftClickBlock event) {
        if (event.getAction() != PlayerInteractEvent.LeftClickBlock.Action.START) return;
        Player player = event.getEntity();
        Level level = event.getLevel();
        BlockPos pos = event.getPos();
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof LeftClickTakes takes)) return;
        HitResult picked = player.pick(player.blockInteractionRange(), 1.0F, false);
        if (!(picked instanceof BlockHitResult hit) || !hit.getBlockPos().equals(pos)) return;
        if (!takes.canTake(state, level, pos, player, hit)) return;
        event.setCanceled(true);
        if (!(level instanceof ServerLevel server) || !LeftClickCooldown.ready(player, level)) return;
        takes.take(state, server, pos, player, hit);
    }
}
