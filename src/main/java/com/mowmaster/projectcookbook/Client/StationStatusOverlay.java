package com.mowmaster.projectcookbook.Client;

import com.mowmaster.projectcookbook.Butchery.CuringRackBlockEntity;
import com.mowmaster.projectcookbook.Butchery.CarcassData;
import com.mowmaster.projectcookbook.Husbandry.AnimalCare;
import com.mowmaster.projectcookbook.Husbandry.AnimalTrait;
import com.mowmaster.projectcookbook.Husbandry.GuideToAnimalHusbandryItem;
import com.mowmaster.projectcookbook.Husbandry.HusbandryEvents;
import com.mowmaster.projectcookbook.Quality.QualityTier;
import com.mowmaster.projectcookbook.Registry.PCAttachments;
import net.minecraft.world.entity.animal.Animal;
import com.mowmaster.projectcookbook.Butchery.CutRegion;
import com.mowmaster.projectcookbook.Butchery.HangingCarcassEntity;
import com.mowmaster.projectcookbook.Cooking.CuttingBoardBlockEntity;
import com.mowmaster.projectcookbook.Cooking.OvenWarmerBlockEntity;
import com.mowmaster.projectcookbook.Cooking.StoveBlockEntity;
import com.mowmaster.projectcookbook.PCReferences;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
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
        // A tagged farm animal: a short summary (the Guide to Animal Husbandry shows the rest on the reading HUD)
        if (minecraft.hitResult instanceof EntityHitResult entityHit && entityHit.getEntity() instanceof Animal animal && HusbandryEvents.care(animal) != null) {
            if (!GuideToAnimalHusbandryItem.isHeld(minecraft.player)) minecraft.gui.hud.setOverlayMessage(careStatus(animal), false);
            return;
        }
        if (!(minecraft.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) return;

        BlockEntity blockEntity = minecraft.level.getBlockEntity(hit.getBlockPos());
        Component status = null;
        if (blockEntity instanceof StoveBlockEntity stove) {
            status = stove.status();
        } else if (blockEntity instanceof OvenWarmerBlockEntity unit) {
            status = unit.status();
        } else if (blockEntity instanceof CuttingBoardBlockEntity board && board.item() != null && board.cut() != null) {
            var cut = board.cut();
            status = Component.empty().append(board.item().create().getHoverName()).append("  ")
                    .append(Component.translatable("cutting_board." + PCReferences.MODID + ".chops", board.chops(), cut.chops()).withStyle(ChatFormatting.GRAY));
            if (cut.followed()) status = status.copy().append("  ").append(Component.literal("\u25B6 ").append(cut.result().getHoverName()).withStyle(ChatFormatting.GOLD));
        } else if (blockEntity instanceof com.mowmaster.projectcookbook.Cooking.MixingBowlBlockEntity bowl && !bowl.isEmpty()) {
            status = bowl.status();
        } else if (blockEntity instanceof com.mowmaster.projectcookbook.Farming.CompostBinBlockEntity bin) {
            status = bin.status();
        } else if (blockEntity instanceof CuringRackBlockEntity rack) {
            status = rack.status();
        } else if (blockEntity instanceof com.mowmaster.projectcookbook.Smoking.SmokerFireboxBlockEntity firebox) {
            status = firebox.status();
        } else if (blockEntity instanceof com.mowmaster.projectcookbook.Smoking.SmokerBoxBlockEntity box) {
            status = box.status();
        } else if (blockEntity instanceof com.mowmaster.projectcookbook.Smoking.SmokingHookBlockEntity hook) {
            status = hook.status();
        }
        if (status != null) minecraft.gui.hud.setOverlayMessage(status, false);
    }

    /** Care, the quality it gives, today's feeding and brushing, and whether something's wrong. */
    private static Component careStatus(Animal animal) {
        AnimalCare care = HusbandryEvents.care(animal);
        String key = "husbandry." + PCReferences.MODID + ".";
        MutableComponent line = Component.empty()
                .append(animal.getName()).append("  ")
                .append(Component.translatable(key + "care", care.care()).withStyle(ChatFormatting.WHITE)).append(" ")
                .append(QualityTier.describe(care.qualityLevel())).append("  ")
                .append(Component.translatable(key + (care.fedToday() ? "fed" : "hungry")).withStyle(care.fedToday() ? ChatFormatting.GREEN : ChatFormatting.RED)).append("  ")
                .append(Component.translatable(key + (care.brushedToday() ? "brushed" : "not_brushed")).withStyle(care.brushedToday() ? ChatFormatting.GREEN : ChatFormatting.GRAY));
        boolean trouble = care.crowded() || care.threatened() || care.stress() >= AnimalCare.STRESS_UNEASY
                || (care.exposed() && HusbandryEvents.trait(animal) != AnimalTrait.HARDY);
        if (trouble) line.append("  ").append(Component.translatable(key + "trouble").withStyle(ChatFormatting.GOLD));
        return line;
    }
}
