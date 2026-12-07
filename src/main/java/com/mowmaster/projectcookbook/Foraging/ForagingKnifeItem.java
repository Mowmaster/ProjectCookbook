package com.mowmaster.projectcookbook.Foraging;

import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.ItemAttributeModifiers;

/**
 * A knife: a quick, light blade that never wears out and can't be enchanted. It is the foraging tool (cutting herbs,
 * greens and mushrooms) and the foraging HUD item.
 */
public class ForagingKnifeItem extends Item {
    public ForagingKnifeItem(Properties properties) {
        super(properties);
    }

    /** Main-hand attack damage and speed, as the totals shown in the tooltip (a player's base is 1 damage, 4 speed). */
    public static ItemAttributeModifiers attributes(float damage, float speed) {
        return ItemAttributeModifiers.builder()
                .add(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_ID, damage - 1.0F, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                .add(Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_ID, speed - 4.0F, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                .build();
    }
}
