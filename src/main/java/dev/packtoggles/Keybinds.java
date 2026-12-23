package dev.packtoggles;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.class_304;
import net.minecraft.class_310;
import net.minecraft.class_3675;

import java.nio.file.Files;
import java.nio.file.Path;

/** Hotkeys, listed in Minecraft's Options > Controls > Key Binds under "Sixbell Studios". Unset until the player picks keys. */
public final class Keybinds {
    private static final String[] IDS = {"overview", "trims", "discord", "goals", "settings",
            "balance", "team", "give", "sendtrim", "bot", "hud"};
    private static final class_304[] BINDS = new class_304[IDS.length];

    private Keybinds() {}

    public static void register(class_304.class_11900 category) {
        JsonObject old = oldKeys();
        for (int i = 0; i < IDS.length; i++) {
            // keys set on the old Keybinds tab carry over as the default
            int key = old.has(IDS[i]) && old.get(IDS[i]).getAsInt() > 0 ? old.get(IDS[i]).getAsInt() : -1;
            BINDS[i] = KeyBindingHelper.registerKeyBinding(new class_304(
                    "key.esscodes." + IDS[i], class_3675.class_307.field_1668, key, category));
        }
    }

    private static JsonObject oldKeys() {
        Path file = FabricLoader.getInstance().getConfigDir().resolve("sixbell-keys.json");
        try {
            if (Files.exists(file)) return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
        } catch (Exception ignored) {
        }
        return new JsonObject();
    }

    /** Called every client tick. */
    public static void tick(class_310 mc) {
        for (int i = 0; i < BINDS.length; i++) {
            while (BINDS[i].method_1436()) {
                if (mc.field_1724 != null) ToggleScreen.runKey(mc, i);
            }
        }
    }
}
