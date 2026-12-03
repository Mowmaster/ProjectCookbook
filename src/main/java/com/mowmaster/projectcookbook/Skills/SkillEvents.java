package com.mowmaster.projectcookbook.Skills;

import com.mowmaster.projectcookbook.PCReferences;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.brewing.PlayerBrewedPotionEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;

/**
 * Experience for skills that don't have their own stations yet: harvesting grown crops (farming), felling trees
 * (arborist), taking potions out of a brewing stand (brewing). The rest is given where the work happens (butchery on
 * the meat hook, ranching in HusbandryEvents, cooking and baking in the kitchen).
 */
@EventBusSubscriber(modid = PCReferences.MODID)
public final class SkillEvents {
    private SkillEvents() {}

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onBreak(BreakBlockEvent event) {
        if (event.isCanceled() || event.getLevel().isClientSide()) return;
        Player player = event.getPlayer();
        if (player == null || player.isCreative()) return;
        BlockState state = event.getState();
        if (state.getBlock() instanceof CropBlock crop && crop.isMaxAge(state)) Skills.award(player, Skill.FARMING, 2);
        else if (state.is(BlockTags.LOGS)) Skills.award(player, Skill.ARBORIST, 1);
    }

    @SubscribeEvent
    public static void onBrewed(PlayerBrewedPotionEvent event) {
        Skills.award(event.getEntity(), Skill.BREWING, 3);
    }
}
