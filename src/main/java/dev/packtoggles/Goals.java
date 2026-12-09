package dev.packtoggles;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Goals for the Goal tab of the Sixbell Studios panel. Saved to config/sixbell-goals.json. */
public final class Goals {
    public static final class Goal {
        public String name;
        public long current, target;
        Goal(String name, long current, long target) { this.name = name; this.current = current; this.target = Math.max(1, target); }
        public boolean done() { return current >= target; }
        public float frac() { return Math.max(0f, Math.min(1f, current / (float) target)); }
    }

    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("sixbell-goals.json");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final List<Goal> LIST = new ArrayList<>();
    private static boolean loaded;

    private Goals() {}

    private static void load() {
        if (loaded) return;
        loaded = true;
        try {
            if (!Files.exists(FILE)) return;
            JsonObject o = JsonParser.parseString(Files.readString(FILE)).getAsJsonObject();
            if (!o.has("goals")) return;
            for (var e : o.getAsJsonArray("goals")) {
                JsonObject g = e.getAsJsonObject();
                LIST.add(new Goal(g.get("name").getAsString(), g.get("current").getAsLong(), g.get("target").getAsLong()));
            }
        } catch (Exception ignored) {
        }
    }

    private static void save() {
        try {
            JsonObject o = new JsonObject();
            JsonArray a = new JsonArray();
            for (Goal g : LIST) {
                JsonObject j = new JsonObject();
                j.addProperty("name", g.name);
                j.addProperty("current", g.current);
                j.addProperty("target", g.target);
                a.add(j);
            }
            o.add("goals", a);
            Files.writeString(FILE, GSON.toJson(o));
        } catch (Exception ignored) {
        }
    }

    public static synchronized List<Goal> all() {
        load();
        return new ArrayList<>(LIST);
    }

    /** Adds a goal. Returns false if the name is empty. A bad or missing target becomes 100. */
    public static synchronized boolean add(String name, String target) {
        load();
        name = name == null ? "" : name.trim();
        if (name.isEmpty()) return false;
        long t = 100;
        try { t = Long.parseLong(target.trim().replace(",", "").replace("_", "")); } catch (Exception ignored) { }
        LIST.add(new Goal(name, 0, Math.max(1, Math.min(t, 1_000_000_000_000L))));
        save();
        return true;
    }

    public static synchronized void bump(Goal g, long by) {
        load();
        g.current = Math.max(0, g.current + by);
        save();
    }

    public static synchronized void remove(Goal g) {
        load();
        LIST.remove(g);
        save();
    }

    public static synchronized void reset(Goal g) {
        load();
        g.current = 0;
        save();
    }
}
