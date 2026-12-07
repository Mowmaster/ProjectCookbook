package com.mowmaster.projectcookbook.Smoking;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.Item;
import net.minecraft.core.registries.BuiltInRegistries;

import java.util.Optional;

/**
 * Data map value (projectcookbook:smoking), keyed by what can be smoked: meat (hung on a smoking hook or curing rack in
 * smoke) cooks through into its result in DAYS days of low smoke; cheese (a cheese wheel set down in smoke) takes on a
 * full smoke in DAYS days of cold smoke (SmokedFood).
 */
public record SmokingRecipe(Kind kind, float days, Optional<Item> result) {
    public enum Kind implements StringRepresentable {
        MEAT, CHEESE;

        public static final Codec<Kind> CODEC = StringRepresentable.fromEnum(Kind::values);

        @Override
        public String getSerializedName() {
            return name().toLowerCase();
        }
    }

    public static final Codec<SmokingRecipe> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Kind.CODEC.fieldOf("kind").forGetter(SmokingRecipe::kind),
            Codec.floatRange(0.1F, 10.0F).fieldOf("days").forGetter(SmokingRecipe::days),
            BuiltInRegistries.ITEM.byNameCodec().optionalFieldOf("result").forGetter(SmokingRecipe::result)
    ).apply(instance, SmokingRecipe::new));

    public static SmokingRecipe meat(Item result, float days) {
        return new SmokingRecipe(Kind.MEAT, days, Optional.of(result));
    }

    public static SmokingRecipe cheese(float days) {
        return new SmokingRecipe(Kind.CHEESE, days, Optional.empty());
    }
}
