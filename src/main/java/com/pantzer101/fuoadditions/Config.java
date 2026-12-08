package com.pantzer101.fuoadditions;

import java.util.List;

import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The mod's common config: fuoadditions-common.toml, also editable from the in-game config screen.
 * Each feature has its own section. push() opens a section and pop() closes it.
 */
public class Config {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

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
            .defineListAllowEmpty("blocklist", List.of(), () -> "", Config::isBlockOrTagId);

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

    // Top level, after the sections
    public static final ModConfigSpec.BooleanValue PREVENT_TRAMPLING = BUILDER
            .pop()
            .comment("Stop players and mobs from trampling farmland")
            .define("preventTrampling", true);

    static final ModConfigSpec SPEC = BUILDER.build();

    /** Accepts "namespace:path" or "#namespace:path". Whether the block or tag exists is checked later, when it's used. */
    private static boolean isBlockOrTagId(Object entry) {
        if (!(entry instanceof String s) || s.isBlank()) return false;
        return ResourceLocation.tryParse(s.startsWith("#") ? s.substring(1) : s) != null;
    }
}
