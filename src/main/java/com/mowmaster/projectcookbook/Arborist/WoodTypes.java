package com.mowmaster.projectcookbook.Arborist;

import com.mowmaster.projectcookbook.PCReferences;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Map;

/**
 * Kinds of wood, named by their logs (minecraft:oak from oak_log, oak_wood, stripped_oak_log...), and what each gives
 * as real woods do: its smoke when smoking meat (how strong, and its flavour notes), and the notes a cask of it gives
 * aged drinks. Woods nobody smokes with or makes casks from have none of either.
 */
public final class WoodTypes {
    private WoodTypes() {}

    /** How strong a wood's smoke is. */
    public enum Intensity {
        MILD, MEDIUM, STRONG;

        public Component displayName() {
            return Component.translatable("smoke." + PCReferences.MODID + "." + name().toLowerCase());
        }
    }

    /** A wood's smoke (null intensity: not used for smoking) and cask notes (empty: not used for casks). */
    public record Profile(@Nullable Intensity smoke, List<String> smokeNotes, List<String> caskNotes) {
        public boolean smokes() {
            return smoke != null;
        }
    }

    private static final Profile NONE = new Profile(null, List.of(), List.of());

    /** Real-world uses of each wood; flavour notes are lang keys (flavor.projectcookbook.<note>). */
    private static final Map<String, Profile> PROFILES = Map.ofEntries(
            Map.entry("minecraft:oak", new Profile(Intensity.MEDIUM, List.of("smoky", "earthy"), List.of("vanilla", "toast", "spice", "tannin"))),
            Map.entry("minecraft:dark_oak", new Profile(Intensity.STRONG, List.of("smoky", "earthy", "bold"), List.of("dark_toast", "coffee", "chocolate", "tannin"))),
            Map.entry("minecraft:birch", new Profile(Intensity.MILD, List.of("sweet", "light"), List.of())),
            Map.entry("minecraft:cherry", new Profile(Intensity.MILD, List.of("sweet", "fruity", "rosy_colour"), List.of("red_fruit", "almond", "sweetness"))),
            Map.entry("minecraft:acacia", new Profile(Intensity.STRONG, List.of("earthy", "bold"), List.of("floral", "honey", "fresh"))),
            Map.entry("minecraft:pale_oak", new Profile(Intensity.MILD, List.of("smoky", "light"), List.of()))
    );

    /** The kind of wood a log, wood or stripped block is (minecraft:stripped_oak_log: minecraft:oak). */
    public static Identifier woodOf(Identifier block) {
        String path = block.getPath();
        if (path.startsWith("stripped_")) path = path.substring("stripped_".length());
        for (String suffix : new String[] {"_log", "_wood", "_stem", "_hyphae", "_block"}) {
            if (path.endsWith(suffix)) {
                path = path.substring(0, path.length() - suffix.length());
                break;
            }
        }
        return Identifier.fromNamespaceAndPath(block.getNamespace(), path);
    }

    public static Identifier woodOf(Block block) {
        return woodOf(BuiltInRegistries.BLOCK.getKey(block));
    }

    public static Profile profile(Identifier wood) {
        return PROFILES.getOrDefault(wood.toString(), NONE);
    }

    /** "Oak", "Dark Oak": from wood.<namespace>.<wood>, or its log's name without "Log". */
    public static MutableComponent name(Identifier wood) {
        String key = "wood." + wood.getNamespace() + "." + wood.getPath();
        String fallback = capitalise(wood.getPath().replace('_', ' '));
        return Component.translatableWithFallback(key, fallback);
    }

    private static String capitalise(String words) {
        StringBuilder out = new StringBuilder();
        for (String word : words.split(" ")) {
            if (word.isEmpty()) continue;
            if (!out.isEmpty()) out.append(' ');
            out.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
        }
        return out.toString();
    }

    private static MutableComponent notes(List<String> notes) {
        MutableComponent text = Component.empty();
        for (int i = 0; i < notes.size(); i++) {
            if (i > 0) text.append(", ");
            text.append(Component.translatable("flavor." + PCReferences.MODID + "." + notes.get(i)));
        }
        return text;
    }

    /** Tooltip lines: "Smoke: Mild - sweet, fruity" and "Cask: red fruit, almond". */
    public static List<Component> describe(Identifier wood, boolean smoke, boolean cask) {
        Profile profile = profile(wood);
        String key = "tooltip." + PCReferences.MODID + ".";
        java.util.ArrayList<Component> lines = new java.util.ArrayList<>();
        if (smoke) {
            lines.add(profile.smokes()
                    ? Component.translatable(key + "smoke", profile.smoke().displayName(), notes(profile.smokeNotes())).withStyle(ChatFormatting.GRAY)
                    : Component.translatable(key + "smoke_none").withStyle(ChatFormatting.DARK_GRAY));
        }
        if (cask) {
            lines.add(!profile.caskNotes().isEmpty()
                    ? Component.translatable(key + "cask_notes", notes(profile.caskNotes())).withStyle(ChatFormatting.GRAY)
                    : Component.translatable(key + "cask_none").withStyle(ChatFormatting.DARK_GRAY));
        }
        return lines;
    }
}
