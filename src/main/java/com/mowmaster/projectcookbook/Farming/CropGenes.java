package com.mowmaster.projectcookbook.Farming;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.RandomSource;

import java.util.ArrayList;
import java.util.List;

/**
 * A seed's six genes (Gene), like Rust's: "GGYHWX". Seeds have none until planted in crop sticks or breeder sticks,
 * where they get random (wild) ones; a crop grown in sticks drops seeds with its genes. A crop in breeder sticks is
 * crossbred from the crops around it (crossbreed).
 * <p>
 * Effects, per gene: G grows 15% faster; Y gives 15% more produce; H lets the crop grow in 3% drier and wetter soil
 * and a little colder and hotter climates (0.1), and use 10% less water; W uses 20% more water; X does nothing.
 */
public record CropGenes(List<Gene> slots) {
    public static final int SLOTS = 6;
    public static final float GROWTH_PER_GENE = 0.15F;
    public static final float YIELD_PER_GENE = 0.15F;
    public static final int HARDY_WATER = 3;
    public static final float HARDY_CLIMATE = 0.1F;
    public static final float HARDY_WATER_USE = 0.1F;
    public static final float THIRSTY_WATER_USE = 0.2F;

    public static final Codec<CropGenes> CODEC = Codec.STRING.xmap(CropGenes::fromCode, CropGenes::code);
    public static final StreamCodec<ByteBuf, CropGenes> STREAM_CODEC = ByteBufCodecs.STRING_UTF8.map(CropGenes::fromCode, CropGenes::code);

    public CropGenes {
        List<Gene> fixed = new ArrayList<>(slots);
        while (fixed.size() < SLOTS) fixed.add(Gene.X);
        slots = List.copyOf(fixed.subList(0, SLOTS));
    }

    /** From letters ("GGYHWX"); anything unknown or missing is X. */
    public static CropGenes fromCode(String code) {
        List<Gene> slots = new ArrayList<>();
        for (int i = 0; i < Math.min(SLOTS, code.length()); i++) slots.add(Gene.fromLetter(code.charAt(i)));
        return new CropGenes(slots);
    }

    public String code() {
        StringBuilder code = new StringBuilder();
        for (Gene gene : slots) code.append(gene.name());
        return code.toString();
    }

    /** Random genes for a wild seed: mostly W and X, like a wild Rust seed. */
    public static CropGenes wild(RandomSource random) {
        int total = 0;
        for (Gene gene : Gene.values()) total += gene.wildChance();
        List<Gene> slots = new ArrayList<>();
        for (int i = 0; i < SLOTS; i++) {
            int roll = random.nextInt(total);
            for (Gene gene : Gene.values()) {
                roll -= gene.wildChance();
                if (roll < 0) {
                    slots.add(gene);
                    break;
                }
            }
        }
        return new CropGenes(slots);
    }

    public int count(Gene gene) {
        int count = 0;
        for (Gene slot : slots) {
            if (slot == gene) count++;
        }
        return count;
    }

    public float growthMultiplier() {
        return 1.0F + GROWTH_PER_GENE * count(Gene.G);
    }

    public float yieldMultiplier() {
        return 1.0F + YIELD_PER_GENE * count(Gene.Y);
    }

    /** A crop's needs with these genes: hardiness widens its water and climate ranges; water use goes down (H) or up (W). */
    public CropNeeds adjust(CropNeeds needs) {
        int hardy = count(Gene.H);
        float use = 1.0F - HARDY_WATER_USE * hardy + THIRSTY_WATER_USE * count(Gene.W);
        return new CropNeeds(needs.nitrogen(), needs.phosphorus(), needs.potassium(),
                Math.max(0, needs.waterMin() - HARDY_WATER * hardy), Math.min(100, needs.waterMax() + HARDY_WATER * hardy),
                needs.coldest() - HARDY_CLIMATE * hardy, needs.hottest() + HARDY_CLIMATE * hardy,
                Math.max(1, Math.round(needs.waterUse() * use)));
    }

    /**
     * Rust's crossbreeding: for each slot, the genes of the crops around it in that slot are added up by weight (bad
     * genes 1.0, good 0.6). The heaviest (a tie picked at random) replaces the centre's gene if it outweighs it.
     */
    public static CropGenes crossbreed(CropGenes centre, List<CropGenes> donors, RandomSource random) {
        if (donors.isEmpty()) return centre;
        List<Gene> result = new ArrayList<>(centre.slots());
        Gene[] genes = Gene.values();
        for (int i = 0; i < SLOTS; i++) {
            float[] sums = new float[genes.length];
            for (CropGenes donor : donors) {
                Gene gene = donor.slots().get(i);
                sums[gene.ordinal()] += gene.weight();
            }
            float best = 0.0F;
            List<Gene> top = new ArrayList<>();
            for (Gene gene : genes) {
                float sum = sums[gene.ordinal()];
                if (sum <= 0.0F) continue;
                if (sum > best + 0.001F) {
                    best = sum;
                    top.clear();
                    top.add(gene);
                } else if (Math.abs(sum - best) <= 0.001F) {
                    top.add(gene);
                }
            }
            if (!top.isEmpty() && best > result.get(i).weight() + 0.001F) result.set(i, top.get(random.nextInt(top.size())));
        }
        return new CropGenes(result);
    }

    /** The six letters, good genes green and bad red. */
    public MutableComponent describe() {
        MutableComponent text = Component.empty();
        for (Gene gene : slots) text.append(Component.literal(gene.name()).withStyle(gene.color()));
        return text;
    }
}
