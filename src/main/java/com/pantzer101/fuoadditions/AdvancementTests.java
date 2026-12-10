package com.pantzer101.fuoadditions;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Game tests for the advancement tab. */
@GameTestHolder(FedUpOnionsAdditions.MODID)
@PrefixGameTestTemplate(false)
public class AdvancementTests {

    /** Every advancement loads, is in our tab, and has a title and description in the lang file. */
    @GameTest(template = "empty")
    public static void advancementsLoad(GameTestHelper helper) throws Exception {
        JsonObject lang;
        try (var in = AdvancementTests.class.getResourceAsStream("/assets/" + FedUpOnionsAdditions.MODID + "/lang/en_us.json")) {
            lang = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        }
        var advancements = helper.getLevel().getServer().getAdvancements();
        var ours = advancements.getAllAdvancements().stream()
                .filter(a -> a.id().getNamespace().equals(FedUpOnionsAdditions.MODID)).toList();
        helper.assertTrue(ours.size() == 13, "Expected 13 advancements, found " + ours.size());
        for (var holder : ours) {
            var root = advancements.tree().get(holder).root().holder().id();
            helper.assertTrue(root.getPath().equals("root"), holder.id() + " isn't in the mod's tab");
            String key = "advancements." + FedUpOnionsAdditions.MODID + "." + holder.id().getPath().replace('/', '.');
            helper.assertTrue(lang.has(key + ".title") && lang.has(key + ".description"), "Missing lang for " + key);
        }
        for (String path : new String[] { ModAdvancements.BUNKER_CONNECT, ModAdvancements.BUNKER_OPEN, ModAdvancements.STAR_SHOWER, ModAdvancements.COMET_KILL, ModAdvancements.FIND_GEODUDE }) {
            helper.assertTrue(ours.stream().anyMatch(a -> a.id().getPath().equals(path)), "Code awards a missing advancement: " + path);
        }
        helper.succeed();
    }
}
