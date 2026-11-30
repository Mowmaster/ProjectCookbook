package com.mowmaster.projectcookbook.Butchery;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;

import java.util.List;

/**
 * Data map value (projectcookbook:carcasses) on entity types: an animal that leaves a carcass when killed with a
 * butcher's knife, and what the carcass gives on the meat hook.
 *
 * @param skins          dropped when it's skinned (leather, hide, feathers)
 * @param cuts           dropped when it's butchered (the meat)
 * @param replaces       drops a butcher's-knife kill leaves out, since the carcass gives them (raw and cooked meat, hide)
 * @param bleedSeconds   hanging time to bleed fully (which improves the meat)
 * @param skinStrokes    knife strokes to skin it
 * @param butcherStrokes knife strokes to butcher it
 */
public record CarcassData(List<ItemStackTemplate> skins, List<ItemStackTemplate> cuts, List<Holder<Item>> replaces,
                          int bleedSeconds, int skinStrokes, int butcherStrokes) {
    public static final Codec<CarcassData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ItemStackTemplate.CODEC.listOf().optionalFieldOf("skins", List.of()).forGetter(CarcassData::skins),
            ItemStackTemplate.CODEC.listOf().fieldOf("cuts").forGetter(CarcassData::cuts),
            BuiltInRegistries.ITEM.holderByNameCodec().listOf().optionalFieldOf("replaces", List.of()).forGetter(CarcassData::replaces),
            Codec.intRange(0, 3600).optionalFieldOf("bleed_seconds", 60).forGetter(CarcassData::bleedSeconds),
            Codec.intRange(1, 32).optionalFieldOf("skin_strokes", 3).forGetter(CarcassData::skinStrokes),
            Codec.intRange(1, 32).optionalFieldOf("butcher_strokes", 4).forGetter(CarcassData::butcherStrokes)
    ).apply(instance, CarcassData::new));

    /** Whether a normal drop is one the carcass gives instead. */
    public boolean replaces(ItemStack drop) {
        for (Holder<Item> item : replaces) {
            if (drop.is(item)) return true;
        }
        for (ItemStackTemplate template : skins) {
            if (drop.is(template.item())) return true;
        }
        for (ItemStackTemplate template : cuts) {
            if (drop.is(template.item())) return true;
        }
        return false;
    }
}
