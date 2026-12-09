package com.mowmaster.projectcookbook.Pantry;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.Registry.PCDataMaps;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * Data map value (projectcookbook:pantry), keyed by an ingredient kept in kitchen containers: the colour it shows in
 * jars, canisters, bags and measuring tools, the letter on a label for it (textures/item/cooking/label_<icon>.png),
 * and whether it's a spice (spice jars) or a bulk ingredient (canisters and bags; they take spices too). Its flavour
 * text is pantry.projectcookbook.<item>.flavor and .effect.
 */
public record PantryIngredient(int color, String icon, Kind kind) {
    public enum Kind implements StringRepresentable {
        SPICE, BULK;

        public static final Codec<Kind> CODEC = StringRepresentable.fromEnum(Kind::values);

        @Override
        public String getSerializedName() {
            return name().toLowerCase();
        }
    }

    public static final Codec<PantryIngredient> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.fieldOf("color").forGetter(PantryIngredient::color),
            Codec.STRING.fieldOf("icon").forGetter(PantryIngredient::icon),
            Kind.CODEC.optionalFieldOf("kind", Kind.SPICE).forGetter(PantryIngredient::kind)
    ).apply(instance, PantryIngredient::new));

    public static @Nullable PantryIngredient of(Item item) {
        return item.builtInRegistryHolder().getData(PCDataMaps.PANTRY);
    }

    public static @Nullable PantryIngredient of(ItemStack stack) {
        return stack.isEmpty() ? null : of(stack.getItem());
    }

    /** The label texture for an ingredient (its letter). */
    public Identifier labelTexture() {
        return Identifier.fromNamespaceAndPath(PCReferences.MODID, "textures/item/cooking/label_" + icon + ".png");
    }

    private static String key(Item item) {
        Identifier id = BuiltInRegistries.ITEM.getKey(item);
        return "pantry." + id.getNamespace() + "." + id.getPath();
    }

    /** What it's used for, as a cook would say. */
    public static Component flavor(Item item) {
        return Component.translatableWithFallback(key(item) + ".flavor", "");
    }

    /** What it does to a dish's flavour. */
    public static Component effect(Item item) {
        return Component.translatableWithFallback(key(item) + ".effect", "");
    }
}
