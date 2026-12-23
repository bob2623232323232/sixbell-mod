package dev.packtoggles;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.class_124;
import net.minecraft.class_2561;
import net.minecraft.class_310;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.Map;
import java.util.UUID;

/**
 * A badge next to the names of players who also use Sixbell Studios. Off until switched on and given the address of
 * the small presence server (server/worker.js). Sends your UUID, a hash of the server address and your badge choice.
 */
public final class Badges {
    public static final String[] SYMBOLS = {"\u2726", "\u2605", "\u2764", "\u2666", "S", "\u2663", "\u2660", "\u266B",
            "\u2600", "\u2601", "\u2602", "\u2620", "\u2622", "\u26A1", "\u2744", "\u262F",
            "\u2654", "\u265E", "\u2694", "\u26CF", "\u2714", "\u2716", "\u25B2", "\u25CF"};
    public static final String[] COLOR_NAMES = {"Gold", "Aqua", "Pink", "Green", "Red", "White"};
    public static final int[] COLORS = {0xFFAA00, 0x55FFFF, 0xFF55FF, 0x55FF55, 0xFF5555, 0xFFFFFF};

    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("sixbell-badge.json");
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

    public static boolean on = false;
    public static String url = "";
    public static String symbol = SYMBOLS[0];
    public static int color = COLORS[0];
    public static volatile String status = "Off";
    private static boolean loaded;
    private static int wait = 0;
    /** uuid -> badge. Replaced as a whole, so the render thread can read it freely. */
    private static volatile Map<UUID, Look> users = Map.of();
    private static volatile String usersServer = "";

    private Badges() {}

    public static void load() {
        if (loaded) return;
        loaded = true;
        try {
            if (!Files.exists(FILE)) return;
            JsonObject o = JsonParser.parseString(Files.readString(FILE)).getAsJsonObject();
            if (o.has("on")) on = o.get("on").getAsBoolean();
            if (o.has("url")) url = o.get("url").getAsString();
            if (o.has("text")) symbol = clean(o.get("text").getAsString());
            if (o.has("rgb")) color = o.get("rgb").getAsInt() & 0xFFFFFF;
        } catch (Exception ignored) {
            dev.esscodes.SafeFiles.keepBroken(FILE);
        }
    }

    public static void save() {
        try {
            JsonObject o = new JsonObject();
            o.addProperty("on", on);
            o.addProperty("url", url);
            o.addProperty("text", symbol);
            o.addProperty("rgb", color);
            dev.esscodes.SafeFiles.write(FILE, o.toString());
        } catch (Exception ignored) {
        }
        wait = 0; // tell the server soon
    }

    public record Look(String symbol, int color) {}

    /** At most 2 visible characters, so a badge can't pose as a rank or hide text. Never empty. */
    public static String clean(String s) {
        StringBuilder out = new StringBuilder();
        if (s != null) s.codePoints()
                .filter(c -> c != 0xA7 && !Character.isWhitespace(c) && !Character.isISOControl(c) && Character.getType(c) != Character.FORMAT)
                .limit(2).forEach(out::appendCodePoint);
        return out.length() == 0 ? SYMBOLS[0] : out.toString();
    }

    public static void nextSymbol() {
        int i = java.util.Arrays.asList(SYMBOLS).indexOf(symbol);
        symbol = SYMBOLS[(i + 1) % SYMBOLS.length];
        save();
    }

    public static void nextColor() {
        int next = 0;
        for (int i = 0; i < COLORS.length; i++) if (COLORS[i] == color) next = (i + 1) % COLORS.length;
        color = COLORS[next];
        save();
    }

    public static String colorName() {
        for (int i = 0; i < COLORS.length; i++) if (COLORS[i] == color) return COLOR_NAMES[i];
        return String.format(java.util.Locale.ROOT, "#%06X", color);
    }

    /** This player's badge if they have the mod (and badges are on), else null. */
    public static Look of(UUID id) {
        if (!on || id == null) return null;
        class_310 mc = class_310.method_1551();
        if (mc.field_1724 != null && id.equals(mc.field_1724.method_5667())) return new Look(symbol, color);
        String server = dev.esscodes.ServerData.currentKey();
        return server != null && server.equals(usersServer) ? users.get(id) : null;
    }

    /** The name with the badge in front, or the name unchanged. */
    public static class_2561 decorate(UUID id, class_2561 name) {
        Look b = name == null ? null : of(id);
        if (b == null) return name;
        // siblings under an empty root, so the badge colour does not spill into the name
        return class_2561.method_43473()
                .method_10852(class_2561.method_43470(b.symbol() + " ").method_54663(b.color()))
                .method_10852(name);
    }

    /** Called every client tick; checks in once a minute. */
    public static void tick(class_310 mc) {
        load();
        if (!on) { status = "Off"; return; }
        String server = dev.esscodes.ServerData.currentKey();
        if (mc.field_1724 == null || mc.method_1562() == null || server == null) { wait = 0; return; }
        if (url.isBlank()) { status = "Add the badge server address"; return; }
        if (wait-- > 0) return;
        wait = 20 * 60;
        try {
            byte[] h = MessageDigest.getInstance("SHA-256").digest(server.getBytes(StandardCharsets.UTF_8));
            JsonObject o = new JsonObject();
            o.addProperty("uuid", mc.field_1724.method_5667().toString());
            o.addProperty("server", HexFormat.of().formatHex(h));
            o.addProperty("text", symbol);
            o.addProperty("rgb", color);
            String base = url.trim().replaceAll("/+$", "");
            HttpRequest r = HttpRequest.newBuilder(URI.create(base + "/presence"))
                    .timeout(Duration.ofSeconds(10))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(o.toString())).build();
            HTTP.sendAsync(r, HttpResponse.BodyHandlers.ofString()).whenComplete((res, err) -> {
                try {
                    if (err != null || res.statusCode() != 200) { status = "Can't reach the badge server"; return; }
                    Map<UUID, Look> m = new HashMap<>();
                    for (JsonElement e : JsonParser.parseString(res.body()).getAsJsonArray()) {
                        JsonObject j = e.getAsJsonObject();
                        m.put(UUID.fromString(j.get("uuid").getAsString()),
                                new Look(clean(j.get("text").getAsString()), j.get("rgb").getAsInt() & 0xFFFFFF));
                    }
                    users = m;
                    usersServer = server;
                    status = m.size() + " Sixbell user(s) on this server";
                } catch (Exception ex) {
                    status = "The badge server sent a bad reply";
                }
            });
        } catch (Exception e) {
            status = "Bad badge server address";
        }
    }
}
