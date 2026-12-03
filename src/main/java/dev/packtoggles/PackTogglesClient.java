package dev.packtoggles;

import net.fabricmc.api.ClientModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Sixbell Studios (trims, Discord bot, players, voice chat, training). Opened with the one keybind registered by EssCodesClient. */
public class PackTogglesClient implements ClientModInitializer {
    public static final Logger LOG = LoggerFactory.getLogger("packtoggles");

    @Override
    public void onInitializeClient() {
        Config.load();
        Extras.init();
    }
}
