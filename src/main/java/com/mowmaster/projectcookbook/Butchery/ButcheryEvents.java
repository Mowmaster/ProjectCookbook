package com.mowmaster.projectcookbook.Butchery;

import com.mowmaster.projectcookbook.Husbandry.AnimalCare;
import com.mowmaster.projectcookbook.Husbandry.HusbandryEvents;
import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Quality.QualityHelper;
import com.mowmaster.projectcookbook.Registry.PCButchery;
import com.mowmaster.projectcookbook.Registry.PCDataComponents;
import com.mowmaster.projectcookbook.Registry.PCDataMaps;
import com.mowmaster.projectcookbook.Registry.PCEntities;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;

/**
 * Mobs in projectcookbook:carcasses (young ones: projectcookbook:baby_carcasses) killed by a player holding a butcher's knife leave their body behind
 * (a CarcassEntity, drawn as the mob) instead of their meat and hide; other drops, like a sheep's wool, stay.
 * A tagged animal's carcass has a quality from its care (Husbandry), a star better for a clean one-hit kill and a star
 * worse for a drawn-out one (3 hits or more); a fattened animal's carcass gives more cuts (projectcookbook:fatness).
 * Young animals can't be fattened: a calf gives veal and a lamb lamb, half the cuts, and rennet when skinned.
 */
@EventBusSubscriber(modid = PCReferences.MODID)
public class ButcheryEvents {
    @SubscribeEvent
    public static void onLivingDrops(LivingDropsEvent event) {
        LivingEntity mob = event.getEntity();
        if (mob.level().isClientSide()) return;
        if (!(event.getSource().getEntity() instanceof Player player) || !ItemButchersKnife.isKnife(player.getMainHandItem())) return;

        // A young farmed fish is too small to butcher (Aquaculture)
        if (mob instanceof net.minecraft.world.entity.animal.fish.AbstractFish && com.mowmaster.projectcookbook.Aquaculture.AquacultureEvents.life(mob).young()) return;
        boolean baby = mob.isBaby();
        CarcassData data = CarcassMob.butchering(mob.getType(), baby);
        if (data == null) return;

        event.getDrops().removeIf(drop -> data.replaces(drop.getItem()));
        ItemStack carcassItem = new ItemStack(PCButchery.CARCASS.get());
        carcassItem.set(PCDataComponents.CARCASS.get(), CarcassMob.of(mob));
        // A well-cared-for animal gives a better carcass (Husbandry)
        // Tagged animals (Husbandry): quality from their care, the kill, and fatness for more cuts
        AnimalCare care = HusbandryEvents.care(mob);
        if (care != null) {
            int hits = HusbandryEvents.hitsToKill(mob);
            int killBonus = hits <= 1 ? 1 : hits >= 3 ? -1 : 0;
            QualityHelper.withLevel(carcassItem, care.qualityLevel() + killBonus);
            if (!baby && care.fatness() > 0) carcassItem.set(PCDataComponents.FATNESS.get(), Math.min(care.fatness(), AnimalCare.MAX_FATNESS));
        }

        CarcassEntity carcass = new CarcassEntity(PCEntities.CARCASS.get(), mob.level());
        carcass.setCarcass(carcassItem);
        carcass.snapTo(mob.position(), mob.getYRot(), 0.0F);
        mob.level().addFreshEntity(carcass);
    }
}
