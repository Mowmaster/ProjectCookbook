package com.mowmaster.projectcookbook.Brewing;

import com.mojang.serialization.Codec;
import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Registry.PCBrewing;
import com.mowmaster.projectcookbook.Skills.Skill;
import com.mowmaster.projectcookbook.Skills.Skills;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/**
 * Yeast to start a ferment. Natural yeast (a yeast log) takes 75% of the time at best but can make the brew better
 * (+1 quality, rarely +2); regular yeast (a fermented spider eye) takes 90% of the time at best, with no bonus. The
 * best chances need a high Brewing skill (half of them at none). Each also has a tolerance: the most alcohol it can
 * make before it dies off (any sugar left over keeps the drink sweet).
 */
public enum Yeast implements StringRepresentable {
    NATURAL("natural", 0.75F, 14.0F),
    REGULAR("regular", 0.90F, 16.0F);

    public static final Codec<Yeast> CODEC = StringRepresentable.fromEnum(Yeast::values);

    private final String name;
    private final float bestChance;
    private final float tolerance;

    Yeast(String name, float bestChance, float tolerance) {
        this.name = name;
        this.bestChance = bestChance;
        this.tolerance = tolerance;
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    /** The most alcohol (ABV %) it can make. */
    public float tolerance() {
        return tolerance;
    }

    /** The yeast an item is, or null. */
    public static @Nullable Yeast of(ItemStack stack) {
        if (stack.is(PCBrewing.YEAST_LOG.get())) return NATURAL;
        if (stack.is(Items.FERMENTED_SPIDER_EYE)) return REGULAR;
        return null;
    }

    /** This player's chance of it taking: half its best with no Brewing skill, its best at the top. */
    public float chance(@Nullable Player player) {
        float skill = player == null ? 0.0F : (float) Skills.level(player, Skill.BREWING) / Skills.MAX_LEVEL;
        return bestChance * (0.5F + 0.5F * skill);
    }

    /** A ferment that took: the quality it adds (natural: usually +1, rarely +2; regular: none). */
    public int bonus(RandomSource random) {
        if (this != NATURAL) return 0;
        return random.nextInt(20) == 0 ? 2 : random.nextBoolean() ? 1 : 0;
    }

    public Component displayName() {
        return Component.translatable("yeast." + PCReferences.MODID + "." + name);
    }
}
