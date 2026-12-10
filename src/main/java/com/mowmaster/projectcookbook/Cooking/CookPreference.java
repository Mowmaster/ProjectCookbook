package com.mowmaster.projectcookbook.Cooking;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.mowmaster.projectcookbook.Registry.PCDataMaps;
import net.minecraft.core.Holder;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.Item;
import org.jspecify.annotations.Nullable;

/**
 * Data map value (projectcookbook:cook_preference), keyed by the raw item (a steak, a chop): it cooks by degrees, Rare,
 * Medium or Well Done (Doneness), and is best at one of them. Taken out at the preferred degree it gains a quality star;
 * one degree away, none; two away, it loses one (a well-done cut taken out rare). Overcooked and burnt are as always.
 * Food without a preference just cooks until done (Doneness.PERFECT).
 */
public record CookPreference(Degree preferred) {
    /** The degrees, in cooking order (their Doneness: RARE, MEDIUM, PERFECT). */
    public enum Degree implements StringRepresentable {
        RARE, MEDIUM, WELL_DONE;

        public static final Codec<Degree> CODEC = StringRepresentable.fromEnum(Degree::values);

        @Override
        public String getSerializedName() {
            return name().toLowerCase();
        }

        public static @Nullable Degree of(Doneness doneness) {
            return switch (doneness) {
                case RARE -> RARE;
                case MEDIUM -> MEDIUM;
                case PERFECT -> WELL_DONE;
                default -> null;
            };
        }
    }

    public static final Codec<CookPreference> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Degree.CODEC.fieldOf("preferred").forGetter(CookPreference::preferred)
    ).apply(instance, CookPreference::new));

    public static @Nullable CookPreference of(Holder<Item> item) {
        return item.getData(PCDataMaps.COOK_PREFERENCE);
    }

    /** Stars gained or lost taking it out at this doneness. */
    public int qualityChange(Doneness doneness) {
        Degree degree = Degree.of(doneness);
        if (degree == null) return doneness.qualityChange();
        int away = Math.abs(degree.ordinal() - preferred.ordinal());
        return away == 0 ? 1 : away == 1 ? 0 : -1;
    }

    public boolean prefers(Doneness doneness) {
        return Degree.of(doneness) == preferred;
    }
}
