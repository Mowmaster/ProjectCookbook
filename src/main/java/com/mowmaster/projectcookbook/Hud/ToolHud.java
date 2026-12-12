package com.mowmaster.projectcookbook.Hud;

import com.mojang.serialization.Codec;
import com.mowmaster.projectcookbook.Cookbook.CookbookItem;
import com.mowmaster.projectcookbook.PCReferences;
import com.mowmaster.projectcookbook.PCServerConfig;
import com.mowmaster.projectcookbook.Registry.PCAttachments;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.player.Player;

import java.util.HashMap;
import java.util.Map;

/**
 * Where each tool's readings go, per player and per kind of tool (IToolHud.hudKey: the hydrometer's setting is the
 * brewing setting, whichever hydrometer is held): FULL, MowLib's paper on the left; or COMPACT, a few lines in the top
 * HUD (Client/CompactHud). Toggled with MowLib's activate key while holding the tool, kept on the player
 * (projectcookbook:tool_hud). Unset kinds use the server config's default (toolHudDefault). Holding the cookbook in
 * either hand always makes the tools compact: the cookbook has the left side.
 */
public final class ToolHud {
    private ToolHud() {}

    public enum Mode implements StringRepresentable {
        FULL, COMPACT;

        public static final Codec<Mode> CODEC = StringRepresentable.fromEnum(Mode::values);

        @Override
        public String getSerializedName() {
            return name().toLowerCase();
        }
    }

    public static final Codec<Map<String, Mode>> CODEC = Codec.unboundedMap(Codec.STRING, Mode.CODEC);

    public static Mode mode(Player player, String key) {
        Map<String, Mode> modes = player.getExistingDataOrNull(PCAttachments.TOOL_HUD);
        Mode mode = modes != null ? modes.get(key) : null;
        return mode != null ? mode : PCServerConfig.TOOL_HUD_DEFAULT.get();
    }

    /** Whether the player holds a cookbook in either hand (it takes the left side: the tools go compact). */
    public static boolean cookbookHeld(Player player) {
        return CookbookItem.isHeld(player);
    }

    /** Whether this kind of tool's readings go in the top HUD now (its setting, or the cookbook held). */
    public static boolean compact(Player player, String key) {
        return cookbookHeld(player) || mode(player, key) == Mode.COMPACT;
    }

    /** The client's player (set by the client, ProjectCookbookClient; nothing on a dedicated server). */
    public static java.util.function.Supplier<@org.jspecify.annotations.Nullable Player> clientPlayer = () -> null;

    /**
     * Whether a held tool of this kind shows on MowLib's paper (client: IReadableItem.readWhenHeld). Not in compact mode,
     * so nothing of it shows on the left, not even its tooltip.
     */
    public static boolean paperShown(String key) {
        Player player = clientPlayer.get();
        return player == null || !compact(player, key);
    }

    /** Flips a kind of tool's setting (server), with a sound and a message over the hotbar. */
    public static void toggle(ServerPlayer player, String key) {
        Mode next = mode(player, key) == Mode.FULL ? Mode.COMPACT : Mode.FULL;
        Map<String, Mode> modes = new HashMap<>(player.getData(PCAttachments.TOOL_HUD));
        modes.put(key, next);
        player.setData(PCAttachments.TOOL_HUD, Map.copyOf(modes));
        player.syncData(PCAttachments.TOOL_HUD);
        player.level().playSound(null, player.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 0.6F, 1.2F);
        player.sendOverlayMessage(Component.translatable("hud." + PCReferences.MODID + "." + next.getSerializedName(),
                Component.translatable("hud." + PCReferences.MODID + ".kind." + key)));
    }
}
