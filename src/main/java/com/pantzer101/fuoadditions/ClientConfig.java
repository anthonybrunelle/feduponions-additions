package com.pantzer101.fuoadditions;

import net.neoforged.neoforge.common.ModConfigSpec;

/** The mod's client config: fuoadditions-client.toml, for settings that only affect your own game. */
public class ClientConfig {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.BooleanValue LOAD_CHIME = BUILDER
            .comment("Play a chime when the game finishes loading and reaches the main menu")
            .define("loadChime", true);

    public static final ModConfigSpec.BooleanValue SATCHEL_HOLD_KEY = BUILDER
            .comment("Workstation Satchel key: true = hold the key, point at a station and let go to open it;",
                    "false = tap the key to open the wheel, then click a station")
            .define("satchelHoldKey", true);

    public static final ModConfigSpec.BooleanValue ANIMATE_TIDESTAR_ARMOR = BUILDER
            .comment("Animate the colours of worn Tidestar armor (false = a still texture)")
            .define("animateTidestarArmor", true);

    static final ModConfigSpec SPEC = BUILDER.build();
}
