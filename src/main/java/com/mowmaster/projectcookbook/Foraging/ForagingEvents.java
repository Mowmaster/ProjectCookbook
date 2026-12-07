package com.mowmaster.projectcookbook.Foraging;

import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Skills.Skill;
import com.mowmaster.projectcookbook.Skills.Skills;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.BlockDropsEvent;

/** Breaking a wild plant with a knife: its food as well (one more than cutting), unless it was cut lately. */
@EventBusSubscriber(modid = PCReferences.MODID)
public class ForagingEvents {
    @SubscribeEvent
    public static void onBreak(BlockDropsEvent event) {
        if (event.isCanceled()) return;
        Forage forage = Foraging.forage(event.getState());
        if (forage == null) return;
        ServerLevel level = event.getLevel();
        BlockPos pos = event.getPos();
        boolean ready = ForageRecords.ready(level, pos);
        ForageRecords.forget(level, pos);
        if (!(event.getBreaker() instanceof Player player) || !ready) return;
        ItemStack knife = event.getTool();
        if (!Foraging.isKnife(knife)) return;
        ItemStack food = Foraging.cut(forage, player, knife, true, level.getRandom());
        event.getDrops().add(new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, food));
        Skills.award(player, Skill.FORAGING, 1);
    }
}
