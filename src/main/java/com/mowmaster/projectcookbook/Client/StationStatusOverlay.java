package com.mowmaster.projectcookbook.Client;

import com.mowmaster.projectcookbook.Butchery.CuringRackBlockEntity;
import com.mowmaster.projectcookbook.Butchery.CarcassData;
import com.mowmaster.projectcookbook.Butchery.CutRegion;
import com.mowmaster.projectcookbook.Butchery.HangingCarcassEntity;
import com.mowmaster.projectcookbook.Cooking.CuttingBoardBlockEntity;
import com.mowmaster.projectcookbook.Cooking.StoveBlockEntity;
import com.mowmaster.projectcookbook.PCReferences;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** While looking at a kitchen or butchery station, shows how it's going above the hotbar. */
@EventBusSubscriber(modid = PCReferences.MODID, value = Dist.CLIENT)
public class StationStatusOverlay {
    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player == null || minecraft.gui.screen() != null || minecraft.level.getGameTime() % 4 != 0) return;
        // A carcass on a meat hook: its state, and the cut under the crosshair
        if (minecraft.hitResult instanceof EntityHitResult entityHit && entityHit.getEntity() instanceof HangingCarcassEntity carcass) {
            CarcassData data = carcass.data();
            CutRegion aimed = data != null && carcass.isSkinned() ? data.regionAt(carcass.alongBody(entityHit.getLocation().y)) : null;
            minecraft.gui.hud.setOverlayMessage(carcass.status(aimed), false);
            return;
        }
        if (!(minecraft.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) return;

        BlockEntity blockEntity = minecraft.level.getBlockEntity(hit.getBlockPos());
        Component status = null;
        if (blockEntity instanceof StoveBlockEntity stove) {
            status = stove.status();
        } else if (blockEntity instanceof CuttingBoardBlockEntity board && board.item() != null && board.recipe() != null) {
            status = Component.empty().append(board.item().create().getHoverName()).append("  ")
                    .append(Component.translatable("cutting_board." + PCReferences.MODID + ".chops", board.chops(), board.recipe().chops()).withStyle(ChatFormatting.GRAY));
        } else if (blockEntity instanceof CuringRackBlockEntity rack) {
            status = rack.status();
        }
        if (status != null) minecraft.gui.hud.setOverlayMessage(status, false);
    }
}
