package com.mowmaster.projectcookbook.Arborist;

import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Registry.PCArborist;
import com.mowmaster.projectcookbook.Skills.Skill;
import com.mowmaster.projectcookbook.Skills.Skills;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

import java.util.List;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * Splitting logs on a chopping block: left-click it with a Cookbook axe, a log at a time (a few hits each: fewer with a
 * better axe), 8 staves each.
 */
@EventBusSubscriber(modid = PCReferences.MODID)
public final class WoodworkingEvents {
    private WoodworkingEvents() {}

    public static final int STAVES_PER_LOG = 8;

    /** Hits to split a log: netherite 1, gold 2, iron 3, copper 4, stone 5, wood 6. */
    public static int hitsToSplit(ItemStack axe) {
        List<? extends net.neoforged.neoforge.registries.DeferredItem<CookbookAxeItem>> axes = PCArborist.axes();
        for (int i = 0; i < axes.size(); i++) {
            if (axe.is(axes.get(i).get())) return axes.size() - i;
        }
        return axes.size();
    }

    @SubscribeEvent
    public static void onLeftClick(PlayerInteractEvent.LeftClickBlock event) {
        if (event.getAction() != PlayerInteractEvent.LeftClickBlock.Action.START) return;
        Player player = event.getEntity();
        BlockPos pos = event.getPos();
        if (!(player.getMainHandItem().getItem() instanceof CookbookAxeItem)
                || !(event.getLevel().getBlockEntity(pos) instanceof ChoppingBlockBlockEntity block) || block.logs().isEmpty()) return;
        // Splitting, not breaking the chopping block
        event.setCanceled(true);
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        if (!(block.logs().getItem() instanceof BlockItem blockItem)) return;
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, blockItem.getBlock().defaultBlockState()),
                pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 4, 0.15, 0.1, 0.15, 0.05);
        if (!block.hit(hitsToSplit(player.getMainHandItem()))) {
            level.playSound(null, pos, SoundEvents.WOOD_HIT, SoundSource.BLOCKS, 0.8F, 0.9F + level.getRandom().nextFloat() * 0.2F);
            return;
        }
        block.takeOne();
        ItemStack staves = WoodItems.withWood(new ItemStack(PCArborist.STAVE.get(), STAVES_PER_LOG), WoodTypes.woodOf(blockItem.getBlock()));
        Block.popResource(level, pos.above(), staves);
        level.playSound(null, pos, SoundEvents.WOOD_BREAK, SoundSource.BLOCKS, 1.0F, 0.8F + level.getRandom().nextFloat() * 0.3F);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, blockItem.getBlock().defaultBlockState()),
                pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 12, 0.2, 0.2, 0.2, 0.05);
        Skills.award(player, Skill.ARBORIST, 1);
    }
}
