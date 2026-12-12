package com.mowmaster.projectcookbook;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Gameplay settings, decided by the server and synced to players (ModConfig.Type.SYNCED). */
public class PCServerConfig {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.BooleanValue KITCHEN_FIRES = BUILDER
            .comment("Whether food left burning on a stove sets the stove on fire")
            .define("kitchenFires", true);

    /** Where tools' readings show until a player changes it with the activate key (Hud/ToolHud). */
    public static final ModConfigSpec.EnumValue<com.mowmaster.projectcookbook.Hud.ToolHud.Mode> TOOL_HUD_DEFAULT = BUILDER
            .comment("Where tools' readings show until a player changes it (MowLib's activate key while holding the tool): FULL (the paper on the left) or COMPACT (a few lines in the top HUD)")
            .defineEnum("toolHudDefault", com.mowmaster.projectcookbook.Hud.ToolHud.Mode.FULL);

    public static final ModConfigSpec SPEC = BUILDER.build();
}
