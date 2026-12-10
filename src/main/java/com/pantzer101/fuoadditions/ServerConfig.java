package com.pantzer101.fuoadditions;

import java.util.List;

import com.pantzer101.fuoadditions.satchel.Station;

import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The mod's gameplay config: serverconfig/fuoadditions-server.toml inside each world (new worlds copy defaultconfigs/),
 * also editable from the in-game config screen. Each feature has its own section; push() opens one and pop() closes it.
 * The server sends it to players as they join, so things like the satchel's wheel and the bow's recharge bar match it.
 */
public class ServerConfig {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    // Top level, before the sections
    public static final ModConfigSpec.BooleanValue PREVENT_TRAMPLING = BUILDER
            .comment("Stop players and mobs from trampling farmland")
            .define("preventTrampling", true);

    // [homeKey]
    public static final ModConfigSpec.IntValue HOME_KEY_CHANNEL_SECONDS = BUILDER
            .comment("Home Key settings")
            .push("homeKey")
            .comment("How many seconds the Home Key must channel before teleporting")
            .defineInRange("channelSeconds", 3, 1, 60);

    public static final ModConfigSpec.IntValue HOME_KEY_COOLDOWN_SECONDS = BUILDER
            .comment("Cooldown in seconds after a successful Home Key teleport")
            .defineInRange("cooldownSeconds", 60, 0, 3600);

    public static final ModConfigSpec.BooleanValue HOME_KEY_CROSS_DIMENSION = BUILDER
            .comment("Whether the Home Key can teleport between dimensions")
            .define("crossDimension", true);

    // [prismaticOre]
    public static final ModConfigSpec.DoubleValue PRISMATIC_WEIGHT_EXPONENT = BUILDER
            .pop()
            .comment("Prismatic Ore settings")
            .push("prismaticOre")
            .comment("How closely Prismatic Ore drops follow real ore spawn rates.",
                    "Lower values flatten the odds so rare ores drop more often (1.0 =  proportional to each ore in world generation, 0.5 = square root, 0.0 = every ore equally likely).")
            .defineInRange("weightExponent", 0.7, 0.0, 2.0);

    public static final ModConfigSpec.ConfigValue<List<? extends String>> PRISMATIC_BLOCKLIST = BUILDER
            .comment("Ores Prismatic Ore will never drop.",
                    "Use block IDs (\"minecraft:ancient_debris\") or block tags starting with # (\"#c:ores/netherite_scrap\").")
            .defineListAllowEmpty("blocklist", List.of(), () -> "", ServerConfig::isBlockOrTagId);

    // [sprinkler]
    public static final ModConfigSpec.IntValue SPRINKLER_RADIUS = BUILDER
            .pop()
            .comment("Sprinkler settings")
            .push("sprinkler")
            .comment("How far the Sprinkler reaches in each direction (4 = a 9x9 area)")
            .defineInRange("radius", 4, 1, 8);

    public static final ModConfigSpec.IntValue SPRINKLER_INTERVAL_TICKS = BUILDER
            .comment("Ticks between sprays")
            .defineInRange("intervalTicks", 40, 5, 1200);

    public static final ModConfigSpec.DoubleValue SPRINKLER_GROWTH_CHANCE = BUILDER
            .comment("Chance per spray that each crop in range gets an extra growth tick")
            .defineInRange("growthChance", 0.1, 0.0, 1.0);

    public static final ModConfigSpec.IntValue SPRINKLER_WATER_PER_SPRAY = BUILDER
            .comment("Water used per spray, in millibuckets")
            .defineInRange("waterPerSpray", 10, 0, 1000);

    public static final ModConfigSpec.IntValue SPRINKLER_RAIN_WATER = BUILDER
            .comment("Water a Sprinkler out in the rain collects between sprays, in millibuckets (0 = none)")
            .defineInRange("rainWater", 25, 0, 1000);

    // [starfallBow]
    public static final ModConfigSpec.IntValue SHOWER_COOLDOWN_SECONDS = BUILDER
            .pop()
            .comment("Starfall Bow settings")
            .push("starfallBow")
            .comment("Seconds for the Star Shower to recharge")
            .defineInRange("showerCooldownSeconds", 10, 1, 600);

