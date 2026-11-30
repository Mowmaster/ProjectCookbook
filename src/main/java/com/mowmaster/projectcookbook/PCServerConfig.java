package com.mowmaster.projectcookbook;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Gameplay settings, decided by the server and synced to players (ModConfig.Type.SYNCED). */
public class PCServerConfig {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.BooleanValue KITCHEN_FIRES = BUILDER
            .comment("Whether food left burning on a stove sets the stove on fire")
            .define("kitchenFires", true);

    public static final ModConfigSpec SPEC = BUILDER.build();
}
