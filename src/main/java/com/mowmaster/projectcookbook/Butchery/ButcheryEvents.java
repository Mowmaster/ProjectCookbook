package com.mowmaster.projectcookbook.Butchery;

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
 * Adult mobs in projectcookbook:carcasses killed by a player holding a butcher's knife leave their body behind
 * (a CarcassEntity, drawn as the mob) instead of their meat and hide; other drops, like a sheep's wool, stay.
 */
@EventBusSubscriber(modid = PCReferences.MODID)
public class ButcheryEvents {
    @SubscribeEvent
    public static void onLivingDrops(LivingDropsEvent event) {
        LivingEntity mob = event.getEntity();
        if (mob.level().isClientSide() || mob.isBaby()) return;
        if (!(event.getSource().getEntity() instanceof Player player) || !player.getMainHandItem().is(PCButchery.BUTCHER_KNIFE.get())) return;

        CarcassData data = mob.getType().builtInRegistryHolder().getData(PCDataMaps.CARCASSES);
        if (data == null) return;

        event.getDrops().removeIf(drop -> data.replaces(drop.getItem()));
        ItemStack carcassItem = new ItemStack(PCButchery.CARCASS.get());
        carcassItem.set(PCDataComponents.CARCASS.get(), CarcassMob.of(mob));
        // A well-cared-for animal gives a better carcass (Husbandry)
        QualityHelper.withLevel(carcassItem, HusbandryEvents.productQuality(mob));

        CarcassEntity carcass = new CarcassEntity(PCEntities.CARCASS.get(), mob.level());
        carcass.setCarcass(carcassItem);
        carcass.snapTo(mob.position(), mob.getYRot(), 0.0F);
        mob.level().addFreshEntity(carcass);
    }
}