    public static final ModConfigSpec.DoubleValue ARROW_DAMAGE = BUILDER
            .comment("Base damage of the bow's star arrows (a vanilla arrow is 2.0; a full draw multiplies it like a normal bow)")
            .defineInRange("arrowDamage", 3.0, 0.0, 100.0);

    public static final ModConfigSpec.DoubleValue STAR_DAMAGE = BUILDER
            .comment("Damage from each falling star in a Star Shower")
            .defineInRange("starDamage", 6.0, 0.0, 100.0);

    public static final ModConfigSpec.DoubleValue COMET_DAMAGE = BUILDER
            .comment("Damage from the comet that ends each Star Shower")
            .defineInRange("cometDamage", 10.0, 0.0, 100.0);

    public static final ModConfigSpec.BooleanValue SHOWER_HURTS_PLAYERS = BUILDER
            .comment("Whether falling stars can hurt other players (never the shooter or their pets)")
            .define("showerHurtsPlayers", true);

    // [workstationSatchel]
    public static final ModConfigSpec.ConfigValue<List<? extends String>> DISABLED_STATIONS = BUILDER
            .pop()
            .comment("Workstation Satchel settings")
            .push("workstationSatchel")
            .comment("Stations that can't be packed into or opened from a satchel.",
                    "Options: crafting, anvil, smithing, stonecutter, grindstone, loom, cartography, ender_chest, chipped, sawmill")
            .defineListAllowEmpty("disabledStations", List.of(), () -> "", id -> id instanceof String s && Station.byId(s).isPresent());

    public static final ModConfigSpec.BooleanValue USE_EASY_ANVILS = BUILDER
            .comment("With Easy Anvils installed, open its anvil screen from the satchel (false = always the vanilla anvil)")
            .define("useEasyAnvils", true);

    // [bunkers]
    public static final ModConfigSpec.IntValue WRONG_ANSWER_SECONDS = BUILDER
            .pop()
            .comment("Bunker settings")
            .push("bunkers")
            .comment("Seconds a bunker lock refuses new answers after a wrong one, so guessing is slow")
            .defineInRange("wrongAnswerSeconds", 20, 0, 600);

    public static final ModConfigSpec.BooleanValue SEALED_WALLS_UNBREAKABLE = BUILDER
            .comment("Whether sealed bunker walls are unbreakable and blast-proof until the puzzle is solved",
                    "(false = they mine and blow up like unsealed walls)")
            .define("sealedWallsUnbreakable", true);

    // [fileServer]
    public static final ModConfigSpec.IntValue MEGABYTES_PER_DRIVE = BUILDER
            .pop()
            .comment("File Server settings")
            .push("fileServer")
            .comment("Storage each Hard Drive adds to a File Server, in megabytes")
            .defineInRange("megabytesPerDrive", 1, 1, 1024);

    static final ModConfigSpec SPEC = BUILDER.build();

    /** Accepts "namespace:path" or "#namespace:path". Whether the block or tag exists is checked later, when it's used. */
    private static boolean isBlockOrTagId(Object entry) {
        if (!(entry instanceof String s) || s.isBlank()) return false;
        return ResourceLocation.tryParse(s.startsWith("#") ? s.substring(1) : s) != null;
    }

    /** False outside a world (main menu, early loading): server settings only load with a world. */
    public static boolean loaded() {
        return SPEC.isLoaded();
    }

    /** Bytes each Hard Drive adds. The default outside a world, e.g. for tooltips on the main menu. */
    public static long bytesPerDrive() {
        return (SPEC.isLoaded() ? MEGABYTES_PER_DRIVE.get() : MEGABYTES_PER_DRIVE.getDefault()) * 1_000_000L;
    }

    /** Ticks for the Star Shower to recharge. */
    public static int showerCooldownTicks() {
        return SHOWER_COOLDOWN_SECONDS.get() * 20;
    }

    /** False outside a world (e.g. tooltips on the main menu), where server settings aren't loaded. */
    public static boolean stationDisabled(Station station) {
        return SPEC.isLoaded() && DISABLED_STATIONS.get().contains(station.id());
    }
}
