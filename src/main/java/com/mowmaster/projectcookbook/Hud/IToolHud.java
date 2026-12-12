package com.mowmaster.projectcookbook.Hud;

import com.mowmaster.mowlib.keys.IActivatable;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * A tool whose readings can show full (MowLib's paper, on the left) or compact (the top HUD: Client/CompactHud). MowLib's
 * activate key, while holding it, flips the setting for its kind (ToolHud).
 */
public interface IToolHud extends IActivatable {
    /** Its kind of tool, sharing one setting (ToolHud), e.g. "brewing" for the hydrometer. */
    String hudKey();

    /** Its compact lines for what the player looks at now (client), or null when there's nothing it reads there. */
    @Nullable List<HudLine> compact(ItemStack stack, Level level, Player player);

    @Override
    default boolean canActivate(ItemStack stack) {
        return true;
    }

    @Override
    default void activate(ItemStack stack, ServerPlayer player) {
        ToolHud.toggle(player, hudKey());
    }
}
