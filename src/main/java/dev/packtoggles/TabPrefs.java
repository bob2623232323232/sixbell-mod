package dev.packtoggles;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;

/** Which tabs of the Sixbell Studios panel are switched off (Settings > Tabs). Saved to config/sixbell-tabs.json. */
public final class TabPrefs {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("sixbell-tabs.json");
    private static final Set<String> HIDDEN = new HashSet<>();
    private static boolean loaded;

    private TabPrefs() {}

    private static void load() {
        if (loaded) return;
        loaded = true;
        try {
            if (!Files.exists(FILE)) return;
            JsonObject o = JsonParser.parseString(Files.readString(FILE)).getAsJsonObject();
            if (o.has("hidden")) o.getAsJsonArray("hidden").forEach(e -> HIDDEN.add(e.getAsString()));
        } catch (Exception ignored) {
            dev.esscodes.SafeFiles.keepBroken(FILE);
        }
    }

    public static synchronized boolean isHidden(String tab) {
        load();
        return HIDDEN.contains(tab);
    }

    public static synchronized void toggle(String tab) {
        load();
        if (!HIDDEN.remove(tab)) HIDDEN.add(tab);
        try {
            JsonObject o = new JsonObject();
            JsonArray a = new JsonArray();
            HIDDEN.stream().sorted().forEach(a::add);
            o.add("hidden", a);
            dev.esscodes.SafeFiles.write(FILE, new Gson().toJson(o));
        } catch (Exception ignored) {
        }
    }
}
