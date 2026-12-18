package com.pantzer101.fuoadditions;

import com.pantzer101.fuoadditions.crate.StorageCrateScreen;
import com.pantzer101.fuoadditions.homekey.HomeKeyClient;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import com.pantzer101.fuoadditions.rgblamp.RgbLampClient;
import com.pantzer101.fuoadditions.satchel.SatchelClient;
import com.pantzer101.fuoadditions.starfall.StarfallClient;

import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

// This class will not load on dedicated servers. Accessing client side code from here is safe.
@Mod(value = FedUpOnionsAdditions.MODID, dist = Dist.CLIENT)
// You can use EventBusSubscriber to automatically register all static methods in the class annotated with @SubscribeEvent
@EventBusSubscriber(modid = FedUpOnionsAdditions.MODID, value = Dist.CLIENT)
public class FedUpOnionsAdditionsClient {
    public FedUpOnionsAdditionsClient(ModContainer container) {
        // Allows NeoForge to create a config screen for this mod's configs.
        // The config screen is accessed by going to the Mods screen > clicking on your mod > clicking on config.
        // Do not forget to add translations for your config options to the en_us.json file.
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        container.registerConfig(ModConfig.Type.CLIENT, ClientConfig.SPEC);

        // Chime when the game reaches the main menu
        NeoForge.EVENT_BUS.addListener(LoadChime::onScreenRender);

        // Mass Storage Crate: sort key (middle-click by default)
        container.getEventBus().addListener(StorageCrateScreen::registerKeys);
        NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.HIGHEST, StorageCrateScreen::onMouseClick);
        NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.HIGHEST, StorageCrateScreen::onKeyPress);

        // Home Key keybind
        container.getEventBus().addListener(HomeKeyClient::registerKeys);
        NeoForge.EVENT_BUS.addListener(HomeKeyClient::onClientTick);
        container.getEventBus().addListener(HomeKeyClient::registerGuiLayers); // recharge bar while held

        // Workstation Satchel: station wheel and its key
        SatchelClient.init();
        container.getEventBus().addListener(SatchelClient::registerKeys);
        NeoForge.EVENT_BUS.addListener(SatchelClient::onClientTick);
        container.getEventBus().addListener((net.neoforged.neoforge.client.event.RegisterClientTooltipComponentFactoriesEvent event) ->
                event.register(com.pantzer101.fuoadditions.satchel.StationIcons.class, com.pantzer101.fuoadditions.satchel.StationIcons.Client::new));

        // RGB Lamp tinting
        container.getEventBus().addListener(RgbLampClient::registerBlockColors);
        container.getEventBus().addListener(RgbLampClient::registerItemColors);

        // Starfall Bow: arrow and star renderers, sparkle particle, draw animation, zoom while drawing
        container.getEventBus().addListener(StarfallClient::registerRenderers);
        container.getEventBus().addListener((net.neoforged.neoforge.client.event.EntityRenderersEvent.RegisterRenderers event) ->
                com.pantzer101.fuoadditions.robot.RobotRenderer.register(event));
        container.getEventBus().addListener((net.neoforged.neoforge.client.event.EntityRenderersEvent.RegisterRenderers event) ->
                event.registerBlockEntityRenderer(FedUpOnionsAdditions.FEEDING_TROUGH_BLOCK_ENTITY.get(),
                        com.pantzer101.fuoadditions.trough.FeedingTroughRenderer::new));
        container.getEventBus().addListener(StarfallClient::registerParticles);
        container.getEventBus().addListener(StarfallClient::clientSetup);
        container.getEventBus().addListener(StarfallClient::registerGuiLayers);
        NeoForge.EVENT_BUS.addListener(StarfallClient::onComputeFov);
        NeoForge.EVENT_BUS.addListener(StarfallClient::onClientTick);
    }

    @SubscribeEvent
    static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(FedUpOnionsAdditions.STORAGE_CRATE_MENU.get(), StorageCrateScreen::new);
    }

    @SubscribeEvent
    static void onClientSetup(FMLClientSetupEvent event) {
        // Some client setup code
        FedUpOnionsAdditions.LOGGER.info("HELLO FROM CLIENT SETUP");
        FedUpOnionsAdditions.LOGGER.info("MINECRAFT NAME >> {}", Minecraft.getInstance().getUser().getName());
    }
}
