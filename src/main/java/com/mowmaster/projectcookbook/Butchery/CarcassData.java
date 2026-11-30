package com.mowmaster.projectcookbook.Butchery;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * Data map value (projectcookbook:carcasses) on entity types: a mob that leaves a carcass when killed with a
 * butcher's knife, and how it's butchered on the meat hook. Any mob can be added (fish, slimes...) as data.
 *
 * @param skins         dropped when it's skinned (leather, hide, feathers)
 * @param regions       the parts that can be cut off, by where on the hanging body the player aims
 * @param totalCuts     cuts one carcass gives in all; fewer than all regions together, so players choose
 * @param leftovers     dropped when the last cut is taken (bones)
 * @param replaces      drops a butcher's-knife kill leaves out, since the carcass gives them (raw and cooked meat, hide)
 * @param bleedSeconds  hanging time to bleed fully (which improves the meat)
 * @param skinStrokes   knife strokes to skin it
 * @param bloodLevels   blood levels it gives a basin below while bleeding
 * @param length        how long it hangs, in blocks (its hitbox height on the hook)
 */
public record CarcassData(List<ItemStackTemplate> skins, List<CutRegion> regions, int totalCuts, List<ItemStackTemplate> leftovers,
                          List<Holder<Item>> replaces, int bleedSeconds, int skinStrokes, int bloodLevels, float length) {
    public static final Codec<CarcassData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ItemStackTemplate.CODEC.listOf().optionalFieldOf("skins", List.of()).forGetter(CarcassData::skins),
            CutRegion.CODEC.listOf().fieldOf("regions").forGetter(CarcassData::regions),
            Codec.intRange(1, 64).fieldOf("total_cuts").forGetter(CarcassData::totalCuts),
            ItemStackTemplate.CODEC.listOf().optionalFieldOf("leftovers", List.of()).forGetter(CarcassData::leftovers),
            BuiltInRegistries.ITEM.holderByNameCodec().listOf().optionalFieldOf("replaces", List.of()).forGetter(CarcassData::replaces),
            Codec.intRange(0, 3600).optionalFieldOf("bleed_seconds", 60).forGetter(CarcassData::bleedSeconds),
            Codec.intRange(1, 32).optionalFieldOf("skin_strokes", 3).forGetter(CarcassData::skinStrokes),
            Codec.intRange(0, 3).optionalFieldOf("blood_levels", 1).forGetter(CarcassData::bloodLevels),
            Codec.floatRange(0.1F, 4.0F).optionalFieldOf("length", 1.0F).forGetter(CarcassData::length)
    ).apply(instance, CarcassData::new));

    /** Whether a normal drop is one the carcass gives instead. */
    public boolean replaces(ItemStack drop) {
        for (Holder<Item> item : replaces) {
            if (drop.is(item)) return true;
        }
        for (ItemStackTemplate template : skins) {
            if (drop.is(template.item())) return true;
        }
        for (CutRegion region : regions) {
            if (drop.is(region.cut().item())) return true;
        }
        return false;
    }

    /** The region at a point along the hanging body (0 = head end at the bottom, 1 = hind end at the top). */
    public @Nullable CutRegion regionAt(float along) {
        for (CutRegion region : regions) {
            if (region.contains(along)) return region;
        }
        return null;
    }
}
