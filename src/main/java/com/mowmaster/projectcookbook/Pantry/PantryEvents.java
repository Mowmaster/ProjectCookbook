package com.mowmaster.projectcookbook.Pantry;

import com.mowmaster.projectcookbook.PCReferences;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * Left-clicks on kitchen container blocks (canisters, bags, jars on racks): they take out, scoop or fill a held jar
 * (PantryClicks.hit) instead of breaking the block. On an open cabinet or counter, a left-click takes the last thing
 * put in back out. A left-click that does nothing there (holding a tool, or nothing
 * to take) breaks it as usual.
 */
@EventBusSubscriber(modid = PCReferences.MODID)
public class PantryEvents {
    @SubscribeEvent
    public static void onLeftClick(PlayerInteractEvent.LeftClickBlock event) {
        if (event.getAction() != PlayerInteractEvent.LeftClickBlock.Action.START) return;
        Player player = event.getEntity();
        Level level = event.getLevel();
        BlockPos pos = event.getPos();
        BlockEntity blockEntity = level.getBlockEntity(pos);
        // An open cabinet or counter: take from the slot clicked (one, or a stack sneaking) instead of breaking it
        if (blockEntity instanceof KitchenFurnitureBlockEntity furniture
                && level.getBlockState(pos).getOptionalValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.OPEN).orElse(false)) {
            HitResult hit = player.pick(player.blockInteractionRange(), 1.0F, false);
            if (!(hit instanceof BlockHitResult blockHit) || !blockHit.getBlockPos().equals(pos)) return;
            int slot = KitchenFurnitureBlock.slotAt(level.getBlockState(pos), pos, hit.getLocation());
            if (furniture.isEmpty(slot)) return;
            event.setCanceled(true);
            if (!level.isClientSide()) {
                ItemStack taken = furniture.take(slot, player.isShiftKeyDown());
                if (!player.getInventory().add(taken)) net.minecraft.world.level.block.Block.popResource(level, pos, taken);
                level.playSound(null, pos, net.minecraft.sounds.SoundEvents.ITEM_PICKUP, net.minecraft.sounds.SoundSource.BLOCKS, 0.4F, 1.2F);
            }
            return;
        }
        PantryContainer container = null;
        ItemStack held = player.getMainHandItem();
        if (blockEntity instanceof PantryStorageBlockEntity storage) container = storage;
        else if (blockEntity instanceof SpiceRackBlockEntity rack) {
            HitResult hit = player.pick(player.blockInteractionRange(), 1.0F, false);
            Vec3 at = hit instanceof BlockHitResult blockHit && blockHit.getBlockPos().equals(pos) ? hit.getLocation() : Vec3.atCenterOf(pos);
            int slot = SpiceRackBlock.slotAt(level.getBlockState(pos), pos, at);
            container = rack.container(slot);
            // An empty jar empty-handed: take the jar itself down (a jar with spice in it gives the spice first)
            ItemStack jar = rack.jar(slot);
            if (held.isEmpty() && !jar.isEmpty() && (container == null || container.contents().isEmpty())) {
                event.setCanceled(true);
                if (!level.isClientSide() && com.mowmaster.mowlib.util.LeftClickCooldown.ready(player, level)) {
                    rack.setJar(slot, ItemStack.EMPTY);
                    if (!player.getInventory().add(jar.copy())) net.minecraft.world.level.block.Block.popResource(level, pos, jar.copy());
                    level.playSound(null, pos, net.minecraft.sounds.SoundEvents.ITEM_PICKUP, net.minecraft.sounds.SoundSource.PLAYERS, 0.4F, 1.2F);
                }
                return;
            }
        }
        if (container == null) return;
        if (PantryClicks.hit(container, player, held, level, Vec3.atCenterOf(pos))) event.setCanceled(true);
    }
}
