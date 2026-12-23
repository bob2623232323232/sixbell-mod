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
import java.util.Locale;

/**
 * Goals for the Goal tab of the Sixbell Studios panel. Saved to config/sixbell-goals.json.
 * A goal can follow your money: its progress is then your balance on the server it was made on
 * (kept up to date by tick(), even while the panel is closed). Other goals are counters you change with - / + / +10.
 */
public final class Goals {
    public static final class Goal {
        public String name;
        public long current, target;
        /** True = progress is the balance of {@link #server}. False = a counter you change by hand. */
        public boolean money;
        /** Server key (see ServerData) a money goal follows. null = whatever server you are on. */
        public String server;

        Goal(String name, long current, long target) { this.name = name; this.current = current; this.target = Math.max(1, target); }
        public boolean done() { return current >= target; }
        public float frac() { return Math.max(0f, Math.min(1f, current / (float) target)); }
    }

    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("sixbell-goals.json");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final List<Goal> LIST = new ArrayList<>();
    private static boolean loaded, dirty;
    private static long lastTick, lastSave;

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
                Goal gl = new Goal(g.get("name").getAsString(), g.get("current").getAsLong(), g.get("target").getAsLong());
                if (g.has("money")) gl.money = g.get("money").getAsBoolean();
                if (g.has("server") && !g.get("server").isJsonNull()) gl.server = g.get("server").getAsString();
                LIST.add(gl);
            }
        } catch (Exception ignored) {
            dev.esscodes.SafeFiles.keepBroken(FILE);
        }
    }

    private static void save() {
        dirty = false;
        lastSave = System.currentTimeMillis();
        try {
            JsonObject o = new JsonObject();
            JsonArray a = new JsonArray();
            for (Goal g : LIST) {
                JsonObject j = new JsonObject();
                j.addProperty("name", g.name);
                j.addProperty("current", g.current);
                j.addProperty("target", g.target);
                j.addProperty("money", g.money);
                if (g.server != null) j.addProperty("server", g.server);
                a.add(j);
            }
            o.add("goals", a);
            dev.esscodes.SafeFiles.write(FILE, GSON.toJson(o));
        } catch (Exception ignored) {
        }
    }

    /** Pulls the live balance into every money goal that belongs to the server you are on. Returns true if something changed. */
    private static boolean follow() {
        if (!dev.esscodes.BalanceTracker.hasData()) return false;
        String here = dev.esscodes.ServerData.currentKey();
        long bal = Math.max(0, Math.round(dev.esscodes.BalanceTracker.current()));
        boolean changed = false;
        for (Goal g : LIST) {
            if (!g.money) continue;
            if (g.server != null && !g.server.equals(here)) continue; // another server's goal keeps its last value
            if (g.current != bal) { g.current = bal; changed = true; }
        }
        return changed;
    }

    /** Called every client tick (cheap: it only does work once a second). Keeps money goals following your balance. */
    public static synchronized void tick() {
        long now = System.currentTimeMillis();
        if (now - lastTick < 1000) return;
        lastTick = now;
        load();
        if (follow()) dirty = true;
        if (dirty && now - lastSave > 20_000) save();
    }

    /** Writes pending progress to disk (panel closed, game closing). */
    public static synchronized void flush() {
        load();
        if (follow()) dirty = true;
        if (dirty) save();
    }

    public static synchronized List<Goal> all() {
        load();
        follow();
        return new ArrayList<>(LIST);
    }

    /** "250000", "250,000", "250k", "1.5m", "2b", "1t" -> number. Returns -1 if it isn't a number. */
    public static long parseAmount(String s) {
        if (s == null) return -1;
        s = s.trim().replace(",", "").replace("_", "").replace("$", "").toLowerCase(Locale.ROOT);
        if (s.isEmpty()) return -1;
        double mul = 1;
        char c = s.charAt(s.length() - 1);
        if (c == 'k') mul = 1e3;
        else if (c == 'm') mul = 1e6;
        else if (c == 'b') mul = 1e9;
        else if (c == 't') mul = 1e12;
        if (mul != 1) s = s.substring(0, s.length() - 1);
        try {
            double v = Double.parseDouble(s) * mul;
            if (Double.isNaN(v) || Double.isInfinite(v) || v < 0) return -1;
            return Math.round(Math.min(v, 1e15));
        } catch (Exception e) {
            return -1;
        }
    }

    /** Adds a goal. Returns false if the name is empty. A bad or missing target becomes 100 (money goals: 1,000,000). */
    public static synchronized boolean add(String name, String target, boolean money) {
        load();
        name = name == null ? "" : name.trim();
        if (name.isEmpty()) return false;
        long t = parseAmount(target);
        if (t <= 0) t = money ? 1_000_000L : 100;
        Goal g = new Goal(name, 0, Math.max(1, Math.min(t, 1_000_000_000_000_000L)));
        g.money = money;
        if (money) g.server = dev.esscodes.ServerData.currentKey();
        LIST.add(g);
        follow();
        save();
        return true;
    }

    public static synchronized void bump(Goal g, long by) {
        load();
        if (g.money) return;
        g.current = Math.max(0, g.current + by);
        save();
    }

    /** Switches a goal between following your money and being a manual counter. */
    public static synchronized void toggleMoney(Goal g) {
        load();
        g.money = !g.money;
        if (g.money) {
            g.server = dev.esscodes.ServerData.currentKey();
            follow();
        }
        save();
    }

    public static synchronized void remove(Goal g) {
        load();
        LIST.remove(g);
        save();
    }

    public static synchronized void reset(Goal g) {
        load();
        if (!g.money) g.current = 0;
        save();
    }

    /**
     * The money goal the Overview ring should show: the nearest unfinished money goal of this server,
     * or (if all are done) the biggest one. null if there is none.
     */
    public static synchronized Goal activeMoneyGoal() {
        load();
        String here = dev.esscodes.ServerData.currentKey();
        Goal best = null, bigDone = null;
        for (Goal g : LIST) {
            if (!g.money || (g.server != null && !g.server.equals(here))) continue;
            if (g.done()) {
                if (bigDone == null || g.target > bigDone.target) bigDone = g;
            } else if (best == null || g.target < best.target) {
                best = g;
            }
        }
        return best != null ? best : bigDone;
    }
}
