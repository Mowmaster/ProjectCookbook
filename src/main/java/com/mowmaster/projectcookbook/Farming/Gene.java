package com.mowmaster.projectcookbook.Farming;

import com.mowmaster.projectcookbook.PCReferences;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

/**
 * One gene of a seed's six (CropGenes), after Rust's plant genetics: G growth, Y yield, H hardiness (good), W water
 * (drinks more) and X empty (bad). The weight is how strongly it's passed on in crossbreeding: bad genes are dominant
 * (1.0) over good ones (0.6), so breeding good seeds takes care.
 */
public enum Gene {
    G(0.6F, 2, true),
    Y(0.6F, 2, true),
    H(0.6F, 2, true),
    W(1.0F, 3, false),
    X(1.0F, 3, false);

    private final float weight;
    /** How likely a wild (traitless) seed gets it, out of the total (12). */
    private final int wildChance;
    private final boolean good;

    Gene(float weight, int wildChance, boolean good) {
        this.weight = weight;
        this.wildChance = wildChance;
        this.good = good;
    }

    public float weight() {
        return weight;
    }

    public int wildChance() {
        return wildChance;
    }

    public boolean good() {
        return good;
    }

    public ChatFormatting color() {
        return good ? ChatFormatting.DARK_GREEN : ChatFormatting.RED;
    }

    public static Gene fromLetter(char letter) {
        for (Gene gene : values()) {
            if (gene.name().charAt(0) == Character.toUpperCase(letter)) return gene;
        }
        return X;
    }

    /** "Growth", "Yield"... */
    public Component displayName() {
        return Component.translatable("gene." + PCReferences.MODID + "." + name().toLowerCase()).withStyle(color());
    }
}
