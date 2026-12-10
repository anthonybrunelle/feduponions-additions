package com.pantzer101.fuoadditions.homekey;

import com.pantzer101.fuoadditions.FedUpOnionsAdditions;

import net.minecraft.ChatFormatting;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Game tests for the Home Key. Run with: gradlew runGameTestServer */
@GameTestHolder(FedUpOnionsAdditions.MODID)
@PrefixGameTestTemplate(false)
public class HomeKeyTests {

    /** The channel's progress bar starts empty and fills up by the end. */
    @GameTest(template = "empty")
    public static void channelProgressFills(GameTestHelper helper) {
        int total = HomeKeyTeleport.channelTicks();
        helper.assertTrue(filled(HomeKeyChannels.progress(0)) == 0, "Should start empty");
        helper.assertTrue(filled(HomeKeyChannels.progress(total / 2)) == 5, "Should be half full halfway");
        helper.assertTrue(filled(HomeKeyChannels.progress(total)) == 10, "Should be full at the end");
        helper.succeed();
    }

    /** Squares in the aqua (filled) part of the bar. */
    private static int filled(Component bar) {
        int count = 0;
        for (Component part : bar.getSiblings()) {
            if (TextColor.fromLegacyFormat(ChatFormatting.AQUA).equals(part.getStyle().getColor())) {
                count += (int) part.getString().chars().filter(c -> c == '■').count();
            }
        }
        return count;
    }
}
