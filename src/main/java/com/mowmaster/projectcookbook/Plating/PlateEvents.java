package com.mowmaster.projectcookbook.Plating;

import com.mowmaster.projectcookbook.PCReferences;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/** Washing messy plates: right-click a water cauldron with them. The whole stack is washed for one level of water. */
@EventBusSubscriber(modid = PCReferences.MODID)
public class PlateEvents {
    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        ItemStack stack = event.getItemStack();
        if (!PlateBlock.isPlateItem(stack) || !PlateBlock.isDirty(stack)) return;
        BlockState state = event.getLevel().getBlockState(event.getPos());
        if (!state.is(Blocks.WATER_CAULDRON)) return;

        if (event.getLevel() instanceof ServerLevel level) {
            PlateBlock.setDirty(stack, false);
            LayeredCauldronBlock.lowerFillLevel(state, level, event.getPos());
            level.playSound(null, event.getPos(), SoundEvents.GENERIC_SPLASH, SoundSource.BLOCKS, 0.6F, 1.2F);
            level.sendParticles(ParticleTypes.SPLASH, event.getPos().getX() + 0.5, event.getPos().getY() + 0.9, event.getPos().getZ() + 0.5, 10, 0.2, 0.05, 0.2, 0.05);
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
    }
}
