package dev.packtoggles;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;

/**
 * Hooks that must exist from game start: auto connect on join. Call Extras.init() once from your client initializer.
 */
final class Extras {
    private static boolean inited = false;

    private Extras() { }

    static void init() {
        if (inited) return;
        inited = true;
        ToggleScreen.loadPrefs();
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
            ToggleScreen.loadPrefs();
            if (DiscordBot.autoConnect && !DiscordBot.isRunning() && !DiscordBot.token.isBlank() && (!DiscordBot.channelId.isBlank() || !DiscordBot.chatChannelId.isBlank())) DiscordBot.start();
        });
    }
}
