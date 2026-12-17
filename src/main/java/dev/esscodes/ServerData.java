package dev.esscodes;

import com.google.gson.reflect.TypeToken;
import net.minecraft.class_310;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

/**
 * Keeps balance / auction / team / combo data separate for every server, so joining a small server
 * after a big one never shows the big server's numbers. Data lives in config/esscodes/servers/&lt;address&gt;/.
 */
public final class ServerData {
    public record Info(String key, double balance, boolean hasBalance, int points, long lastTime) {}

    private ServerData() {}

    public static String currentKey() {
        return Store.serverKey;
    }

    /** Turns a server address into a safe folder name: lowercase, no default port. */
    static String clean(String addr) {
        String a = addr == null ? "" : addr.trim().toLowerCase(Locale.ROOT);
        if (a.endsWith(":25565")) a = a.substring(0, a.length() - 6);
        a = a.replaceAll("[^a-z0-9._-]+", "_");
        return a.isEmpty() ? "unknown" : a;
    }

    private static String keyOf(class_310 mc) {
        if (mc.field_1687 == null) return null;          // no world: stay on whatever we had
        net.minecraft.class_642 si = mc.method_1558();   // current server entry, null in single player
        if (si == null) return mc.method_1496() ? "singleplayer" : "unknown";
        return clean(si.field_3761);
    }

    /** Call every client tick. When you join a different server, the old server's data is saved and the new one's is loaded. */
    public static void tick(class_310 mc) {
        String k = keyOf(mc);
        if (k == null || k.equals(Store.serverKey)) return;
        if (Store.serverKey != null) {
            MoneyFiles.writeNow(); // the old server's stats, before its numbers are replaced
            BalanceTracker.save();
            AuctionTracker.save();
            TeamTracker.save();
            ComboTracker.save();
        }
        Store.serverKey = k;
        BalanceTracker.load();
        AuctionTracker.load();
        TeamTracker.load();
        ComboTracker.load();
        MoneyFiles.touch();
    }

    private static Path root() {
        return Store.dir().resolve("servers");
    }

    /** Every server that has saved data, most recently used first. */
    public static List<Info> list() {
        List<Info> out = new ArrayList<>();
        try {
            if (!Files.isDirectory(root())) return out;
            try (Stream<Path> st = Files.list(root())) {
                for (Path d : (Iterable<Path>) st.filter(Files::isDirectory)::iterator) {
                    String key = d.getFileName().toString();
                    double bal = 0;
                    boolean has = false;
                    int pts = 0;
                    long last = 0;
                    try {
                        Path bf = d.resolve("balance.json");
                        if (Files.exists(bf)) {
                            last = Files.getLastModifiedTime(bf).toMillis();
                            List<BalanceTracker.Point> h = Store.GSON.fromJson(Files.readString(bf), new TypeToken<List<BalanceTracker.Point>>() {}.getType());
                            if (h != null && !h.isEmpty()) { bal = h.get(h.size() - 1).v; has = true; pts = h.size(); }
                        }
                    } catch (Exception ignored) { }
                    out.add(new Info(key, bal, has, pts, last));
                }
            }
        } catch (Exception ignored) { }
        out.sort(Comparator.comparingLong(Info::lastTime).reversed());
        return out;
    }

    /** Deletes a server's saved data. Refuses for the server you are on right now. */
    public static boolean delete(String key) {
        if (key == null || key.equals(Store.serverKey) || key.contains("..") || key.contains("/")) return false;
        try {
            Path d = root().resolve(key);
            if (!Files.isDirectory(d)) return false;
            try (Stream<Path> st = Files.walk(d)) {
                for (Path p : (Iterable<Path>) st.sorted(Comparator.reverseOrder())::iterator) Files.deleteIfExists(p);
            }
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}
