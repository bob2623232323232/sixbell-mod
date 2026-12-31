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
 * A badge next to the names of players who also use Sixbell Studios. On by default once DEFAULT_URL is set to
 * the address of the small presence server (server/worker.js). Sends your UUID, a hash of the server address and your badge choice.
 */
public final class Badges {
    public static final String[] SYMBOLS = {"\u2726", "\u2605", "\u2764", "\u2666", "S"};
    public static final String[] SYMBOL_NAMES = {"Spark", "Star", "Heart", "Diamond", "S"};
    public static final String[] COLOR_NAMES = {"Gold", "Aqua", "Pink", "Green", "Red", "White"};
    private static final class_124[] COLORS = {class_124.field_1065, class_124.field_1075, class_124.field_1076,
            class_124.field_1060, class_124.field_1061, class_124.field_1068};

    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("sixbell-badge.json");
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

    /** Paste your deployed Worker address here so nobody else has to type it. */
    private static final String DEFAULT_URL = "";

    public static boolean on = true;
    public static String url = DEFAULT_URL;
    private static boolean told = false;
    public static int symbol = 1, color = 0;
    public static volatile String status = "Off";
    private static boolean loaded;
    private static int wait = 0;
    /** uuid -> {symbol, color}. Replaced as a whole, so the render thread can read it freely. */
    private static volatile Map<UUID, int[]> users = Map.of();
    private static volatile String usersServer = "";

    private Badges() {}

    public static void load() {
        if (loaded) return;
        loaded = true;
        try {
            if (!Files.exists(FILE)) return;
            JsonObject o = JsonParser.parseString(Files.readString(FILE)).getAsJsonObject();
            String saved = o.has("url") ? o.get("url").getAsString() : "";
            if (!saved.isBlank()) url = saved;
            // "off" from an older version with no address was only the old default, not a choice
            if (o.has("on") && (o.has("told") || !saved.isBlank())) on = o.get("on").getAsBoolean();
            if (o.has("told")) told = o.get("told").getAsBoolean();
            if (o.has("symbol")) symbol = Math.floorMod(o.get("symbol").getAsInt(), SYMBOLS.length);
            if (o.has("color")) color = Math.floorMod(o.get("color").getAsInt(), COLORS.length);
        } catch (Exception ignored) {
        }
    }

    public static void save() {
        try {
            JsonObject o = new JsonObject();
            o.addProperty("on", on);
            o.addProperty("url", url.equals(DEFAULT_URL) ? "" : url);
            o.addProperty("told", told);
            o.addProperty("symbol", symbol);
            o.addProperty("color", color);
            Files.writeString(FILE, o.toString());
        } catch (Exception ignored) {
        }
        wait = 0; // tell the server soon
    }

    /** Whether this player has a badge here (your own counts while you share it). */
    public static boolean has(UUID id) {
        class_310 mc = class_310.method_1551();
        if (mc.field_1724 != null && id.equals(mc.field_1724.method_5667())) return on;
        String server = dev.esscodes.ServerData.currentKey();
        return server != null && server.equals(usersServer) && users.containsKey(id);
    }

    /** The name with the badge in front, or the name unchanged. */
    public static class_2561 decorate(UUID id, class_2561 name) {
        if (id == null || name == null) return name;
        class_310 mc = class_310.method_1551();
        int[] b;
        if (mc.field_1724 != null && id.equals(mc.field_1724.method_5667())) b = on ? new int[]{symbol, color} : null;
        else b = dev.esscodes.ServerData.currentKey() != null && dev.esscodes.ServerData.currentKey().equals(usersServer) ? users.get(id) : null;
        if (b == null) return name;
        // siblings under an empty root, so the badge colour does not spill into the name
        return class_2561.method_43473()
                .method_10852(class_2561.method_43470(SYMBOLS[b[0]] + " ").method_27692(COLORS[b[1]]))
                .method_10852(name);
    }

    /** Called every client tick; checks in once a minute. */
    public static void tick(class_310 mc) {
        load();
        String server = dev.esscodes.ServerData.currentKey();
        if (mc.field_1724 == null || mc.method_1562() == null || server == null) { wait = 0; return; }
        if (url.isBlank()) { status = "Add the badge server address"; return; }
        if (wait-- > 0) return;
        if (on && !told) {
            told = true;
            save();
            mc.field_1724.method_7353(class_2561.method_43470("[Sixbell] Your badge is shared: your UUID and a hashed server IP are sent to "
                    + "the badge server. Stop sharing in Right Shift > Settings > Quick."), false);
            wait = 20 * 10; // time to read it before anything is sent
            return;
        }
        wait = 20 * 60;
        try {
            byte[] h = MessageDigest.getInstance("SHA-256").digest(server.getBytes(StandardCharsets.UTF_8));
            JsonObject o = new JsonObject();
            if (on) o.addProperty("uuid", mc.field_1724.method_5667().toString()); // not sharing: only ask for the list
            o.addProperty("server", HexFormat.of().formatHex(h));
            o.addProperty("symbol", symbol);
            o.addProperty("color", color);
            String base = url.trim().replaceAll("/+$", "");
            HttpRequest r = HttpRequest.newBuilder(URI.create(base + "/presence"))
                    .timeout(Duration.ofSeconds(10))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(o.toString())).build();
            HTTP.sendAsync(r, HttpResponse.BodyHandlers.ofString()).whenComplete((res, err) -> {
                try {
                    if (err != null || res.statusCode() != 200) { status = "Can't reach the badge server"; return; }
                    Map<UUID, int[]> m = new HashMap<>();
                    for (JsonElement e : JsonParser.parseString(res.body()).getAsJsonArray()) {
                        JsonObject j = e.getAsJsonObject();
                        m.put(UUID.fromString(j.get("uuid").getAsString()), new int[]{
                                Math.floorMod(j.get("symbol").getAsInt(), SYMBOLS.length),
                                Math.floorMod(j.get("color").getAsInt(), COLORS.length)});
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
