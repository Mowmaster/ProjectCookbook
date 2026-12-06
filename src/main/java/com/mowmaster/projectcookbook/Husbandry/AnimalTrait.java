package com.mowmaster.projectcookbook.Husbandry;

import com.mowmaster.projectcookbook.PCReferences;
import net.minecraft.network.chat.Component;

/**
 * What an animal's breed (its vanilla variant, which comes from the biome it's from) is good at:
 * cold-climate breeds are Hardy (bad weather doesn't stress them), warm-climate breeds are Calm (threats stress them
 * half as much), temperate breeds are Thrifty (they fatten up a day sooner).
 */
public enum AnimalTrait {
    NONE,
    HARDY,
    CALM,
    THRIFTY;

    public Component displayName() {
        return Component.translatable("husbandry." + PCReferences.MODID + ".trait." + name().toLowerCase());
    }

    /** The trait for a variant name (as HusbandryEvents.variant gives it). */
    public static AnimalTrait of(String variant) {
        if (variant == null) return NONE;
        String name = variant.substring(variant.indexOf(':') + 1);
        return switch (name) {
            // Cows, pigs, chickens
            case "cold" -> HARDY;
            case "warm" -> CALM;
            case "temperate" -> THRIFTY;
            // Rabbits: snowy, desert, the rest
            case "white", "white_splotched" -> HARDY;
            case "gold" -> CALM;
            case "brown", "black", "salt" -> THRIFTY;
            // Tropical fish: small-bodied patterns are calm, large-bodied ones hardy (crowding bothers them less)
            case "kob", "sunstreak", "snooper", "dasher", "brinely", "spotty" -> CALM;
            case "flopper", "stripey", "glitter", "blockfish", "betty", "clayfish" -> HARDY;
            default -> NONE;
        };
    }
}
