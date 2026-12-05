package com.mowmaster.projectcookbook.Brewing;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Registry.PCBrewing;
import io.netty.buffer.ByteBuf;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * A bucket of wort (projectcookbook:wort): the sugary liquid boiled from crushed malt or grain, ready to ferment into
 * beer. Its sugar % (crushed malt gives twice what plain crushed grain does) and what the boil gave it (BeerProfile).
 */
public record Wort(float sugar, BeerProfile profile) {
    public static final Codec<Wort> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.FLOAT.fieldOf("sugar").forGetter(Wort::sugar),
            BeerProfile.CODEC.optionalFieldOf("profile", BeerProfile.NONE).forGetter(Wort::profile)
    ).apply(instance, Wort::new));

    public static final StreamCodec<ByteBuf, Wort> STREAM_CODEC = ByteBufCodecs.fromCodec(CODEC);

    /** Sugar % a bucket of wort gets from each crushed malt in it. */
    public static final float MALT_SUGAR = 3.0F;
    /** ... and from each plain crushed grain. */
    public static final float GRAIN_SUGAR = 1.5F;

    /** The wort a pot made: its ingredients and additions shared out over the batches (a bucket each). */
    public static Wort brew(List<ItemStackTemplate> ingredients, List<BrewAddition> additions, int batch) {
        float per = 1.0F / Math.max(1, batch);
        float sugar = 0.0F;
        int malt = 0, grain = 0;
        for (ItemStackTemplate template : ingredients) {
            ItemStack stack = template.create();
            if (stack.is(PCBrewing.CRUSHED_MALT.get())) {
                sugar += MALT_SUGAR;
                malt++;
            } else if (stack.is(PCBrewing.CRUSHED_GRAIN.get())) {
                sugar += GRAIN_SUGAR;
                grain++;
            }
        }
        float bitter = 0, flavour = 0, aroma = 0;
        Set<Identifier> spices = new LinkedHashSet<>();
        for (BrewAddition addition : additions) {
            switch (addition.timing()) {
                case BITTER -> bitter += per;
                case FLAVOUR -> flavour += per;
                case AROMA -> aroma += per;
                case SPICE -> spices.add(addition.item());
            }
        }
        return new Wort(sugar * per, new BeerProfile(bitter, flavour, aroma, List.copyOf(spices), malt >= grain));
    }

    public List<Component> describe() {
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable("wort." + PCReferences.MODID + ".sugar", String.format("%.1f", sugar),
                String.format("%.1f", sugar * FermentingJarBlockEntity.ABV_PER_SUGAR)).withStyle(ChatFormatting.AQUA));
        lines.addAll(profile.describe());
        return lines;
    }
}
