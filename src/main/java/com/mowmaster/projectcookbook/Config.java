package com.mowmaster.projectcookbook;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.common.ModConfigSpec;

// An example config class. This is not required, but it's a good idea to have one to keep your config organized.
// Demonstrates how to use Neo's config APIs
public class Config {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.BooleanValue LOG_DIRT_BLOCK = BUILDER
            .comment("Whether to log the dirt block on common setup")
            .define("logDirtBlock", true);

    public static final ModConfigSpec.IntValue MAGIC_NUMBER = BUILDER
            .comment("A magic number")
            .defineInRange("magicNumber", 42, 0, Integer.MAX_VALUE);

    public static final ModConfigSpec.ConfigValue<String> MAGIC_NUMBER_INTRODUCTION = BUILDER
            .comment("What you want the introduction message to be for the magic number")
            .define("magicNumberIntroduction", "The magic number is... ");

    // a list of strings that are treated as resource locations for items
    public static final ModConfigSpec.ConfigValue<List<? extends String>> ITEM_STRINGS = BUILDER
            .comment("A list of items to log on common setup.")
            .defineListAllowEmpty("items", List.of("minecraft:iron_ingot"), () -> "", Config::validateItemName);

    public enum HudSide { LEFT, RIGHT }

    /** Which side of the crosshair the fishing minigame's bars sit (Client/FishingHud). */
    public static final ModConfigSpec.EnumValue<HudSide> FISHING_HUD_SIDE = BUILDER
            .comment("Which side of the crosshair the fishing minigame's bars are drawn: LEFT or RIGHT")
            .defineEnum("fishingHudSide", HudSide.RIGHT);

    // The cookbook drawn at the side of the screen while held (Client/CookbookHud)
    public static final ModConfigSpec.EnumValue<com.mowmaster.mowlib.client.HudAnchor> COOKBOOK_ANCHOR = BUILDER
            .comment("Where on the screen the held cookbook is drawn")
            .defineEnum("cookbookPosition", com.mowmaster.mowlib.client.HudAnchor.MIDDLE_LEFT);
    public static final ModConfigSpec.IntValue COOKBOOK_X = BUILDER
            .comment("Moves the held cookbook right (negative: left), in GUI pixels")
            .defineInRange("cookbookX", 0, -2000, 2000);
    public static final ModConfigSpec.IntValue COOKBOOK_Y = BUILDER
            .comment("Moves the held cookbook down (negative: up), in GUI pixels")
            .defineInRange("cookbookY", 0, -2000, 2000);
    public static final ModConfigSpec.IntValue COOKBOOK_SCALE = BUILDER
            .comment("The held cookbook's size, in percent of the opened book's")
            .defineInRange("cookbookScale", 90, 20, 200);

    static final ModConfigSpec SPEC = BUILDER.build();

    private static boolean validateItemName(final Object obj) {
        return obj instanceof String itemName && BuiltInRegistries.ITEM.containsKey(Identifier.parse(itemName));
    }
}
