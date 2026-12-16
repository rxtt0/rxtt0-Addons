package cgtools;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class CgToolsClient implements ClientModInitializer {
    public static final Logger LOGGER = LoggerFactory.getLogger("cgtools");

    @Override
    public void onInitializeClient() {
        CgConfig.load();
        Hotkeys.register();

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            Hotkeys.tick(mc);
            BattleTracker.tick(mc);
            NearbyAlert.tick(mc);
        });

        HudRenderCallback.EVENT.register(HudOverlay::render);
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> Commands.register(dispatcher));

        LOGGER.info("CobbleGalaxy Tools geladen");
    }
}
