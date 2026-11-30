package com.mowmaster.projectcookbook.Butchery;

import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Registry.PCButchery;
import com.mowmaster.projectcookbook.Registry.PCDataComponents;
import com.mowmaster.projectcookbook.Registry.PCDataMaps;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;

/**
 * Adult animals in projectcookbook:carcasses killed by a player holding a butcher's knife drop a carcass instead of
 * their meat and hide (other drops, like a sheep's wool, stay). The carcass is processed on a meat hook.
 */
@EventBusSubscriber(modid = PCReferences.MODID)
public class ButcheryEvents {
    @SubscribeEvent
    public static void onLivingDrops(LivingDropsEvent event) {
        LivingEntity animal = event.getEntity();
        if (animal.level().isClientSide() || animal.isBaby()) return;
        if (!(event.getSource().getEntity() instanceof Player player) || !player.getMainHandItem().is(PCButchery.BUTCHER_KNIFE.get())) return;

        CarcassData data = animal.getType().builtInRegistryHolder().getData(PCDataMaps.CARCASSES);
        if (data == null) return;

        event.getDrops().removeIf(drop -> data.replaces(drop.getItem()));
        ItemStack carcass = new ItemStack(PCButchery.CARCASS.get());
        carcass.set(PCDataComponents.CARCASS.get(), BuiltInRegistries.ENTITY_TYPE.getKey(animal.getType()));
        event.getDrops().add(new ItemEntity(animal.level(), animal.getX(), animal.getY(), animal.getZ(), carcass));
    }
}
