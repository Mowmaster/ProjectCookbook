package com.mowmaster.projectcookbook.Hud;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * One line of a tool's compact HUD (Client/CompactHud): text and item icons side by side. An icon can be dimmed (a care
 * not done yet: the wheat grey until it's been fed).
 */
public record HudLine(List<Part> parts) {
    public sealed interface Part permits Text, Icon {}

    public record Text(Component text) implements Part {}

    public record Icon(ItemStack stack, boolean dim) implements Part {}

    public static HudLine of(Component text) {
        return new HudLine(List.of(new Text(text)));
    }

    public boolean hasIcon() {
        for (Part part : parts) if (part instanceof Icon) return true;
        return false;
    }

    /** Builds a line a part at a time. */
    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {
        private final List<Part> parts = new ArrayList<>();

        public Builder text(Component text) {
            parts.add(new Text(text));
            return this;
        }

        public Builder icon(ItemStack stack, boolean done) {
            parts.add(new Icon(stack, !done));
            return this;
        }

        public boolean isEmpty() {
            return parts.isEmpty();
        }

        public HudLine build() {
            return new HudLine(List.copyOf(parts));
        }
    }

    /** A paper's lines made compact: its title dropped (the top label already names what's looked at), blank lines skipped, at most this many. */
    public static List<HudLine> fromPaper(List<Component> paper, int max) {
        List<HudLine> lines = new ArrayList<>();
        for (int i = 1; i < paper.size() && lines.size() < max; i++) {
            Component line = paper.get(i);
            if (line.getString().isBlank()) continue;
            lines.add(of(line));
        }
        return lines;
    }
}
